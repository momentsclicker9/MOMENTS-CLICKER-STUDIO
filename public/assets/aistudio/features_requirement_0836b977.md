# Features & Functional Requirements

**Product:** Moments Clicker Studio Manager (v1.2)

---

## 1. Authentication & Staff Account Management
* **Staff Self-Registration:** Staff members register directly on Android using **Full Name**, **Mobile Number**, **Primary Role** (*Candid Photographer, Cinematographer, Traditional Video, Drone Operator, Editor*), a unique **Username** (with live availability check), and a **Password** (minimum 8 characters).
* **Admin Approval Gate:** Newly registered staff accounts enter a `PENDING` queue so unauthorized users cannot access studio schedules until the Admin taps **Approve**.
* **Admin Account Controls:** The Admin can approve/reject signups, trigger password resets, or disable accounts for crew members who leave the studio.

---

## 2. Client CRM & Multi-Day Event Bookings
* **Client Directory:** Store client name, primary WhatsApp number, alternate contact, city/address, and shoot notes with one-tap **Call** and **WhatsApp** actions.
* **Multi-Day Booking Structure:** A single client booking (e.g., *Sen Wedding*) supports multiple distinct event dates under one master record:
  * *Pre-Wedding Shoot* — Date, Start/End Time, Venue, Google Maps Pin
  * *Haldi & Mehendi* — Date, Start/End Time, Venue, Google Maps Pin
  * *Wedding Ceremony* — Date, Start/End Time, Venue, Google Maps Pin
  * *Reception* — Date, Start/End Time, Venue, Google Maps Pin
* **Lifecycle Tracking:** Bookings progress cleanly through 5 operational stages: `Inquiry` → `Confirmed` → `Shoot Completed` → `Editing` → `Delivered`.

---

## 3. Staff Shift Assignment & Conflict Guardrails
* **Admin Shift Assignment:** Inside any booking event date, the Admin selects one or more approved staff members, specifies their **Duty Role** for that day (e.g., *Lead Candid*, *Second Shooter*, *Gimbal Operator*), and sets a **Reporting Time**.
* **Double-Booking Conflict Check:** Before saving an assignment, the app queries `assignments` for that `staffUid` on the same `eventDate`. If a conflict exists, a warning bottom sheet alerts the Admin (*"Staff member is already assigned to Das Reception on this date"*) before allowing an override.
* **Staff "My Dates" Dashboard:** Logged-in staff see **only the dates assigned to them by the Admin**, complete with reporting time, co-crew names, a one-tap **Google Maps** venue button, and a **Confirm Shift** action.

---

## 4. Automated Alerts (Push, WhatsApp & SMS)

| Trigger Event | Recipient | Channel | Notification Content |
| :--- | :--- | :--- | :--- |
| **New Shift Assigned / Edited** | Assigned Staff | Android Push (FCM) + WhatsApp | *"New Shoot Assigned: [Event Name] on [Date] at [Reporting Time], Venue: [Location]. Open app to confirm."* |
| **Shift Cancelled / Removed** | Assigned Staff | Android Push (FCM) | *"Schedule Update: You have been removed from [Event Name] on [Date]."* |
| **New Staff Sign-Up** | Admin | Android Push (FCM) | *"[Staff Name] registered as [Role]. Tap to approve account access."* |
| **Staff Confirmed Shift** | Admin | Android Push (FCM) | *"[Staff Name] confirmed availability for [Event Name] on [Date]."* |
| **Booking Confirmed** | Client | WhatsApp + SMS | *"Thank you for booking Moments Clicker Studio! Your confirmed dates: [Dates & Events]."* |
| **24-Hour Shoot Reminder** | Client & Assigned Staff | WhatsApp / Push | Automated reminder sent 24 hours before the event with reporting time and venue Maps pin. |

* **WhatsApp Delivery:** Supports zero-cost one-tap **Android WhatsApp Intent** sharing directly from the Admin's phone for manual confirmations, with an optional Cloud Function webhook to WhatsApp Business Cloud API / SMS gateway for automated 24-hour reminders.