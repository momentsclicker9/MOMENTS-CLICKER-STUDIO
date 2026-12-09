# Technical Architecture & Database Requirements

**Product:** Moments Clicker Studio Manager (v1.2)  
**Stack:** Native Android (Kotlin + Jetpack Compose) + Firebase

---

## 1. Frontend Stack (Android Native)
* **Language & UI Toolkit:** Kotlin with **Jetpack Compose** and **Material 3** (custom theme overrides enforcing a flat, minimal surface hierarchy).
* **Minimum SDK:** Android 10.0 (API 29) and above.
* **Architecture Pattern:** MVVM (Model-View-ViewModel) with Clean Architecture layers (`ui`, `domain`, `data`) and unidirectional data flow via `StateFlow`.
* **Dependency Injection & Async:** Hilt (Dagger) for dependency injection; Kotlin Coroutines and Flow for real-time Firestore listeners.
* **Offline-First Support:** Cloud Firestore offline persistence caches assigned schedules locally so staff can view dates, reporting times, and venue locations at venues with poor network coverage.

---

## 2. Backend Stack (Firebase)
* **Firebase Authentication + Username Resolver:** Staff register and sign in using a **Username + Password** (no personal email required). Under the hood, the app maps `username` to an internal identifier (`{username}@momentsclicker.app`) via a lightweight `usernames` Firestore lookup collection.
* **Cloud Firestore:** Real-time NoSQL database storing clients, multi-day bookings, individual shoot dates, and staff assignments.
* **Firebase Cloud Messaging (FCM):** High-priority push notifications alerting staff immediately when a shoot date is assigned, edited, or cancelled.
* **Cloud Functions for Firebase (Node.js/TypeScript):** Triggers FCM notifications on Firestore document writes, validates server-side double-booking rules, and dispatches automated 24-hour WhatsApp/SMS reminders.

---

## 3. Cloud Firestore Data Model

```text
firestore-root/
├── usernames/{username}          # Maps lowercase username -> { uid, internalEmail }
├── users/{uid}                   # { fullName, username, phone, role: "ADMIN"|"STAFF", specialty, status: "PENDING"|"APPROVED"|"DISABLED", fcmToken, createdAt }
├── clients/{clientId}            # { fullName, whatsappPhone, altPhone, city, notes, createdAt }
├── bookings/{bookingId}          # { clientId, clientName, title, status, notes, createdAt }
├── events/{eventId}              # { bookingId, clientName, eventName, eventDate, startTime, endTime, venueName, mapsUrl, notes }
└── assignments/{assignmentId}    # { eventId, bookingId, staffUid, staffName, dutyRole, reportingTime, eventDate, eventName, clientName, venueName, mapsUrl, ackStatus: "PENDING"|"CONFIRMED", assignedAt }
```

---

## 4. Security & Access Control (Firestore Rules)
* **Admin (`role == "ADMIN"`):** Full read/write access across all collections.
* **Approved Staff (`role == "STAFF" && status == "APPROVED"`):**
  * Can read `assignments` **only where** `resource.data.staffUid == request.auth.uid`.
  * Can update **only** the `ackStatus` field on their own assignment documents and their own `fcmToken` in `users/{uid}`.
  * Direct read/write access to full `clients`, `bookings`, and other staff members' schedules is denied at the database rule level.
* **Pending / Disabled Staff:** Blocked from reading any studio collections until their `status` is updated to `APPROVED` by the Admin.