package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.StudioRepository
import com.example.data.StudioUser
import com.example.data.UserRole
import com.example.data.UserStatus
import com.example.data.extractFirestoreRootError
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface SessionRoute {
    data object Loading : SessionRoute
    data class NeedsOnboarding(val canSetupAsAdmin: Boolean) : SessionRoute
    data class PendingApproval(val user: StudioUser) : SessionRoute
    data class DisabledAccount(val user: StudioUser) : SessionRoute
    data class AdminHome(val user: StudioUser) : SessionRoute
    data class StaffHome(val user: StudioUser) : SessionRoute
    data class Error(val message: String) : SessionRoute
}

class SessionViewModel(
    private val repository: StudioRepository,
    private val currentUserId: String
) : ViewModel() {

    private val isBootstrappedAdmin: Boolean = repository.isCurrentUserBootstrappedAdmin()

    val sessionRoute: StateFlow<SessionRoute> = combine(
        repository.observeUserProfile(currentUserId),
        repository.observeIsAdminRegistry(currentUserId)
    ) { profile, inAdminRegistry ->
        val isTrustedAdmin = isBootstrappedAdmin || inAdminRegistry
        when {
            profile == null -> SessionRoute.NeedsOnboarding(canSetupAsAdmin = isTrustedAdmin)
            profile.statusEnum() == UserStatus.DISABLED && !isTrustedAdmin ->
                SessionRoute.DisabledAccount(profile)
            isTrustedAdmin || (profile.roleEnum() == UserRole.ADMIN && profile.statusEnum() == UserStatus.APPROVED) ->
                SessionRoute.AdminHome(profile)
            profile.statusEnum() == UserStatus.PENDING ->
                SessionRoute.PendingApproval(profile)
            profile.statusEnum() == UserStatus.APPROVED ->
                SessionRoute.StaffHome(profile)
            else -> SessionRoute.DisabledAccount(profile)
        }
    }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = extractFirestoreRootError(error)
            Log.w(TAG, "Session stream failed", root)
            emit(SessionRoute.Error(root.message ?: "Unable to sync your studio account."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = SessionRoute.Loading
        )

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _formError = MutableStateFlow<String?>(null)
    val formError: StateFlow<String?> = _formError.asStateFlow()

    fun clearError() {
        _formError.value = null
    }

    fun submitOnboarding(
        fullName: String,
        phone: String,
        specialties: List<String>,
        asAdmin: Boolean
    ) {
        if (_isSubmitting.value) return
        _formError.value = null
        _isSubmitting.value = true
        viewModelScope.launch {
            val result = repository.registerUserProfile(
                fullName = fullName,
                phone = phone,
                specialties = specialties,
                asAdmin = asAdmin
            )
            _isSubmitting.value = false
            result.onFailure { err ->
                _formError.value = err.message ?: "Registration failed. Please try again."
            }
        }
    }

    private companion object {
        const val TAG = "SessionViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
