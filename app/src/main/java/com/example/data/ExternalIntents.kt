package com.example.data

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import java.util.Locale

object ExternalIntents {

    fun dialPhone(context: Context, phone: String) {
        val cleaned = phone.trim()
        if (cleaned.isBlank()) return
        val intent = Intent(Intent.ACTION_DIAL).apply {
            data = Uri.parse("tel:${Uri.encode(cleaned)}")
        }
        launchSafely(context, intent, "No dialer app available")
    }

    fun openWhatsApp(context: Context, phone: String, message: String = "") {
        val digits = phone.filter { it.isDigit() }
        if (digits.isBlank()) return
        val uriBuilder = StringBuilder("https://wa.me/$digits")
        if (message.isNotBlank()) {
            uriBuilder.append("?text=").append(Uri.encode(message))
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uriBuilder.toString()))
        launchSafely(context, intent, "WhatsApp or browser not available")
    }

    fun sendSms(context: Context, phone: String, message: String) {
        val cleaned = phone.trim()
        if (cleaned.isBlank()) return
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("smsto:${Uri.encode(cleaned)}")
            putExtra("sms_body", message)
        }
        launchSafely(context, intent, "No SMS app available")
    }

    fun sendEmail(context: Context, email: String, subject: String = "") {
        val cleaned = email.trim()
        if (cleaned.isBlank()) return
        val uri = buildString {
            append("mailto:")
            append(Uri.encode(cleaned))
            if (subject.isNotBlank()) {
                append("?subject=").append(Uri.encode(subject))
            }
        }
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse(uri))
        launchSafely(context, intent, "No email app available")
    }

    fun openGoogleMaps(context: Context, mapsUrl: String, venueName: String) {
        val targetUri = if (mapsUrl.trim().startsWith("http://") || mapsUrl.trim().startsWith("https://")) {
            Uri.parse(mapsUrl.trim())
        } else {
            val query = mapsUrl.trim().ifBlank { venueName.trim() }
            Uri.parse("geo:0,0?q=${Uri.encode(query)}")
        }
        val intent = Intent(Intent.ACTION_VIEW, targetUri)
        launchSafely(context, intent, "No Maps app available")
    }

    fun openUpiPayment(
        context: Context,
        upiId: String,
        payeeName: String,
        amountInr: Double?,
        note: String
    ) {
        val cleanUpi = upiId.trim()
        if (cleanUpi.isBlank()) {
            Toast.makeText(context, "Staff member has not added a UPI ID yet", Toast.LENGTH_SHORT).show()
            return
        }
        val uriBuilder = Uri.Builder()
            .scheme("upi")
            .authority("pay")
            .appendQueryParameter("pa", cleanUpi)
            .appendQueryParameter("pn", payeeName.trim().ifBlank { "Studio Crew" })
            .appendQueryParameter("cu", "INR")
        if (amountInr != null && amountInr > 0.0) {
            uriBuilder.appendQueryParameter("am", String.format(Locale.US, "%.2f", amountInr))
        }
        if (note.isNotBlank()) {
            uriBuilder.appendQueryParameter("tn", note.trim().take(80))
        }
        val intent = Intent(Intent.ACTION_VIEW, uriBuilder.build())
        launchSafely(context, intent, "No UPI payment app found on this device")
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        if (text.isBlank()) return
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
    }

    fun buildBookingConfirmationMessage(booking: Booking, events: List<ShootEvent>): String {
        val datesSummary = if (events.isEmpty()) {
            "Dates to be finalized"
        } else {
            events.joinToString("\n") { "• ${it.eventName}: ${it.eventDate} (${it.startTime} – ${it.endTime}) at ${it.venueName}" }
        }
        return "Thank you for booking Moments Clicker Studio!\n\n" +
            "Booking: ${booking.title}\n" +
            "Status: ${booking.statusEnum().label}\n\n" +
            "Confirmed Shoot Dates:\n$datesSummary\n\n" +
            "We look forward to capturing your special moments!"
    }

    fun buildStaffShiftMessage(assignment: StaffAssignment): String {
        val mapsPart = if (assignment.mapsUrl.isNotBlank()) "\nLocation Pin: ${assignment.mapsUrl}" else ""
        return "New Shoot Assigned — Moments Clicker Studio\n\n" +
            "Event: ${assignment.eventName} (${assignment.clientName})\n" +
            "Date: ${assignment.eventDate}\n" +
            "Duty Role(s): ${assignment.dutyRolesDisplay()}\n" +
            "Reporting Time: ${assignment.reportingTime}\n" +
            "Venue: ${assignment.venueName}$mapsPart\n\n" +
            "Please open Moments Clicker to confirm your shift."
    }

    fun buildReminderMessage(event: ShootEvent): String {
        val mapsPart = if (event.mapsUrl.isNotBlank()) "\nMaps: ${event.mapsUrl}" else ""
        return "24-Hour Shoot Reminder — Moments Clicker Studio\n\n" +
            "Event: ${event.eventName} (${event.clientName})\n" +
            "Date: ${event.eventDate}\n" +
            "Time: ${event.startTime} – ${event.endTime}\n" +
            "Venue: ${event.venueName}$mapsPart"
    }

    private fun launchSafely(context: Context, intent: Intent, fallbackError: String) {
        try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, fallbackError, Toast.LENGTH_SHORT).show()
        }
    }
}
