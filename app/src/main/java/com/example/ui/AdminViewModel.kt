package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Booking
import com.example.data.BookingStatus
import com.example.data.Client
import com.example.data.EventDraft
import com.example.data.ShootEvent
import com.example.data.StaffAssignment
import com.example.data.StudioNotification
import com.example.data.StudioRepository
import com.example.data.StudioUser
import com.example.data.UiState
import com.example.data.UserStatus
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

data class ConflictPrompt(
    val event: ShootEvent,
    val staff: StudioUser,
    val dutyRole: String,
    val reportingTime: String,
    val notes: String,
    val conflicts: List<StaffAssignment>
)

class AdminViewModel(
    private val repository: StudioRepository,
    private val adminUser: StudioUser
) : ViewModel() {

    val usersState: StateFlow<UiState<List<StudioUser>>> =
        repository.observeAllUsers().asUiState("team members")

    val clientsState: StateFlow<UiState<List<Client>>> =
        repository.observeAllClients().asUiState("clients")

    val bookingsState: StateFlow<UiState<List<Booking>>> =
        repository.observeAllBookings().asUiState("bookings")

    val eventsState: StateFlow<UiState<List<ShootEvent>>> =
        repository.observeAllEvents().asUiState("shoot events")

    val assignmentsState: StateFlow<UiState<List<StaffAssignment>>> =
        repository.observeAllAssignments().asUiState("crew assignments")

    val notificationsState: StateFlow<UiState<List<StudioNotification>>> =
        repository.observeAdminNotifications().asUiState("notifications")

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _conflictPrompt = MutableStateFlow<ConflictPrompt?>(null)
    val conflictPrompt: StateFlow<ConflictPrompt?> = _conflictPrompt.asStateFlow()

    fun consumeFeedback() {
        _feedbackMessage.value = null
    }

    fun dismissConflictPrompt() {
        _conflictPrompt.value = null
    }

    // --- CLIENTS ---

    fun saveClient(
        clientId: String?,
        fullName: String,
        whatsappPhone: String,
        altPhone: String,
        city: String,
        notes: String,
        onSuccess: () -> Unit
    ) {
        runAction {
            repository.saveClient(clientId, fullName, whatsappPhone, altPhone, city, notes)
                .onSuccess {
                    _feedbackMessage.value = if (clientId == null) "Client added" else "Client updated"
                    onSuccess()
                }
                .onFailure { _feedbackMessage.value = it.message ?: "Failed to save client" }
        }
    }

    fun deleteClient(clientId: String) {
        runAction {
            repository.deleteClient(clientId)
                .onSuccess { _feedbackMessage.value = "Client removed" }
                .onFailure { _feedbackMessage.value = it.message ?: "Failed to delete client" }
        }
    }

    // --- MULTI-DAY BOOKINGS & EVENTS ---

    fun createMultiDayBooking(
        client: Client,
        title: String,
        status: BookingStatus,
        notes: String,
        events: List<EventDraft>,
        onSuccess: () -> Unit
    ) {
        val totalAssigned = events.sumOf { it.crewDrafts.size }
        runAction {
            repository.createMultiDayBooking(client, title, status, notes, events, adminUser.fullName)
                .onSuccess {
                    _feedbackMessage.value = if (totalAssigned > 0) {
                        "Booking saved with ${events.size} date(s) & $totalAssigned staff assigned"
                    } else {
                        "Booking created with ${events.size} shoot date(s)"
                    }
                    onSuccess()
                }
                .onFailure { _feedbackMessage.value = it.message ?: "Failed to create booking" }
        }
    }

    fun updateAssignmentRole(
        assignment: StaffAssignment,
        dutyRole: String,
        reportingTime: String,
        onSuccess: () -> Unit = {}
    ) {
        runAction {
            repository.updateAssignmentRole(assignment, dutyRole, reportingTime)
                .onSuccess {
                    _feedbackMessage.value = "${assignment.staffName} updated to $dutyRole"
                    onSuccess()
                }
                .onFailure { _feedbackMessage.value = it.message ?: "Failed to update staff role" }
        }
    }

    fun updateBookingStatus(bookingId: String, status: BookingStatus) {
        runAction {
            repository.updateBookingStatus(bookingId, status)
                .onSuccess { _feedbackMessage.value = "Stage updated to ${status.label}" }
                .onFailure { _feedbackMessage.value = it.message ?: "Failed to update stage" }
        }
    }

    fun addEventToBooking(booking: Booking, draft: EventDraft, onSuccess: () -> Unit) {
        runAction {
            repository.addEventToBooking(booking, draft)
                .onSuccess {
                    _feedbackMessage.value = "Shoot date added to ${booking.title}"
                    onSuccess()
                }
                .onFailure { _feedbackMessage.value = it.message ?: "Failed to add shoot date" }
        }
    }

    fun updateEvent(event: ShootEvent, draft: EventDraft, onSuccess: () -> Unit) {
        runAction {
            repository.updateEvent(event, draft, adminUser.fullName)
                .onSuccess {
                    _feedbackMessage.value = "Event updated & assigned crew notified"
                    onSuccess()
                }
                .onFailure { _feedbackMessage.value = it.message ?: "Failed to update event" }
        }
    }

    fun deleteBooking(bookingId: String, onSuccess: () -> Unit) {
        runAction {
            repository.deleteBookingCascade(bookingId)
                .onSuccess {
                    _feedbackMessage.value = "Booking deleted"
                    onSuccess()
                }
                .onFailure { _feedbackMessage.value = it.message ?: "Failed to delete booking" }
        }
    }

    // --- SHIFT ASSIGNMENTS WITH DOUBLE-BOOKING GUARDRAIL ---

    fun requestAssignStaff(
        event: ShootEvent,
        staff: StudioUser,
        dutyRole: String,
        reportingTime: String,
        notes: String,
        onAssigned: () -> Unit
    ) {
        runAction {
            val conflictCheck = repository.checkStaffConflicts(
                staffUid = staff.uid,
                eventDate = event.eventDate,
                excludeEventId = event.id
            )
            conflictCheck.fold(
                onSuccess = { conflicts ->
                    if (conflicts.isNotEmpty()) {
                        _conflictPrompt.value = ConflictPrompt(
                            event = event,
                            staff = staff,
                            dutyRole = dutyRole,
                            reportingTime = reportingTime,
                            notes = notes,
                            conflicts = conflicts
                        )
                    } else {
                        commitAssignment(event, staff, dutyRole, reportingTime, notes, onAssigned)
                    }
                },
                onFailure = {
                    _feedbackMessage.value = it.message ?: "Unable to verify staff schedule conflicts"
                }
            )
        }
    }

    fun confirmOverrideConflict(onAssigned: () -> Unit) {
        val pending = _conflictPrompt.value ?: return
        _conflictPrompt.value = null
        runAction {
            commitAssignment(
                event = pending.event,
                staff = pending.staff,
                dutyRole = pending.dutyRole,
                reportingTime = pending.reportingTime,
                notes = pending.notes,
                onAssigned = onAssigned
            )
        }
    }

    private suspend fun commitAssignment(
        event: ShootEvent,
        staff: StudioUser,
        dutyRole: String,
        reportingTime: String,
        notes: String,
        onAssigned: () -> Unit
    ) {
        repository.assignStaffToEvent(
            event = event,
            staff = staff,
            dutyRole = dutyRole,
            reportingTime = reportingTime,
            notes = notes,
            adminName = adminUser.fullName
        ).onSuccess {
            _feedbackMessage.value = "${staff.fullName} assigned as $dutyRole"
            onAssigned()
        }.onFailure {
            _feedbackMessage.value = it.message ?: "Failed to assign crew member"
        }
    }

    fun removeAssignment(assignment: StaffAssignment) {
        runAction {
            repository.removeStaffAssignment(assignment, adminUser.fullName)
                .onSuccess { _feedbackMessage.value = "${assignment.staffName} removed from shift" }
                .onFailure { _feedbackMessage.value = it.message ?: "Failed to remove shift" }
        }
    }

    // --- TEAM APPROVAL & ACCOUNT CONTROLS ---

    fun approveStaff(staff: StudioUser) {
        runAction {
            repository.approveStaffMember(staff, adminUser.fullName)
                .onSuccess { _feedbackMessage.value = "${staff.fullName} approved" }
                .onFailure { _feedbackMessage.value = it.message ?: "Failed to approve staff" }
        }
    }

    fun rejectPendingStaff(staff: StudioUser) {
        runAction {
            repository.rejectAndRemovePendingStaff(staff)
                .onSuccess { _feedbackMessage.value = "Removed pending request for ${staff.fullName}" }
                .onFailure { _feedbackMessage.value = it.message ?: "Failed to reject request" }
        }
    }

    fun toggleStaffDisabled(staff: StudioUser) {
        val next = if (staff.statusEnum() == UserStatus.DISABLED) {
            UserStatus.APPROVED
        } else {
            UserStatus.DISABLED
        }
        runAction {
            repository.updateStaffStatus(staff.uid, next)
                .onSuccess {
                    _feedbackMessage.value = if (next == UserStatus.DISABLED) {
                        "${staff.fullName} disabled"
                    } else {
                        "${staff.fullName} reactivated"
                    }
                }
                .onFailure { _feedbackMessage.value = it.message ?: "Failed to update account status" }
        }
    }

    fun updateStaffSpecialty(staff: StudioUser, specialty: String) {
        runAction {
            repository.updateStaffSpecialty(staff.uid, specialty)
                .onSuccess { _feedbackMessage.value = "Updated ${staff.fullName}'s role" }
                .onFailure { _feedbackMessage.value = it.message ?: "Failed to update role" }
        }
    }

    fun promoteToAdmin(staff: StudioUser) {
        runAction {
            repository.promoteToAdmin(staff)
                .onSuccess { _feedbackMessage.value = "${staff.fullName} promoted to Studio Admin" }
                .onFailure { _feedbackMessage.value = it.message ?: "Failed to promote member" }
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

    private fun runAction(block: suspend () -> Unit) {
        viewModelScope.launch {
            _busy.value = true
            try {
                block()
            } finally {
                _busy.value = false
            }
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
        const val TAG = "AdminViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
