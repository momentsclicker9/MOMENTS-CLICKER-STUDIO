package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val label: String) {
    ADMIN("Studio Admin"),
    STAFF("Studio Crew");

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: STAFF
    }
}

enum class UserStatus(val label: String) {
    PENDING("Pending Approval"),
    APPROVED("Approved"),
    DISABLED("Disabled");

    companion object {
        fun fromRaw(raw: String?): UserStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class BookingStatus(val label: String, val chipLabel: String) {
    INQUIRY("Inquiry", "Inquiry"),
    CONFIRMED("Confirmed", "Confirmed"),
    SHOOT_COMPLETED("Shoot Completed", "Shoot Done"),
    EDITING("Editing", "Editing"),
    DELIVERED("Delivered", "Delivered");

    companion object {
        fun fromRaw(raw: String?): BookingStatus =
            entries.firstOrNull { it.name == raw } ?: INQUIRY
    }
}

enum class AckStatus(val label: String) {
    PENDING("Pending"),
    CONFIRMED("Confirmed");

    companion object {
        fun fromRaw(raw: String?): AckStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class PaymentStatus(val label: String) {
    PENDING("Pending"),
    PAID("Paid");

    companion object {
        fun fromRaw(raw: String?): PaymentStatus =
            entries.firstOrNull { it.name == raw } ?: PAID
    }
}

enum class NotificationType(val label: String) {
    SHIFT_ASSIGNED("Shift Assigned"),
    SHIFT_UPDATED("Shift Updated"),
    SHIFT_CANCELLED("Shift Removed"),
    NEW_STAFF_SIGNUP("New Staff Request"),
    SHIFT_CONFIRMED("Shift Confirmed"),
    ACCOUNT_APPROVED("Account Approved"),
    DIRECT_MESSAGE("Direct Message"),
    PAYMENT_RECEIVED("Payment Received");

    companion object {
        fun fromRaw(raw: String?): NotificationType =
            entries.firstOrNull { it.name == raw } ?: SHIFT_ASSIGNED
    }
}

object StudioPresets {
    val staffSpecialties = listOf(
        "Photographer",
        "Candid Photographer",
        "Cinematographer",
        "Drone Operator",
        "Light Man",
        "Traditional Video",
        "Traditional Photo",
        "Gimbal Operator",
        "Second Shooter",
        "Editor",
        "Studio Owner"
    )

    val dutyRoles = listOf(
        "Photographer",
        "Candid Photographer",
        "Cinematographer",
        "Drone Operator",
        "Light Man",
        "Traditional Video",
        "Traditional Photo",
        "Gimbal Operator",
        "Second Shooter",
        "Editor"
    )

    val eventPresets = listOf(
        "Pre-Wedding Shoot",
        "Haldi & Mehendi",
        "Sangeet Night",
        "Wedding Ceremony",
        "Reception",
        "Portrait Session"
    )
}

@Keep
@IgnoreExtraProperties
data class StudioUser(
    @DocumentId val id: String = "",
    val uid: String = "",
    val fullName: String = "",
    val username: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = UserRole.STAFF.name,
    val specialty: String = "",
    val specialties: List<String> = emptyList(),
    val upiId: String = "",
    val upiQrBase64: String = "",
    val status: String = UserStatus.PENDING.name,
    val fcmToken: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun roleEnum(): UserRole = UserRole.fromRaw(role)
    fun statusEnum(): UserStatus = UserStatus.fromRaw(status)

    fun resolvedSpecialties(): List<String> {
        val cleaned = specialties.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (cleaned.isNotEmpty()) return cleaned
        return specialty.split(",", "•")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
    }

    fun rolesSummary(): String {
        val list = resolvedSpecialties()
        return if (list.isNotEmpty()) list.joinToString(" • ") else specialty
    }

    fun hasPaymentDetails(): Boolean = upiId.isNotBlank() || upiQrBase64.isNotBlank()
}

@Keep
@IgnoreExtraProperties
data class Client(
    @DocumentId val id: String = "",
    val fullName: String = "",
    val whatsappPhone: String = "",
    val altPhone: String = "",
    val city: String = "",
    val notes: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Booking(
    @DocumentId val id: String = "",
    val clientId: String = "",
    val clientName: String = "",
    val clientPhone: String = "",
    val title: String = "",
    val status: String = BookingStatus.INQUIRY.name,
    val notes: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): BookingStatus = BookingStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class ShootEvent(
    @DocumentId val id: String = "",
    val bookingId: String = "",
    val clientId: String = "",
    val clientName: String = "",
    val bookingTitle: String = "",
    val bookingStatus: String = BookingStatus.INQUIRY.name,
    val eventName: String = "",
    val eventDate: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val venueName: String = "",
    val mapsUrl: String = "",
    val notes: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun bookingStatusEnum(): BookingStatus = BookingStatus.fromRaw(bookingStatus)
}

@Keep
@IgnoreExtraProperties
data class StaffAssignment(
    @DocumentId val id: String = "",
    val eventId: String = "",
    val bookingId: String = "",
    val staffUid: String = "",
    val staffName: String = "",
    val staffUsername: String = "",
    val staffPhone: String = "",
    val dutyRole: String = "",
    val dutyRoles: List<String> = emptyList(),
    val reportingTime: String = "",
    val eventDate: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val eventName: String = "",
    val clientName: String = "",
    val venueName: String = "",
    val mapsUrl: String = "",
    val notes: String = "",
    val coCrewNames: List<String> = emptyList(),
    val ackStatus: String = AckStatus.PENDING.name,
    val assignedBy: String = "",
    @ServerTimestamp val assignedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun ackStatusEnum(): AckStatus = AckStatus.fromRaw(ackStatus)

    fun resolvedDutyRoles(): List<String> {
        val cleaned = dutyRoles.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (cleaned.isNotEmpty()) return cleaned
        return dutyRole.split("•", ",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
    }

    fun dutyRolesDisplay(): String {
        val list = resolvedDutyRoles()
        return if (list.isNotEmpty()) list.joinToString(" • ") else dutyRole
    }
}

@Keep
@IgnoreExtraProperties
data class StudioNotification(
    @DocumentId val id: String = "",
    val recipientUid: String = "",
    val recipientRole: String = UserRole.ADMIN.name,
    val actorUid: String = "",
    val actorName: String = "",
    val type: String = NotificationType.SHIFT_ASSIGNED.name,
    val title: String = "",
    val message: String = "",
    val relatedEventId: String = "",
    val relatedBookingId: String = "",
    val readStatus: String = "UNREAD",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun typeEnum(): NotificationType = NotificationType.fromRaw(type)
    fun unread(): Boolean = readStatus != "READ"
}

@Keep
@IgnoreExtraProperties
data class StudioMessage(
    @DocumentId val id: String = "",
    val staffUid: String = "",
    val staffName: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val senderRole: String = UserRole.ADMIN.name,
    val body: String = "",
    val readStatus: String = "UNREAD",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun senderRoleEnum(): UserRole = UserRole.fromRaw(senderRole)
    fun unread(): Boolean = readStatus != "READ"
}

@Keep
@IgnoreExtraProperties
data class StaffPayment(
    @DocumentId val id: String = "",
    val staffUid: String = "",
    val staffName: String = "",
    val staffUpiId: String = "",
    val amountInr: Double = 0.0,
    val shootTitle: String = "",
    val note: String = "",
    val referenceId: String = "",
    val status: String = PaymentStatus.PAID.name,
    val paidByUid: String = "",
    val paidByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): PaymentStatus = PaymentStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class StudioProfile(
    @DocumentId val id: String = "main",
    val studioName: String = "Moments Clicker",
    val phoneNumbers: List<String> = emptyList(),
    val email: String = "",
    val address: String = "",
    val qrCodeBase64: String = "",
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun displayStudioName(): String = studioName.trim().ifBlank { "Moments Clicker" }
    fun cleanPhones(): List<String> = phoneNumbers.map { it.trim() }.filter { it.isNotEmpty() }
}

data class CrewAssignmentDraft(
    val staff: StudioUser,
    val dutyRoles: List<String>,
    val reportingTime: String = "09:00 AM"
) {
    fun dutyRoleSummary(): String =
        dutyRoles.map { it.trim() }.filter { it.isNotEmpty() }.distinct().joinToString(" • ")

    fun rolesSummary(): String = dutyRoleSummary()
}

data class EventDraft(
    val eventName: String = "",
    val eventDate: String = "",
    val startTime: String = "09:00 AM",
    val endTime: String = "06:00 PM",
    val venueName: String = "",
    val mapsUrl: String = "",
    val notes: String = "",
    val crewDrafts: List<CrewAssignmentDraft> = emptyList()
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
