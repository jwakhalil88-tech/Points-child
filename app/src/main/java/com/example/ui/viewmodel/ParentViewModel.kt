package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.FamilyUtils
import com.example.core.ParentSecurityHelper
import com.example.data.ChildProfile
import com.example.data.DailyTask
import com.example.data.DiscountCampaign
import com.example.data.Family
import com.example.data.FamilyRepository
import com.example.data.JoinRequest
import com.example.data.ParentSecurity
import com.example.data.PointLog
import com.example.data.RedemptionOrder
import com.example.data.RewardItem
import com.example.data.TaskCompletion
import com.example.data.friendlyArabicFirestoreError
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ParentNotificationEvent(
    val id: Int,
    val title: String,
    val message: String
)

class ParentViewModel(
    private val repository: FamilyRepository,
    val familyId: String,
    val parentUid: String
) : ViewModel() {

    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _isVerifying = MutableStateFlow(false)
    val isVerifying: StateFlow<Boolean> = _isVerifying.asStateFlow()

    private val _needsBiometricRebind = MutableStateFlow(false)
    val needsBiometricRebind: StateFlow<Boolean> = _needsBiometricRebind.asStateFlow()

    private val _previewChildId = MutableStateFlow<String?>(null)
    val previewChildId: StateFlow<String?> = _previewChildId.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _errorBanner = MutableStateFlow<String?>(null)
    val errorBanner: StateFlow<String?> = _errorBanner.asStateFlow()

    private val _notificationEvents = MutableSharedFlow<ParentNotificationEvent>(extraBufferCapacity = 8)
    val notificationEvents: SharedFlow<ParentNotificationEvent> = _notificationEvents.asSharedFlow()

    // Track already-seen pending IDs so initial load doesn't spam notifications
    private var initialRedemptionsSeen = false
    private val seenRedemptionIds = mutableSetOf<String>()
    private var initialCompletionsSeen = false
    private val seenCompletionIds = mutableSetOf<String>()
    private var initialJoinsSeen = false
    private val seenJoinIds = mutableSetOf<String>()

    val familyState: StateFlow<UiState<Family?>> =
        repository.observeFamily(familyId, parentUid)
            .map<Family?, UiState<Family?>> { UiState.Success(it) }
            .unwrapErrors()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val securityState: StateFlow<ParentSecurity?> =
        repository.observeParentSecurity(familyId, parentUid)
            .catch { error ->
                val fe = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fe == null && error is CancellationException) throw error
                emit(null)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val childrenState: StateFlow<UiState<List<ChildProfile>>> =
        repository.observeChildren(familyId, parentUid)
            .map<List<ChildProfile>, UiState<List<ChildProfile>>> { UiState.Success(it) }
            .unwrapErrors()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val pointLogs: StateFlow<List<PointLog>> =
        repository.observeAllPointLogs(familyId, parentUid)
            .safeListState()

    val rewards: StateFlow<List<RewardItem>> =
        repository.observeRewards(familyId, parentUid)
            .safeListState()

    val discounts: StateFlow<List<DiscountCampaign>> =
        repository.observeDiscounts(familyId, parentUid)
            .safeListState()

    val dailyTasks: StateFlow<List<DailyTask>> =
        repository.observeDailyTasks(familyId, parentUid)
            .safeListState()

    val taskCompletions: StateFlow<List<TaskCompletion>> =
        repository.observeAllTaskCompletions(familyId, parentUid)
            .onEach { list ->
                val pending = list.filter { it.status == "pending" }
                if (!initialCompletionsSeen) {
                    seenCompletionIds.addAll(pending.map { it.id })
                    initialCompletionsSeen = true
                } else {
                    pending.filter { it.id !in seenCompletionIds }.forEach { comp ->
                        seenCompletionIds.add(comp.id)
                        _notificationEvents.tryEmit(
                            ParentNotificationEvent(
                                id = comp.id.hashCode(),
                                title = "إنجاز مهمة يومية ⭐",
                                message = "أنهت ${FamilyUtils.childDisplayName(comp.childId)} مهمة: ${comp.taskTitle} (+${comp.points} نقطة)"
                            )
                        )
                    }
                }
            }
            .safeListState()

    val redemptions: StateFlow<List<RedemptionOrder>> =
        repository.observeAllRedemptions(familyId, parentUid)
            .onEach { list ->
                val pending = list.filter { it.status == "pending" }
                if (!initialRedemptionsSeen) {
                    seenRedemptionIds.addAll(pending.map { it.id })
                    initialRedemptionsSeen = true
                } else {
                    pending.filter { it.id !in seenRedemptionIds }.forEach { order ->
                        seenRedemptionIds.add(order.id)
                        _notificationEvents.tryEmit(
                            ParentNotificationEvent(
                                id = order.id.hashCode(),
                                title = "طلب استبدال هدية 🎁",
                                message = "قامت ${FamilyUtils.childDisplayName(order.childId)} باستبدال ${order.finalPoints} نقطة بهدية: ${order.rewardTitle}"
                            )
                        )
                    }
                }
            }
            .safeListState()

    val joinRequests: StateFlow<List<JoinRequest>> =
        repository.observeJoinRequests(familyId, parentUid)
            .onEach { list ->
                val pending = list.filter { it.status == "pending" }
                if (!initialJoinsSeen) {
                    seenJoinIds.addAll(pending.map { it.id })
                    initialJoinsSeen = true
                } else {
                    pending.filter { it.id !in seenJoinIds }.forEach { req ->
                        seenJoinIds.add(req.id)
                        _notificationEvents.tryEmit(
                            ParentNotificationEvent(
                                id = req.id.hashCode(),
                                title = "طلب ربط جهاز طفلة 📱",
                                message = "يطلب الجهاز '${req.displayName}' الارتباط بحساب ${FamilyUtils.childDisplayName(req.requestedChild)}"
                            )
                        )
                    }
                }
            }
            .safeListState()

    // --- AUTH / LOCK ---

    fun unlockWithBiometricSuccess() {
        _authError.value = null
        _needsBiometricRebind.value = false
        _isUnlocked.value = true
    }

    fun onBiometricInvalidated() {
        _needsBiometricRebind.value = true
        _authError.value = "تغيّرت بصمات الهاتف. أدخل كلمة المرور أولاً لإعادة ربط بصمتك الحقيقية بأمان."
    }

    fun onBiometricError(msg: String) {
        _authError.value = msg
    }

    fun unlockWithPassword(password: String) {
        if (password.isBlank()) {
            _authError.value = "يرجى إدخال كلمة المرور."
            return
        }
        _isVerifying.value = true
        _authError.value = null
        viewModelScope.launch {
            val sec = securityState.value
            val salt = sec?.passwordSaltHex ?: ParentSecurityHelper.BOOTSTRAP_SALT_HEX
            val hash = sec?.passwordHashHex ?: ParentSecurityHelper.BOOTSTRAP_HASH_HEX
            val iters = (sec?.iterations ?: ParentSecurityHelper.DEFAULT_ITERATIONS.toLong()).toInt()

            val verified = withContext(Dispatchers.Default) {
                ParentSecurityHelper.verifyPassword(password, salt, hash, iters)
            }
            _isVerifying.value = false
            if (verified) {
                if (_needsBiometricRebind.value) {
                    ParentSecurityHelper.resetBiometricKeyAfterPasswordVerification()
                    _needsBiometricRebind.value = false
                }
                _isUnlocked.value = true
            } else {
                _authError.value = "كلمة المرور غير صحيحة."
            }
        }
    }

    fun lockDashboard() {
        _previewChildId.value = null
        _isUnlocked.value = false
        _authError.value = null
    }

    fun openChildPreview(childId: String) {
        _previewChildId.value = childId
    }

    fun closeChildPreview() {
        _previewChildId.value = null
    }

    fun clearFeedback() {
        _toastMessage.value = null
        _errorBanner.value = null
    }

    // --- ACTIONS ---

    fun adjustPoints(child: ChildProfile, delta: Long, reason: String) {
        val category = if (delta > 0) "reward" else "penalty"
        runAction(
            successMsg = if (delta > 0) "تم منح +$delta نقطة لـ ${child.name}" else "تم خصم ${-delta} نقطة من ${child.name}"
        ) {
            repository.adjustChildPoints(familyId, child, delta, reason, category)
        }
    }

    fun saveReward(
        family: Family,
        rewardId: String?,
        title: String,
        description: String,
        pricePoints: Long,
        iconKey: String,
        targetChild: String,
        available: Boolean
    ) {
        runAction(successMsg = if (rewardId == null) "تمت إضافة الهدية للمتجر" else "تم تحديث الهدية") {
            repository.saveReward(family, rewardId, title, description, pricePoints, iconKey, targetChild, available)
        }
    }

    fun deleteReward(rewardId: String) {
        runAction(successMsg = "تم حذف الهدية") {
            repository.deleteReward(familyId, rewardId)
        }
    }

    fun saveDiscount(
        family: Family,
        title: String,
        percent: Long,
        startDateKey: String,
        endDateKey: String,
        targetChild: String,
        occasion: String
    ) {
        runAction(successMsg = "تم تفعيل عرض الخصم $percent%") {
            repository.saveDiscount(family, title, percent, startDateKey, endDateKey, targetChild, occasion)
        }
    }

    fun toggleDiscount(discountId: String, active: Boolean) {
        runAction(successMsg = if (active) "تم تفعيل الخصم" else "تم إيقاف الخصم") {
            repository.toggleDiscountActive(familyId, discountId, active)
        }
    }

    fun deleteDiscount(discountId: String) {
        runAction(successMsg = "تم حذف الخصم") {
            repository.deleteDiscount(familyId, discountId)
        }
    }

    fun saveDailyTask(
        family: Family,
        taskId: String?,
        title: String,
        description: String,
        points: Long,
        iconKey: String,
        targetChild: String,
        active: Boolean
    ) {
        runAction(successMsg = if (taskId == null) "تمت إضافة المهمة اليومية" else "تم تحديث المهمة") {
            repository.saveDailyTask(family, taskId, title, description, points, iconKey, targetChild, active)
        }
    }

    fun deleteDailyTask(taskId: String) {
        runAction(successMsg = "تم حذف المهمة") {
            repository.deleteDailyTask(familyId, taskId)
        }
    }

    fun seedStarterTasks(family: Family) {
        runAction(successMsg = "تمت إضافة المهام اليومية المقترحة!") {
            repository.seedStarterDailyTasks(family)
        }
    }

    fun resolveTask(completion: TaskCompletion, child: ChildProfile, approve: Boolean, note: String = "") {
        runAction(successMsg = if (approve) "تمت الموافقة ومنح +${completion.points} نقطة" else "تم رفض المهمة") {
            repository.resolveTaskCompletion(familyId, completion, child, approve, note)
        }
    }

    fun resolveOrder(order: RedemptionOrder, child: ChildProfile, newStatus: String, note: String = "") {
        val msg = when (newStatus) {
            "approved" -> "تمت الموافقة وخصم ${order.finalPoints} نقطة"
            "delivered" -> "تم تسليم الهدية 🎉"
            else -> "تم رفض الطلب"
        }
        runAction(successMsg = msg) {
            repository.resolveRedemption(familyId, order, child, newStatus, note)
        }
    }

    fun approveJoin(family: Family, req: JoinRequest) {
        runAction(successMsg = "تم ربط جهاز ${FamilyUtils.childDisplayName(req.requestedChild)} بنجاح!") {
            repository.approveJoinRequest(family, req)
        }
    }

    fun rejectJoin(req: JoinRequest) {
        runAction(successMsg = "تم رفض طلب الربط") {
            repository.rejectJoinRequest(familyId, req.requesterUid)
        }
    }

    fun changePassword(newPassword: String) {
        runAction(successMsg = "تم تحديث كلمة مرور الأب بأمان") {
            repository.updateParentPassword(familyId, newPassword)
        }
    }

    fun toggleBiometricSetting(enabled: Boolean) {
        runAction(successMsg = if (enabled) "تم تفعيل الدخول بالبصمة" else "تم إيقاف الدخول بالبصمة") {
            repository.setBiometricEnabled(familyId, enabled)
        }
    }

    private fun runAction(successMsg: String, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            val result = block()
            result.onSuccess {
                _toastMessage.value = successMsg
            }.onFailure { err ->
                _errorBanner.value = friendlyArabicFirestoreError(err)
            }
        }
    }

    private fun <T> Flow<List<T>>.safeListState(): StateFlow<List<T>> =
        catch { error ->
            val fe = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fe == null && error is CancellationException) throw error
            _errorBanner.value = friendlyArabicFirestoreError(fe ?: error)
            emit(emptyList())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private fun <T> Flow<UiState<T>>.unwrapErrors(): Flow<UiState<T>> = catch { error ->
        val fe = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
        if (fe == null && error is CancellationException) throw error
        emit(UiState.Error(friendlyArabicFirestoreError(fe ?: error)))
    }
}
