package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.StaffAssignment
import com.example.data.StudioNotification
import com.example.data.StudioRepository
import com.example.data.StudioUser
import com.example.data.UiState
import com.example.data.extractFirestoreRootError
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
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
        repository.observeStaffAssignments(staffUser.uid)
            .map<List<StaffAssignment>, UiState<List<StaffAssignment>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = extractFirestoreRootError(error)
                Log.w(TAG, "Error observing staff assignments", root)
                emit(UiState.Error(root.message ?: "Failed to load your assigned shifts"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val notificationsState: StateFlow<UiState<List<StudioNotification>>> =
        repository.observeStaffNotifications(staffUser.uid)
            .map<List<StudioNotification>, UiState<List<StudioNotification>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = extractFirestoreRootError(error)
                Log.w(TAG, "Error observing staff notifications", root)
                emit(UiState.Error(root.message ?: "Failed to load notifications"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    private val _confirmingIds = MutableStateFlow<Set<String>>(emptySet())
    val confirmingIds: StateFlow<Set<String>> = _confirmingIds.asStateFlow()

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

    fun updateProfile(fullName: String, phone: String, specialty: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            repository.updateOwnProfile(fullName, phone, specialty)
                .onSuccess {
                    _feedbackMessage.value = "Profile updated"
                    onSuccess()
                }
                .onFailure {
                    _feedbackMessage.value = it.message ?: "Unable to update profile"
                }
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

    private companion object {
        const val TAG = "StaffViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
