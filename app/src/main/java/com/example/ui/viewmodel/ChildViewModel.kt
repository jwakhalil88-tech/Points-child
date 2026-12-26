package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.DiscountedPrice
import com.example.data.ChildProfile
import com.example.data.DailyTask
import com.example.data.DiscountCampaign
import com.example.data.FamilyRepository
import com.example.data.PointLog
import com.example.data.RedemptionOrder
import com.example.data.RewardItem
import com.example.data.TaskCompletion
import com.example.data.friendlyArabicFirestoreError
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Strictly isolated child ViewModel:
 * Reads ONLY her own profile, her own point logs, her own task completions/redemptions,
 * and shared family rewards/discounts/tasks. Zero access to sister or parent data.
 */
class ChildViewModel(
    private val repository: FamilyRepository,
    val familyId: String,
    val childId: String,
    val childUid: String
) : ViewModel() {

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _errorBanner = MutableStateFlow<String?>(null)
    val errorBanner: StateFlow<String?> = _errorBanner.asStateFlow()

    val childProfileState: StateFlow<UiState<ChildProfile?>> =
        repository.observeSingleChild(familyId, childId, childUid)
            .map<ChildProfile?, UiState<ChildProfile?>> { UiState.Success(it) }
            .catch { error ->
                val fe = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fe == null && error is CancellationException) throw error
                emit(UiState.Error(friendlyArabicFirestoreError(fe ?: error)))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val pointLogs: StateFlow<List<PointLog>> =
        repository.observeChildPointLogs(familyId, childUid).safeList()

    val rewards: StateFlow<List<RewardItem>> =
        repository.observeRewards(familyId, childUid)
            .map { list -> list.filter { it.available && (it.targetChild == "all" || it.targetChild == childId) } }
            .safeList()

    val discounts: StateFlow<List<DiscountCampaign>> =
        repository.observeDiscounts(familyId, childUid)
            .map { list -> list.filter { it.active && (it.targetChild == "all" || it.targetChild == childId) } }
            .safeList()

    val dailyTasks: StateFlow<List<DailyTask>> =
        repository.observeDailyTasks(familyId, childUid)
            .map { list -> list.filter { it.active && (it.targetChild == "all" || it.targetChild == childId) } }
            .safeList()

    val taskCompletions: StateFlow<List<TaskCompletion>> =
        repository.observeChildTaskCompletions(familyId, childUid).safeList()

    val redemptions: StateFlow<List<RedemptionOrder>> =
        repository.observeChildRedemptions(familyId, childUid).safeList()

    fun completeTask(parentUid: String, task: DailyTask) {
        viewModelScope.launch {
            val result = repository.submitTaskCompletion(familyId, parentUid, childId, task)
            result.onSuccess {
                _toastMessage.value = "أحسنتِ! تم إرسال إنجاز المهمة لبابا للمراجعة 🌟"
            }.onFailure { err ->
                _errorBanner.value = friendlyArabicFirestoreError(err)
            }
        }
    }

    fun redeemGift(
        parentUid: String,
        reward: RewardItem,
        price: DiscountedPrice,
        availablePoints: Long
    ) {
        if (availablePoints < price.finalPoints) {
            _errorBanner.value = "رصيدك المتاح غير كافٍ حالياً. أكملي مهامك لتجمعي المزيد!"
            return
        }
        viewModelScope.launch {
            val result = repository.submitRedemptionOrder(
                familyId = familyId,
                parentUid = parentUid,
                childId = childId,
                reward = reward,
                originalPoints = price.originalPoints.toLong(),
                discountPercent = price.discountPercent.toLong(),
                finalPoints = price.finalPoints.toLong(),
                discountTitle = price.discountTitle
            )
            result.onSuccess {
                _toastMessage.value = "يا سلام! تم إرسال طلب هدية «${reward.title}» إلى بابا 🎁"
            }.onFailure { err ->
                _errorBanner.value = friendlyArabicFirestoreError(err)
            }
        }
    }

    fun clearFeedback() {
        _toastMessage.value = null
        _errorBanner.value = null
    }

    private fun <T> Flow<List<T>>.safeList(): StateFlow<List<T>> =
        catch { error ->
            val fe = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fe == null && error is CancellationException) throw error
            _errorBanner.value = friendlyArabicFirestoreError(fe ?: error)
            emit(emptyList())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
}
