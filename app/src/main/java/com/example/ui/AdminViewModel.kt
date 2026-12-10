package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Booking
import com.example.data.BookingStatus
import com.example.data.Client
import com.example.data.ClientImportCandidate
import com.example.data.EventDraft
import com.example.data.PaymentStatus
import com.example.data.ShootEvent
import com.example.data.StaffAssignment
import com.example.data.StaffPayment
import com.example.data.StudioMessage
import com.example.data.StudioNotification
import com.example.data.StudioProfile
import com.example.data.StudioRepository
import com.example.data.StudioUser
import com.example.data.UiState
import com.example.data.UserRole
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
    val dutyRoles: List<String>,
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

    val messagesState: StateFlow<UiState<List<StudioMessage>>> =
        repository.observeAllMessages().asUiState("messages")

    val paymentsState: StateFlow<UiState<List<StaffPayment>>> =
        repository.observeAllPayments().asUiState("payments")

    val studioProfileState: StateFlow<StudioProfile> =
        repository.observeStudioProfile()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = StudioProfile()
            )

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

    fun importClients(
        candidates: List<ClientImportCandidate>,
        onSuccess: (Int) -> Unit
    ) {
        runAction {
            repository.importClientsBatch(candidates)
                .onSuccess { count ->
                    _feedbackMessage.value = "Imported $count client${if (count == 1) "" else "s"} from spreadsheet"
                    onSuccess(count)
                }
                .onFailure {
                    _feedbackMessage.value = it.message ?: "Failed to import clients"
                }
        }
    }

    fun saveStudioProfile(
        studioName: String,
        phoneNumbers: List<String>,
        email: String,
        address: String,
        qrCodeBase64: String,
        onSuccess: () -> Unit
    ) {
        runAction {
            repository.saveStudioProfile(studioName, phoneNumbers, email, address, qrCodeBase64)
                .onSuccess {
                    _feedbackMessage.value = "Studio details updated"
                    onSuccess()
                }
                .onFailure {
                    _feedbackMessage.value = it.message ?: "Unable to update studio details"
                }
        }
    }

    fun resetAllStudioData(
        context: Context,
        onResetComplete: () -> Unit
    ) {
        runAction {
            repository.wipeAllStudioData(context)
                .onSuccess {
                    onResetComplete()
                }
                .onFailure {
                    _feedbackMessage.value = it.message ?: "Unable to reset studio data"
                }
        }
    }

    fun deleteTeamMember(
        member: StudioUser,
        onSuccess: () -> Unit = {}
    ) {
        runAction {
            repository.deleteTeamMember(member)
                .onSuccess {
                    _feedbackMessage.value = "${member.fullName} permanently deleted"
                    onSuccess()
                }
                .onFailure {
                    _feedbackMessage.value = it.message ?: "Unable to delete team member"
                }
        }
    }

    fun wipeAllClients() {
        runAction {
            repository.wipeAllClientsAndBookings()
                .onSuccess { count ->
                    _feedbackMessage.value = "Wiped all clients ($count) and linked bookings"
                }
                .onFailure {
                    _feedbackMessage.value = it.message ?: "Unable to wipe clients"
                }
        }
    }

    fun wipeAllTeamMembers() {
        runAction {
            repository.wipeAllTeamMembers()
                .onSuccess { count ->
                    _feedbackMessage.value = "Wiped $count team member${if (count == 1) "" else "s"} and their records"
                }
                .onFailure {
                    _feedbackMessage.value = it.message ?: "Unable to wipe team members"
                }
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

    fun updateAssignmentRoles(
        assignment: StaffAssignment,
        dutyRoles: List<String>,
        reportingTime: String,
        onSuccess: () -> Unit = {}
    ) {
        runAction {
            repository.updateAssignmentRoles(assignment, dutyRoles, reportingTime, adminUser.fullName)
                .onSuccess {
                    _feedbackMessage.value = "${assignment.staffName} updated to ${dutyRoles.joinToString(" • ")}"
                    onSuccess()
                }
                .onFailure { _feedbackMessage.value = it.message ?: "Failed to update staff roles" }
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

    // --- SHIFT ASSIGNMENTS WITH MULTI-ROLE & DOUBLE-BOOKING GUARDRAIL ---

    fun requestAssignStaff(
        event: ShootEvent,
        staff: StudioUser,
        dutyRoles: List<String>,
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
                            dutyRoles = dutyRoles,
                            reportingTime = reportingTime,
                            notes = notes,
                            conflicts = conflicts
                        )
                    } else {
                        commitAssignment(event, staff, dutyRoles, reportingTime, notes, onAssigned)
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
                dutyRoles = pending.dutyRoles,
                reportingTime = pending.reportingTime,
                notes = pending.notes,
                onAssigned = onAssigned
            )
        }
    }

    private suspend fun commitAssignment(
        event: ShootEvent,
        staff: StudioUser,
        dutyRoles: List<String>,
        reportingTime: String,
        notes: String,
        onAssigned: () -> Unit
    ) {
        repository.assignStaffToEvent(
            event = event,
            staff = staff,
            dutyRoles = dutyRoles,
            reportingTime = reportingTime,
            notes = notes,
            adminName = adminUser.fullName
        ).onSuccess {
            _feedbackMessage.value = "${staff.fullName} assigned as ${dutyRoles.joinToString(" • ")}"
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

    // --- TEAM APPROVAL, MULTI-ROLES, MESSAGES & PAYMENTS ---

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
            repository.updateStaffStatus(staff.uid, next, adminUser.fullName)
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

    fun updateStaffSpecialties(staff: StudioUser, specialties: List<String>) {
        runAction {
            repository.updateStaffSpecialties(staff.uid, specialties, adminUser.fullName)
                .onSuccess { _feedbackMessage.value = "Updated ${staff.fullName}'s roles & notified staff" }
                .onFailure { _feedbackMessage.value = it.message ?: "Failed to update roles" }
        }
    }

    fun promoteToAdmin(staff: StudioUser) {
        runAction {
            repository.promoteToAdmin(staff)
                .onSuccess { _feedbackMessage.value = "${staff.fullName} promoted to Studio Admin" }
                .onFailure { _feedbackMessage.value = it.message ?: "Failed to promote member" }
        }
    }

    fun sendMessageToStaff(staff: StudioUser, body: String, onSent: () -> Unit = {}) {
        runAction {
            repository.sendDirectMessage(
                staffUid = staff.uid,
                staffName = staff.fullName,
                senderName = adminUser.fullName,
                senderRole = UserRole.ADMIN,
                body = body
            ).onSuccess {
                _feedbackMessage.value = "Message sent to ${staff.fullName}"
                onSent()
            }.onFailure {
                _feedbackMessage.value = it.message ?: "Failed to send message"
            }
        }
    }

    fun markThreadReadForAdmin(messages: List<StudioMessage>) {
        viewModelScope.launch {
            repository.markThreadMessagesRead(messages, UserRole.ADMIN)
        }
    }

    fun recordPayment(
        staff: StudioUser,
        amountInr: Double,
        shootTitle: String,
        note: String,
        referenceId: String,
        status: PaymentStatus,
        onSaved: () -> Unit = {}
    ) {
        runAction {
            repository.recordStaffPayment(
                staff = staff,
                amountInr = amountInr,
                shootTitle = shootTitle,
                note = note,
                referenceId = referenceId,
                status = status,
                adminName = adminUser.fullName
            ).onSuccess {
                _feedbackMessage.value = "Payment ₹${amountInr.toInt()} recorded for ${staff.fullName}"
                onSaved()
            }.onFailure {
                _feedbackMessage.value = it.message ?: "Failed to record payment"
            }
        }
    }

    fun markPaymentPaid(payment: StaffPayment, referenceId: String) {
        runAction {
            repository.markPaymentPaid(payment, referenceId, adminUser.fullName)
                .onSuccess { _feedbackMessage.value = "Marked ₹${payment.amountInr.toInt()} as Paid" }
                .onFailure { _feedbackMessage.value = it.message ?: "Failed to update payment" }
        }
    }

    // --- NOTIFICATIONS ---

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
