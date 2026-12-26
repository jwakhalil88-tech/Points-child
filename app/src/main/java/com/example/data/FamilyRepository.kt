package com.example.data

import com.example.core.FamilyUtils
import com.example.core.ParentSecurityHelper
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale

class FamilyRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("يجب تسجيل الدخول بحساب جوجل أولاً.")

    private fun familyDoc(familyId: String) = db.collection("families").document(familyId)

    private fun <T> Flow<T>.logAndRethrow(uid: String, op: OperationType, path: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    // --- SESSION / LINKING ---

    fun observeMemberLink(uid: String): Flow<MemberLink?> =
        db.collection("member_links").document(uid)
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(MemberLink::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }
            .logAndRethrow(uid, OperationType.GET, "member_links/$uid")

    fun observeFamily(familyId: String, uid: String): Flow<Family?> =
        familyDoc(familyId)
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(Family::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }
            .logAndRethrow(uid, OperationType.GET, "families/$familyId")

    fun observeMyJoinRequest(familyId: String, uid: String): Flow<JoinRequest?> =
        familyDoc(familyId).collection("join_requests").document(uid)
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(JoinRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }
            .logAndRethrow(uid, OperationType.GET, "families/$familyId/join_requests/$uid")

    suspend fun createFamily(familyName: String, displayName: String): Result<String> {
        val cleanName = familyName.trim().ifBlank { "عائلة جوى وإيما" }.take(80)
        val cleanDisplay = displayName.trim().ifBlank { "الأب" }.take(80)
        val code = FamilyUtils.generateInviteCode()
        return try {
            val uid = requireUserId()
            // Batch 1: root family + invite_code + member_link (validated via getAfter in rules)
            val batch1 = db.batch()
            val famRef = familyDoc(code)
            val inviteRef = db.collection("invite_codes").document(code)
            val linkRef = db.collection("member_links").document(uid)

            batch1.set(
                famRef,
                mapOf(
                    "parentUid" to uid,
                    "inviteCode" to code,
                    "familyName" to cleanName,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch1.set(
                inviteRef,
                mapOf(
                    "familyId" to code,
                    "parentUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch1.set(
                linkRef,
                mapOf(
                    "userId" to uid,
                    "familyId" to code,
                    "role" to "parent",
                    "displayName" to cleanDisplay,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch1.commit().await()

            // Batch 2: private parent_security + Jawa (14/08/2015) + Emma (10/07/2017)
            val batch2 = db.batch()
            batch2.set(
                famRef.collection("private").document("parent_security"),
                mapOf(
                    "parentUid" to uid,
                    "passwordSaltHex" to ParentSecurityHelper.BOOTSTRAP_SALT_HEX,
                    "passwordHashHex" to ParentSecurityHelper.BOOTSTRAP_HASH_HEX,
                    "iterations" to ParentSecurityHelper.DEFAULT_ITERATIONS,
                    "biometricEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch2.set(
                famRef.collection("children").document(FamilyUtils.CHILD_JAWA),
                mapOf(
                    "parentUid" to uid,
                    "childId" to FamilyUtils.CHILD_JAWA,
                    "name" to "جوى",
                    "birthDateIso" to FamilyUtils.JAWA_BIRTH_ISO,
                    "totalPoints" to 0L,
                    "lifetimeEarned" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch2.set(
                famRef.collection("children").document(FamilyUtils.CHILD_EMMA),
                mapOf(
                    "parentUid" to uid,
                    "childId" to FamilyUtils.CHILD_EMMA,
                    "name" to "إيما",
                    "birthDateIso" to FamilyUtils.EMMA_BIRTH_ISO,
                    "totalPoints" to 0L,
                    "lifetimeEarned" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch2.commit().await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "families/$code")
            Result.failure(e)
        }
    }

    suspend fun submitChildJoinRequest(
        rawCode: String,
        requestedChild: String,
        displayName: String
    ): Result<String> {
        val code = rawCode.trim().uppercase(Locale.US)
        if (code.length < 6 || code.length > 24 || !code.matches(Regex("^[A-Z0-9_\\-]+$"))) {
            return Result.failure(IllegalArgumentException("يرجى إدخال رمز العائلة الصحيح (مثال: JE123456)."))
        }
        val cleanDisplay = displayName.trim().ifBlank { FamilyUtils.childDisplayName(requestedChild) }.take(80)
        return try {
            val uid = requireUserId()
            val inviteSnap = db.collection("invite_codes").document(code).get().await()
            if (!inviteSnap.exists()) {
                return Result.failure(IllegalArgumentException("رمز العائلة غير موجود. تأكد من الرمز الموجود في جهاز الأب."))
            }
            val parentUid = inviteSnap.getString("parentUid")
                ?: return Result.failure(IllegalArgumentException("بيانات الرمز غير مكتملة."))
            val reqRef = familyDoc(code).collection("join_requests").document(uid)
            reqRef.set(
                mapOf(
                    "parentUid" to parentUid,
                    "requesterUid" to uid,
                    "requestedChild" to requestedChild,
                    "displayName" to cleanDisplay,
                    "status" to "pending",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "families/$code/join_requests")
            Result.failure(e)
        }
    }

    // --- PARENT OBSERVATION STREAMS ---

    fun observeParentSecurity(familyId: String, uid: String): Flow<ParentSecurity?> =
        familyDoc(familyId).collection("private").document("parent_security")
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(ParentSecurity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }
            .logAndRethrow(uid, OperationType.GET, "families/$familyId/private/parent_security")

    fun observeChildren(familyId: String, parentUid: String): Flow<List<ChildProfile>> =
        familyDoc(familyId).collection("children")
            .whereEqualTo("parentUid", parentUid)
            .snapshots()
            .map { snap ->
                snap.toObjects(ChildProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { if (it.childId == FamilyUtils.CHILD_JAWA) 0 else 1 }
            }
            .logAndRethrow(parentUid, OperationType.LIST, "families/$familyId/children")

    fun observeJoinRequests(familyId: String, parentUid: String): Flow<List<JoinRequest>> =
        familyDoc(familyId).collection("join_requests")
            .whereEqualTo("parentUid", parentUid)
            .snapshots()
            .map { snap ->
                snap.toObjects(JoinRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(parentUid, OperationType.LIST, "families/$familyId/join_requests")

    fun observeAllPointLogs(familyId: String, parentUid: String): Flow<List<PointLog>> =
        familyDoc(familyId).collection("point_logs")
            .whereEqualTo("parentUid", parentUid)
            .snapshots()
            .map { snap ->
                snap.toObjects(PointLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(parentUid, OperationType.LIST, "families/$familyId/point_logs")

    fun observeRewards(familyId: String, uid: String): Flow<List<RewardItem>> =
        familyDoc(familyId).collection("rewards")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(RewardItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.pricePoints }
            }
            .logAndRethrow(uid, OperationType.LIST, "families/$familyId/rewards")

    fun observeDiscounts(familyId: String, uid: String): Flow<List<DiscountCampaign>> =
        familyDoc(familyId).collection("discounts")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(DiscountCampaign::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.startDateKey }
            }
            .logAndRethrow(uid, OperationType.LIST, "families/$familyId/discounts")

    fun observeDailyTasks(familyId: String, uid: String): Flow<List<DailyTask>> =
        familyDoc(familyId).collection("daily_tasks")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(DailyTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.title }
            }
            .logAndRethrow(uid, OperationType.LIST, "families/$familyId/daily_tasks")

    fun observeAllTaskCompletions(familyId: String, parentUid: String): Flow<List<TaskCompletion>> =
        familyDoc(familyId).collection("task_completions")
            .whereEqualTo("parentUid", parentUid)
            .snapshots()
            .map { snap ->
                snap.toObjects(TaskCompletion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(parentUid, OperationType.LIST, "families/$familyId/task_completions")

    fun observeAllRedemptions(familyId: String, parentUid: String): Flow<List<RedemptionOrder>> =
        familyDoc(familyId).collection("redemptions")
            .whereEqualTo("parentUid", parentUid)
            .snapshots()
            .map { snap ->
                snap.toObjects(RedemptionOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(parentUid, OperationType.LIST, "families/$familyId/redemptions")

    // --- CHILD-ISOLATED OBSERVATION STREAMS ---

    fun observeSingleChild(familyId: String, childId: String, uid: String): Flow<ChildProfile?> =
        familyDoc(familyId).collection("children").document(childId)
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(ChildProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }
            .logAndRethrow(uid, OperationType.GET, "families/$familyId/children/$childId")

    fun observeChildPointLogs(familyId: String, uid: String): Flow<List<PointLog>> =
        familyDoc(familyId).collection("point_logs")
            .whereEqualTo("childUid", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(PointLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(uid, OperationType.LIST, "families/$familyId/point_logs")

    fun observeChildTaskCompletions(familyId: String, uid: String): Flow<List<TaskCompletion>> =
        familyDoc(familyId).collection("task_completions")
            .whereEqualTo("childUid", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(TaskCompletion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(uid, OperationType.LIST, "families/$familyId/task_completions")

    fun observeChildRedemptions(familyId: String, uid: String): Flow<List<RedemptionOrder>> =
        familyDoc(familyId).collection("redemptions")
            .whereEqualTo("childUid", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(RedemptionOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(uid, OperationType.LIST, "families/$familyId/redemptions")

    // --- PARENT MUTATIONS ---

    private fun currentMemberUids(family: Family): List<String> =
        listOfNotNull(family.parentUid, family.jawaUid, family.emmaUid)
            .filter { it.isNotBlank() }
            .distinct()
            .take(3)

    suspend fun approveJoinRequest(
        family: Family,
        request: JoinRequest
    ): Result<Unit> = try {
        val uid = requireUserId()
        check(family.parentUid == uid) { "هذه العملية للأب فقط." }
        val childField = if (request.requestedChild == FamilyUtils.CHILD_JAWA) "jawaUid" else "emmaUid"
        val updatedMembers = (currentMemberUids(family) + request.requesterUid).distinct().take(3)

        val batch = db.batch()
        val famRef = familyDoc(family.inviteCode)
        batch.update(
            famRef,
            mapOf(childField to request.requesterUid, "updatedAt" to FieldValue.serverTimestamp())
        )
        batch.update(
            famRef.collection("children").document(request.requestedChild),
            mapOf("childUid" to request.requesterUid, "updatedAt" to FieldValue.serverTimestamp())
        )
        batch.update(
            famRef.collection("join_requests").document(request.requesterUid),
            mapOf("status" to "approved", "updatedAt" to FieldValue.serverTimestamp())
        )
        batch.set(
            db.collection("member_links").document(request.requesterUid),
            mapOf(
                "userId" to request.requesterUid,
                "familyId" to family.inviteCode,
                "role" to request.requestedChild,
                "displayName" to request.displayName,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()

        // Backfill memberUids on existing rewards, discounts, and daily tasks
        val syncBatch = db.batch()
        val rewards = famRef.collection("rewards").whereEqualTo("parentUid", uid).get().await()
        rewards.documents.forEach { doc ->
            syncBatch.update(doc.reference, mapOf("memberUids" to updatedMembers, "updatedAt" to FieldValue.serverTimestamp()))
        }
        val discounts = famRef.collection("discounts").whereEqualTo("parentUid", uid).get().await()
        discounts.documents.forEach { doc ->
            syncBatch.update(doc.reference, mapOf("memberUids" to updatedMembers, "updatedAt" to FieldValue.serverTimestamp()))
        }
        val tasks = famRef.collection("daily_tasks").whereEqualTo("parentUid", uid).get().await()
        tasks.documents.forEach { doc ->
            syncBatch.update(doc.reference, mapOf("memberUids" to updatedMembers, "updatedAt" to FieldValue.serverTimestamp()))
        }
        if (!rewards.isEmpty || !discounts.isEmpty || !tasks.isEmpty) {
            syncBatch.commit().await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "families/${family.inviteCode}/join_requests/${request.requesterUid}")
        Result.failure(e)
    }

    suspend fun rejectJoinRequest(familyId: String, requesterUid: String): Result<Unit> = try {
        requireUserId()
        familyDoc(familyId).collection("join_requests").document(requesterUid)
            .update(mapOf("status" to "rejected", "updatedAt" to FieldValue.serverTimestamp()))
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "families/$familyId/join_requests/$requesterUid")
        Result.failure(e)
    }

    suspend fun adjustChildPoints(
        familyId: String,
        child: ChildProfile,
        delta: Long,
        reason: String,
        category: String
    ): Result<Unit> {
        val cleanReason = reason.trim().ifBlank { if (delta > 0) "عمل مميز" else "سلوك يحتاج تحسين" }.take(160)
        if (delta == 0L || delta < -100_000L || delta > 100_000L) {
            return Result.failure(IllegalArgumentException("أدخل قيمة نقاط صحيحة (بين 1 و 100000)."))
        }
        return try {
            val uid = requireUserId()
            val newTotal = (child.totalPoints + delta).coerceAtLeast(0L)
            val newLifetime = if (delta > 0) child.lifetimeEarned + delta else child.lifetimeEarned
            val famRef = familyDoc(familyId)
            val childRef = famRef.collection("children").document(child.childId)
            val logRef = famRef.collection("point_logs").document()

            val batch = db.batch()
            batch.update(
                childRef,
                mapOf(
                    "totalPoints" to newTotal,
                    "lifetimeEarned" to newLifetime,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val logPayload = buildMap<String, Any> {
                put("parentUid", uid)
                put("childId", child.childId)
                child.childUid?.takeIf { it.isNotBlank() }?.let { put("childUid", it) }
                put("delta", delta)
                put("reason", cleanReason)
                put("category", category)
                put("dateKey", FamilyUtils.todayDateKey())
                put("weekKey", FamilyUtils.currentWeekKey())
                put("monthKey", FamilyUtils.currentMonthKey())
                put("createdAt", FieldValue.serverTimestamp())
            }
            batch.set(logRef, logPayload)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "families/$familyId/children/${child.childId}")
            Result.failure(e)
        }
    }

    suspend fun saveReward(
        family: Family,
        rewardId: String?,
        title: String,
        description: String,
        pricePoints: Long,
        iconKey: String,
        targetChild: String,
        available: Boolean
    ): Result<Unit> {
        val cleanTitle = title.trim().take(80)
        if (cleanTitle.isBlank()) return Result.failure(IllegalArgumentException("أدخل اسم الهدية."))
        if (pricePoints < 1L || pricePoints > 1_000_000L) {
            return Result.failure(IllegalArgumentException("سعر الهدية يجب أن يكون أكبر من 0."))
        }
        return try {
            val uid = requireUserId()
            val col = familyDoc(family.inviteCode).collection("rewards")
            val docRef = if (rewardId.isNullOrBlank()) col.document() else col.document(rewardId)
            val members = currentMemberUids(family)
            if (rewardId.isNullOrBlank()) {
                docRef.set(
                    mapOf(
                        "parentUid" to uid,
                        "memberUids" to members,
                        "title" to cleanTitle,
                        "description" to description.trim().take(240),
                        "pricePoints" to pricePoints,
                        "iconKey" to iconKey,
                        "targetChild" to targetChild,
                        "available" to available,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "memberUids" to members,
                        "title" to cleanTitle,
                        "description" to description.trim().take(240),
                        "pricePoints" to pricePoints,
                        "iconKey" to iconKey,
                        "targetChild" to targetChild,
                        "available" to available,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "families/${family.inviteCode}/rewards")
            Result.failure(e)
        }
    }

    suspend fun deleteReward(familyId: String, rewardId: String): Result<Unit> = try {
        requireUserId()
        familyDoc(familyId).collection("rewards").document(rewardId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "families/$familyId/rewards/$rewardId")
        Result.failure(e)
    }

    suspend fun saveDiscount(
        family: Family,
        title: String,
        percent: Long,
        startDateKey: String,
        endDateKey: String,
        targetChild: String,
        occasion: String
    ): Result<Unit> {
        val cleanTitle = title.trim().take(80)
        if (cleanTitle.isBlank()) return Result.failure(IllegalArgumentException("أدخل عنوان الخصم."))
        if (percent !in 1L..90L) return Result.failure(IllegalArgumentException("نسبة الخصم بين 1% و 90%."))
        val dateRegex = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")
        if (!startDateKey.matches(dateRegex) || !endDateKey.matches(dateRegex) || startDateKey > endDateKey) {
            return Result.failure(IllegalArgumentException("تحقق من تاريخ البداية والنهاية (YYYY-MM-DD)."))
        }
        return try {
            val uid = requireUserId()
            val docRef = familyDoc(family.inviteCode).collection("discounts").document()
            docRef.set(
                mapOf(
                    "parentUid" to uid,
                    "memberUids" to currentMemberUids(family),
                    "title" to cleanTitle,
                    "percent" to percent,
                    "startDateKey" to startDateKey,
                    "endDateKey" to endDateKey,
                    "targetChild" to targetChild,
                    "occasion" to occasion,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "families/${family.inviteCode}/discounts")
            Result.failure(e)
        }
    }

    suspend fun toggleDiscountActive(familyId: String, discountId: String, active: Boolean): Result<Unit> = try {
        requireUserId()
        familyDoc(familyId).collection("discounts").document(discountId)
            .update(mapOf("active" to active, "updatedAt" to FieldValue.serverTimestamp()))
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "families/$familyId/discounts/$discountId")
        Result.failure(e)
    }

    suspend fun deleteDiscount(familyId: String, discountId: String): Result<Unit> = try {
        requireUserId()
        familyDoc(familyId).collection("discounts").document(discountId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "families/$familyId/discounts/$discountId")
        Result.failure(e)
    }

    suspend fun saveDailyTask(
        family: Family,
        taskId: String?,
        title: String,
        description: String,
        points: Long,
        iconKey: String,
        targetChild: String,
        active: Boolean
    ): Result<Unit> {
        val cleanTitle = title.trim().take(80)
        if (cleanTitle.isBlank()) return Result.failure(IllegalArgumentException("أدخل عنوان المهمة."))
        if (points !in 1L..10_000L) return Result.failure(IllegalArgumentException("النقاط يجب أن تكون بين 1 و 10000."))
        return try {
            val uid = requireUserId()
            val col = familyDoc(family.inviteCode).collection("daily_tasks")
            val docRef = if (taskId.isNullOrBlank()) col.document() else col.document(taskId)
            val members = currentMemberUids(family)
            if (taskId.isNullOrBlank()) {
                docRef.set(
                    mapOf(
                        "parentUid" to uid,
                        "memberUids" to members,
                        "title" to cleanTitle,
                        "description" to description.trim().take(240),
                        "points" to points,
                        "iconKey" to iconKey,
                        "targetChild" to targetChild,
                        "active" to active,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "memberUids" to members,
                        "title" to cleanTitle,
                        "description" to description.trim().take(240),
                        "points" to points,
                        "iconKey" to iconKey,
                        "targetChild" to targetChild,
                        "active" to active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "families/${family.inviteCode}/daily_tasks")
            Result.failure(e)
        }
    }

    suspend fun deleteDailyTask(familyId: String, taskId: String): Result<Unit> = try {
        requireUserId()
        familyDoc(familyId).collection("daily_tasks").document(taskId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "families/$familyId/daily_tasks/$taskId")
        Result.failure(e)
    }

    suspend fun seedStarterDailyTasks(family: Family): Result<Unit> = try {
        val uid = requireUserId()
        val members = currentMemberUids(family)
        val starters = listOf(
            Triple("ترتيب السرير والغرفة", "الحفاظ على الغرفة نظيفة ومنظمة", 100L to "cleaning"),
            Triple("إنجاز الواجبات المدرسية", "إنهاء الدروس والمراجعة اليومية", 150L to "book"),
            Triple("الصلاة في وقتها", "الالتزام بالصلوات اليومية", 200L to "star"),
            Triple("مساعدة ماما وبابا", "المبادرة بمساعدة العائلة في البيت", 120L to "heart"),
            Triple("النوم في الوقت المحدد", "الاستعداد المبكر للنوم دون تأخير", 80L to "moon")
        )
        val batch = db.batch()
        val col = familyDoc(family.inviteCode).collection("daily_tasks")
        starters.forEach { (title, desc, ptsAndIcon) ->
            batch.set(
                col.document(),
                mapOf(
                    "parentUid" to uid,
                    "memberUids" to members,
                    "title" to title,
                    "description" to desc,
                    "points" to ptsAndIcon.first,
                    "iconKey" to ptsAndIcon.second,
                    "targetChild" to "all",
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "families/${family.inviteCode}/daily_tasks")
        Result.failure(e)
    }

    suspend fun resolveTaskCompletion(
        familyId: String,
        completion: TaskCompletion,
        child: ChildProfile,
        approve: Boolean,
        note: String = ""
    ): Result<Unit> = try {
        val uid = requireUserId()
        val famRef = familyDoc(familyId)
        val compRef = famRef.collection("task_completions").document(completion.id)
        val batch = db.batch()

        val compUpdate = buildMap<String, Any> {
            put("status", if (approve) "approved" else "rejected")
            if (note.isNotBlank()) put("parentNote", note.trim().take(160))
            put("updatedAt", FieldValue.serverTimestamp())
        }
        batch.update(compRef, compUpdate)

        if (approve) {
            val childRef = famRef.collection("children").document(child.childId)
            batch.update(
                childRef,
                mapOf(
                    "totalPoints" to child.totalPoints + completion.points,
                    "lifetimeEarned" to child.lifetimeEarned + completion.points,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val logPayload = buildMap<String, Any> {
                put("parentUid", uid)
                put("childId", child.childId)
                child.childUid?.takeIf { it.isNotBlank() }?.let { put("childUid", it) }
                put("delta", completion.points)
                put("reason", "مهمة يومية: ${completion.taskTitle}".take(160))
                put("category", "task")
                put("dateKey", completion.dateKey)
                put("weekKey", FamilyUtils.currentWeekKey())
                put("monthKey", FamilyUtils.currentMonthKey())
                put("createdAt", FieldValue.serverTimestamp())
            }
            batch.set(famRef.collection("point_logs").document(), logPayload)
        }
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "families/$familyId/task_completions/${completion.id}")
        Result.failure(e)
    }

    suspend fun resolveRedemption(
        familyId: String,
        order: RedemptionOrder,
        child: ChildProfile,
        newStatus: String, // "approved" | "delivered" | "rejected"
        note: String = ""
    ): Result<Unit> = try {
        val uid = requireUserId()
        if (newStatus == "approved" && child.totalPoints < order.finalPoints) {
            return Result.failure(IllegalArgumentException("رصيد ${child.name} غير كافٍ حالياً لخصم ${order.finalPoints} نقطة."))
        }
        val famRef = familyDoc(familyId)
        val orderRef = famRef.collection("redemptions").document(order.id)
        val batch = db.batch()
        val updateMap = buildMap<String, Any> {
            put("status", newStatus)
            if (note.isNotBlank()) put("parentNote", note.trim().take(160))
            put("updatedAt", FieldValue.serverTimestamp())
        }
        batch.update(orderRef, updateMap)

        if (order.status == "pending" && (newStatus == "approved" || newStatus == "delivered")) {
            val childRef = famRef.collection("children").document(child.childId)
            batch.update(
                childRef,
                mapOf(
                    "totalPoints" to (child.totalPoints - order.finalPoints).coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val logPayload = buildMap<String, Any> {
                put("parentUid", uid)
                put("childId", child.childId)
                child.childUid?.takeIf { it.isNotBlank() }?.let { put("childUid", it) }
                put("delta", -order.finalPoints)
                put("reason", "استبدال هدية: ${order.rewardTitle}".take(160))
                put("category", "redemption")
                put("dateKey", FamilyUtils.todayDateKey())
                put("weekKey", FamilyUtils.currentWeekKey())
                put("monthKey", FamilyUtils.currentMonthKey())
                put("createdAt", FieldValue.serverTimestamp())
            }
            batch.set(famRef.collection("point_logs").document(), logPayload)
        }
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "families/$familyId/redemptions/${order.id}")
        Result.failure(e)
    }

    suspend fun updateParentPassword(familyId: String, newPassword: String): Result<Unit> {
        if (newPassword.length < 6) {
            return Result.failure(IllegalArgumentException("كلمة المرور يجب أن تكون 6 أحرف على الأقل."))
        }
        return try {
            requireUserId()
            val (saltHex, hashHex) = ParentSecurityHelper.createSaltedHash(newPassword)
            familyDoc(familyId).collection("private").document("parent_security")
                .update(
                    mapOf(
                        "passwordSaltHex" to saltHex,
                        "passwordHashHex" to hashHex,
                        "iterations" to ParentSecurityHelper.DEFAULT_ITERATIONS,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "families/$familyId/private/parent_security")
            Result.failure(e)
        }
    }

    suspend fun setBiometricEnabled(familyId: String, enabled: Boolean): Result<Unit> = try {
        requireUserId()
        familyDoc(familyId).collection("private").document("parent_security")
            .update(
                mapOf(
                    "biometricEnabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "families/$familyId/private/parent_security")
        Result.failure(e)
    }

    // --- CHILD MUTATIONS ---

    suspend fun submitTaskCompletion(
        familyId: String,
        parentUid: String,
        childId: String,
        task: DailyTask
    ): Result<Unit> = try {
        val uid = requireUserId()
        val dateKey = FamilyUtils.todayDateKey()
        val docId = "${childId}_${task.id}_$dateKey"
        familyDoc(familyId).collection("task_completions").document(docId)
            .set(
                mapOf(
                    "parentUid" to parentUid,
                    "childId" to childId,
                    "childUid" to uid,
                    "taskId" to task.id,
                    "taskTitle" to task.title,
                    "points" to task.points,
                    "dateKey" to dateKey,
                    "status" to "pending",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "families/$familyId/task_completions")
        Result.failure(e)
    }

    suspend fun submitRedemptionOrder(
        familyId: String,
        parentUid: String,
        childId: String,
        reward: RewardItem,
        originalPoints: Long,
        discountPercent: Long,
        finalPoints: Long,
        discountTitle: String?
    ): Result<Unit> = try {
        val uid = requireUserId()
        val docRef = familyDoc(familyId).collection("redemptions").document()
        val payload = buildMap<String, Any> {
            put("parentUid", parentUid)
            put("childId", childId)
            put("childUid", uid)
            put("rewardId", reward.id)
            put("rewardTitle", reward.title)
            put("originalPoints", originalPoints)
            put("discountPercent", discountPercent)
            put("finalPoints", finalPoints)
            if (!discountTitle.isNullOrBlank()) put("discountTitle", discountTitle.take(80))
            put("status", "pending")
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
        }
        docRef.set(payload).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "families/$familyId/redemptions")
        Result.failure(e)
    }
}
