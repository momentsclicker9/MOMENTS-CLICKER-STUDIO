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
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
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

sealed interface UsernameAvailability {
    data object Idle : UsernameAvailability
    data object Checking : UsernameAvailability
    data object Available : UsernameAvailability
    data class Unavailable(val reason: String) : UsernameAvailability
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

    private val _usernameAvailability = MutableStateFlow<UsernameAvailability>(UsernameAvailability.Idle)
    val usernameAvailability: StateFlow<UsernameAvailability> = _usernameAvailability.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _formError = MutableStateFlow<String?>(null)
    val formError: StateFlow<String?> = _formError.asStateFlow()

    private var usernameCheckJob: Job? = null

    fun checkUsernameLive(rawInput: String) {
        usernameCheckJob?.cancel()
        val normalized = StudioRepository.normalizeUsername(rawInput)
        if (normalized.isEmpty()) {
            _usernameAvailability.value = UsernameAvailability.Idle
            return
        }
        if (!StudioRepository.isValidUsernameFormat(normalized)) {
            _usernameAvailability.value = UsernameAvailability.Unavailable(
                "Use 3–30 lowercase letters, numbers, or underscores"
            )
            return
        }
        _usernameAvailability.value = UsernameAvailability.Checking
        usernameCheckJob = viewModelScope.launch {
            delay(350L)
            val result = repository.isUsernameAvailable(normalized)
            result.fold(
                onSuccess = { available ->
                    _usernameAvailability.value = if (available) {
                        UsernameAvailability.Available
                    } else {
                        UsernameAvailability.Unavailable("@$normalized is already taken")
                    }
                },
                onFailure = { err ->
                    _usernameAvailability.value = UsernameAvailability.Unavailable(
                        err.message ?: "Could not check username"
                    )
                }
            )
        }
    }

    fun clearError() {
        _formError.value = null
    }

    fun submitOnboarding(
        fullName: String,
        username: String,
        phone: String,
        specialty: String,
        asAdmin: Boolean
    ) {
        if (_isSubmitting.value) return
        _formError.value = null
        _isSubmitting.value = true
        viewModelScope.launch {
            val result = repository.registerUserProfile(
                fullName = fullName,
                rawUsername = username,
                phone = phone,
                specialty = specialty,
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
