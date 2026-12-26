package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FamilyRepository
import com.example.data.JoinRequest
import com.example.data.MemberLink
import com.example.data.friendlyArabicFirestoreError
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class SessionViewModel(
    private val repository: FamilyRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _pendingFamilyCode = MutableStateFlow<String?>(null)
    val pendingFamilyCode: StateFlow<String?> = _pendingFamilyCode.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    val memberLinkState: StateFlow<UiState<MemberLink?>> =
        repository.observeMemberLink(currentUserId)
            .map<MemberLink?, UiState<MemberLink?>> { UiState.Success(it) }
            .unwrapFirestoreErrors()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val myJoinRequest: StateFlow<JoinRequest?> = _pendingFamilyCode
        .flatMapLatest { code ->
            if (code.isNullOrBlank()) flowOf(null)
            else repository.observeMyJoinRequest(code, currentUserId)
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    emit(null)
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    fun createFamily(familyName: String, parentDisplayName: String) {
        if (_isBusy.value) return
        _isBusy.value = true
        _errorMessage.value = null
        _statusMessage.value = null
        viewModelScope.launch {
            val result = repository.createFamily(familyName, parentDisplayName)
            _isBusy.value = false
            result.onSuccess {
                _statusMessage.value = "تم إنشاء حساب العائلة بنجاح!"
            }.onFailure { err ->
                _errorMessage.value = friendlyArabicFirestoreError(err)
            }
        }
    }

    fun requestJoinFamily(inviteCode: String, childId: String, displayName: String) {
        if (_isBusy.value) return
        _isBusy.value = true
        _errorMessage.value = null
        _statusMessage.value = null
        viewModelScope.launch {
            val result = repository.submitChildJoinRequest(inviteCode, childId, displayName)
            _isBusy.value = false
            result.onSuccess { cleanCode ->
                _pendingFamilyCode.value = cleanCode
                _statusMessage.value = "تم إرسال طلب الربط إلى جهاز الأب. انتظر موافقته ليفتح حسابك تلقائياً!"
            }.onFailure { err ->
                _errorMessage.value = friendlyArabicFirestoreError(err)
            }
        }
    }

    fun clearFeedback() {
        _statusMessage.value = null
        _errorMessage.value = null
    }

    private fun <T> Flow<UiState<T>>.unwrapFirestoreErrors(): Flow<UiState<T>> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        emit(UiState.Error(friendlyArabicFirestoreError(rootError)))
    }
}
