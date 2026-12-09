# Product Overview — Moments Clicker Studio Manager

**Version:** 1.2  
**Platform:** Native Android (Kotlin + Jetpack Compose)  
**Backend:** Firebase (Auth, Cloud Firestore, Cloud Functions, FCM)  
**Target Users:** Studio Owner (Admin) and Studio Crew (Staff)

---

## 1. Executive Summary
**Moments Clicker Studio Manager** is a minimalist Android operations app built to replace scattered notebooks, spreadsheets, and manual WhatsApp follow-ups for a photography and cinematography studio. It centralizes client records, multi-day event booking dates, staff shift assignments, crew confirmations, and automated WhatsApp, SMS, and push alerts in a single mobile workflow.

---

## 2. Core Objectives & Success Metrics (MVP)
* **Zero Double-Bookings:** Automated conflict checks prevent assigning the same staff member to overlapping event dates.
* **Self-Serve Staff Onboarding:** Staff members register their own username and password and view their assigned shoot dates within 2 minutes of Admin approval.
* **Instant Crew Sync:** Every new assignment, schedule edit, or shift confirmation syncs in real time across Admin and Staff devices.

---

## 3. User Roles & Permissions (RBAC)

| Capability | Admin (Studio Owner) | Staff (Photographer / Cinematographer / Editor) |
| :--- | :--- | :--- |
| **Account Creation** | Pre-seeded Super Admin account | Self-signup with Username & Password (requires Admin approval) |
| **Client CRM** | Create, edit, view, and delete clients | Read-only client name & venue on assigned shoot dates only |
| **Bookings & Calendar** | Full read/write across all studio dates | View only dates assigned to them |
| **Staff Assignments** | Assign/reassign staff, set duty roles & reporting times | View assigned shifts and tap **Confirm Shift** |
| **Notifications** | Receives shift confirmations & new staff signup alerts | Receives push & WhatsApp alerts for new/updated/cancelled shifts |

---

## 4. 4-Week Implementation Roadmap

| Phase | Timeline | Key Milestones |
| :--- | :--- | :--- |
| **Phase 1: Theme & Auth** | Week 1 | Set up Kotlin + Jetpack Compose Material 3 theme (YouTube Red `#FF0000`, Light/Dark modes, Poppins font family), Firebase Auth + Username resolver, Staff signup, and Admin approval screen. |
| **Phase 2: Clients & Multi-Day Bookings** | Week 2 | Build Client CRM with one-tap WhatsApp/Call actions, multi-day event booking forms, and the minimalist monthly/agenda studio calendar. |
| **Phase 3: Crew Assignments & Staff View** | Week 3 | Implement staff shift assignment with double-booking conflict warnings, Staff **My Dates** list/calendar screens, Google Maps venue launch, and one-tap **Confirm Shift**. |
| **Phase 4: Alerts, Offline QA & Release** | Week 4 | Deploy Firebase Cloud Functions for FCM push alerts, add WhatsApp Intent sharing & 24-hour reminders, verify offline Firestore caching, and generate the signed release APK/AAB. |