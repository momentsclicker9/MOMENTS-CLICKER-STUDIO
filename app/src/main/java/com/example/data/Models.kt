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

enum class NotificationType(val label: String) {
    SHIFT_ASSIGNED("Shift Assigned"),
    SHIFT_UPDATED("Shift Updated"),
    SHIFT_CANCELLED("Shift Removed"),
    NEW_STAFF_SIGNUP("New Staff Request"),
    SHIFT_CONFIRMED("Shift Confirmed"),
    ACCOUNT_APPROVED("Account Approved");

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
    val status: String = UserStatus.PENDING.name,
    val fcmToken: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun roleEnum(): UserRole = UserRole.fromRaw(role)
    fun statusEnum(): UserStatus = UserStatus.fromRaw(status)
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

data class CrewAssignmentDraft(
    val staff: StudioUser,
    val dutyRole: String,
    val reportingTime: String = "09:00 AM"
)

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
