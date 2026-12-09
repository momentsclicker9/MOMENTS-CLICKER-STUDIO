package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.StaffAssignment
import com.example.data.StaffPayment
import com.example.data.StudioMessage
import com.example.data.StudioNotification
import com.example.data.StudioProfile
import com.example.data.StudioRepository
import com.example.data.StudioUser
import com.example.data.UiState
import com.example.data.UserRole
import com.example.data.extractFirestoreRootError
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

class StaffViewModel(
    private val repository: StudioRepository,
    private val staffUser: StudioUser
) : ViewModel() {

    val assignmentsState: StateFlow<UiState<List<StaffAssignment>>> =
        repository.observeStaffAssignments(staffUser.uid).asUiState("your assigned shifts")

    val notificationsState: StateFlow<UiState<List<StudioNotification>>> =
        repository.observeStaffNotifications(staffUser.uid).asUiState("notifications")

    val messagesState: StateFlow<UiState<List<StudioMessage>>> =
        repository.observeStaffMessages(staffUser.uid).asUiState("messages")

    val paymentsState: StateFlow<UiState<List<StaffPayment>>> =
        repository.observeStaffPayments(staffUser.uid).asUiState("payments")

    val studioProfileState: StateFlow<StudioProfile> =
        repository.observeStudioProfile()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = StudioProfile()
            )

    private val _confirmingIds = MutableStateFlow<Set<String>>(emptySet())
    val confirmingIds: StateFlow<Set<String>> = _confirmingIds.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    fun consumeFeedback() {
        _feedbackMessage.value = null
    }

    fun confirmShift(assignment: StaffAssignment) {
        if (assignment.id in _confirmingIds.value) return
        _confirmingIds.value = _confirmingIds.value + assignment.id
        viewModelScope.launch {
            try {
                repository.confirmStaffShift(assignment, staffUser.fullName)
                    .onSuccess {
                        _feedbackMessage.value = "Shift confirmed for ${assignment.eventName}"
                    }
                    .onFailure {
                        _feedbackMessage.value = it.message ?: "Unable to confirm shift"
                    }
            } finally {
                _confirmingIds.value = _confirmingIds.value - assignment.id
            }
        }
    }

    fun updateProfile(
        fullName: String,
        phone: String,
        specialties: List<String>,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            try {
                repository.updateOwnProfile(fullName, phone, specialties)
                    .onSuccess {
                        _feedbackMessage.value = "Profile & roles updated"
                        onSuccess()
                    }
                    .onFailure {
                        _feedbackMessage.value = it.message ?: "Unable to update profile"
                    }
            } finally {
                _busy.value = false
            }
        }
    }

    fun updatePaymentDetails(
        upiId: String,
        upiQrBase64: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _busy.value = true
            try {
                repository.updateOwnPaymentDetails(upiId, upiQrBase64)
                    .onSuccess {
                        _feedbackMessage.value = "UPI payment details saved"
                        onSuccess()
                    }
                    .onFailure {
                        _feedbackMessage.value = it.message ?: "Unable to save UPI details"
                    }
            } finally {
                _busy.value = false
            }
        }
    }

    fun sendReplyToAdmin(body: String, onSent: () -> Unit = {}) {
        viewModelScope.launch {
            _busy.value = true
            try {
                repository.sendDirectMessage(
                    staffUid = staffUser.uid,
                    staffName = staffUser.fullName,
                    senderName = staffUser.fullName,
                    senderRole = UserRole.STAFF,
                    body = body
                ).onSuccess {
                    _feedbackMessage.value = "Message sent to Studio Admin"
                    onSent()
                }.onFailure {
                    _feedbackMessage.value = it.message ?: "Unable to send message"
                }
            } finally {
                _busy.value = false
            }
        }
    }

    fun markMessagesRead(messages: List<StudioMessage>) {
        viewModelScope.launch {
            repository.markThreadMessagesRead(messages, UserRole.STAFF)
        }
    }

    fun markAllNotificationsRead(notifications: List<StudioNotification>) {
        viewModelScope.launch {
            repository.markAllNotificationsRead(notifications)
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            repository.markNotificationRead(id)
        }
    }

    fun deleteNotification(id: String) {
        viewModelScope.launch {
            repository.deleteNotification(id)
                .onFailure { _feedbackMessage.value = it.message ?: "Unable to clear notification" }
        }
    }

    fun clearAllNotifications(notifications: List<StudioNotification>) {
        viewModelScope.launch {
            repository.clearAllNotifications(notifications)
                .onSuccess { _feedbackMessage.value = "All notifications cleared" }
                .onFailure { _feedbackMessage.value = it.message ?: "Unable to clear notifications" }
        }
    }

    private fun <T> Flow<T>.asUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = extractFirestoreRootError(error)
                Log.w(TAG, "Error observing $label", root)
                emit(UiState.Error(root.message ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    private companion object {
        const val TAG = "StaffViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
