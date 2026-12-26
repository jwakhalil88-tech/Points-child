package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class MemberLink(
    @DocumentId val id: String = "",
    val userId: String = "",
    val familyId: String = "",
    val role: String = "", // "parent" | "jawa" | "emma"
    val displayName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Family(
    @DocumentId val id: String = "",
    val parentUid: String = "",
    val inviteCode: String = "",
    val familyName: String = "عائلة جوى وإيما",
    val jawaUid: String? = null,
    val emmaUid: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ParentSecurity(
    @DocumentId val id: String = "",
    val parentUid: String = "",
    val passwordSaltHex: String = "",
    val passwordHashHex: String = "",
    val iterations: Long = 120_000L,
    val biometricEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class JoinRequest(
    @DocumentId val id: String = "",
    val parentUid: String = "",
    val requesterUid: String = "",
    val requestedChild: String = "jawa", // "jawa" | "emma"
    val displayName: String = "",
    val status: String = "pending", // "pending" | "approved" | "rejected"
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChildProfile(
    @DocumentId val id: String = "",
    val parentUid: String = "",
    val childId: String = "", // "jawa" | "emma"
    val childUid: String? = null,
    val name: String = "",
    val birthDateIso: String = "",
    val totalPoints: Long = 0L,
    val lifetimeEarned: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PointLog(
    @DocumentId val id: String = "",
    val parentUid: String = "",
    val childId: String = "",
    val childUid: String? = null,
    val delta: Long = 0L,
    val reason: String = "",
    val category: String = "reward", // "reward" | "penalty" | "task" | "redemption" | "bonus"
    val dateKey: String = "",
    val weekKey: String = "",
    val monthKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RewardItem(
    @DocumentId val id: String = "",
    val parentUid: String = "",
    val memberUids: List<String> = emptyList(),
    val title: String = "",
    val description: String = "",
    val pricePoints: Long = 100L,
    val iconKey: String = "gift",
    val targetChild: String = "all", // "all" | "jawa" | "emma"
    val available: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DiscountCampaign(
    @DocumentId val id: String = "",
    val parentUid: String = "",
    val memberUids: List<String> = emptyList(),
    val title: String = "",
    val percent: Long = 10L,
    val startDateKey: String = "",
    val endDateKey: String = "",
    val targetChild: String = "all", // "all" | "jawa" | "emma"
    val occasion: String = "special", // "birthday" | "holiday" | "special"
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyTask(
    @DocumentId val id: String = "",
    val parentUid: String = "",
    val memberUids: List<String> = emptyList(),
    val title: String = "",
    val description: String = "",
    val points: Long = 50L,
    val iconKey: String = "star",
    val targetChild: String = "all", // "all" | "jawa" | "emma"
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TaskCompletion(
    @DocumentId val id: String = "",
    val parentUid: String = "",
    val childId: String = "",
    val childUid: String = "",
    val taskId: String = "",
    val taskTitle: String = "",
    val points: Long = 0L,
    val dateKey: String = "",
    val status: String = "pending", // "pending" | "approved" | "rejected"
    val parentNote: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RedemptionOrder(
    @DocumentId val id: String = "",
    val parentUid: String = "",
    val childId: String = "",
    val childUid: String = "",
    val rewardId: String = "",
    val rewardTitle: String = "",
    val originalPoints: Long = 0L,
    val discountPercent: Long = 0L,
    val finalPoints: Long = 0L,
    val discountTitle: String? = null,
    val status: String = "pending", // "pending" | "approved" | "delivered" | "rejected"
    val parentNote: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
