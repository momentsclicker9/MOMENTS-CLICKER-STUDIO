# UI/UX Design & User Flow Requirements

**Product:** Moments Clicker Studio Manager (v1.2)  
**Design Language:** Minimalist UI, Poppins Typography, YouTube-Inspired Color System

---

## 1. Minimalist Visual Principles
* **Flat, Content-First Layout:** Eliminate heavy drop shadows and nested cards. Separate sections using clean whitespace (`16dp–24dp` padding) and subtle `1dp` hairline dividers.
* **YouTube-Inspired Navigation & Chips:**
  * Horizontal scrollable **pill-shaped filter chips** (`All Dates`, `Upcoming`, `Shoot Done`, `Editing`) at the top of lists, mimicking YouTube's category bar.
  * Clean bottom navigation bar with crisp outline/filled icons and **Poppins** labels, keeping primary actions reachable with one thumb.
* **High-Contrast Action Focus:** Reserve vibrant red strictly for primary CTAs (`+ New Booking`, `Confirm Shift`, `Assign Crew`) and active states so schedules stay effortless to scan.

---

## 2. Color Palette (YouTube-Inspired Light & Dark Themes)

| Token Name | Light Mode Hex | Dark Mode Hex (AMOLED) | Usage in App |
| :--- | :--- | :--- | :--- |
| **Primary Accent** | `#FF0000` (YouTube Red) | `#FF0000` (YouTube Red) | Primary buttons, FAB, active tab indicator, calendar dots |
| **Accent Pressed / Dark** | `#CC0000` | `#D90000` | Button press states and selected chip highlights |
| **Accent Soft Tint** | `#1AFF0000` (10% Red) | `#26FF0000` (15% Red) | Soft badge backgrounds for pending shifts or conflict alerts |
| **Screen Background** | `#FFFFFF` (Pure White) | `#0F0F0F` (YouTube Dark) | Main screen canvas |
| **Surface / Card Fill** | `#F9F9F9` / `#F2F2F2` | `#1F1F1F` / `#272727` | Input fields, summary strips, unselected filter pills |
| **Primary Text** | `#0F0F0F` (Charcoal Black) | `#F1F1F1` (Off-White) | Client names, event titles, shoot dates |
| **Secondary Text** | `#606060` (Neutral Gray) | `#AAAAAA` (Muted Silver) | Reporting times, venue locations, co-crew names, subtitles |
| **Hairline Border** | `#E5E5E5` | `#303030` | `1dp` card outlines and list dividers |
| **Success Status** | `#0F9D58` | `#2BA640` | `Shift Confirmed`, `Approved`, `Delivered` badges |

---

## 3. Typography Scale (`Poppins` Font Family)
Bundle `poppins_regular.ttf` (400), `poppins_medium.ttf` (500), `poppins_semibold.ttf` (600), and `poppins_bold.ttf` (700) in `res/font/` for zero-latency rendering:

| Style Token | Weight | Size / Line Height | Usage |
| :--- | :--- | :--- | :--- |
| `headlineLarge` | Poppins Bold (700) | `24sp / 32sp` | Screen titles (`Schedule`, `My Working Dates`, `Team`) |
| `titleMedium` | Poppins SemiBold (600) | `16sp / 22sp` | Client names, event headers, date titles |
| `bodyMedium` | Poppins Regular (400) | `14sp / 20sp` | Venue addresses, shoot notes, client details |
| `labelLarge` | Poppins Medium (500) | `13sp / 18sp` | Primary button text, pill filter chips |
| `labelSmall` | Poppins Medium (500) | `11sp / 14sp` | Status pills (`CONFIRMED`, `PENDING`), bottom nav labels |

---

## 4. Screen-by-Screen User Flows

### Shared Entry (Auth & Role Routing)
1. **Splash & Session Check:** Displays the minimalist **Moments Clicker Studio** wordmark in Poppins Bold on `#0F0F0F` or `#FFFFFF`, routing signed-in users directly to either the **Admin** or **Staff** home screen.
2. **Login Screen:** Centered layout with `Username` and `Password` fields, full-width `#FF0000` **Sign In** button, and a minimal link: *"New team member? Create Staff Account"*.
3. **Staff Registration Screen:** Form for Full Name, Mobile Number, Primary Role, Username, and Password. Submitting routes to a clean "Awaiting Admin Approval" screen.

### Admin Experience (3 Minimal Bottom Tabs)
1. **Tab 1 — Schedule (Home):** Minimal top bar with notification bell + pending approval banner, YouTube-style pill filters (`All`, `Inquiry`, `Confirmed`, `Shoot Done`, `Editing`, `Delivered`), monthly calendar grid with `#FF0000` dots, and a `#FF0000` `+` FAB.
2. **Tab 2 — Clients:** Pill-shaped search bar (`#F2F2F2` / `#272727`), alphabetical client list with upcoming event counts, and one-tap **Call** / **WhatsApp** icons.
3. **Tab 3 — Team:** **Pending Approvals** section at top (`Approve` `#0F9D58` / `Reject` `#FF0000`), followed by the approved crew list with `@username`, specialty, assigned calendar view, and password reset controls.

### Staff Experience (2 Minimal Bottom Tabs)
1. **Tab 1 — My Dates (Home):**
   * Displays **only the shoot dates assigned to the logged-in staff member**, grouped into `Today`, `Upcoming`, and `Completed`, with a toggle between **List View** and **Monthly Calendar View**.
   * Each `1dp`-bordered card shows: Date & Day + Duty Role pill, Event & Client Name, Reporting Time & Co-Crew, Venue row with `Maps` button, and a full-width `#FF0000` **Confirm Shift** button (turns into a `#0F9D58` outlined `Confirmed ✓` pill once tapped).
2. **Tab 2 — Profile:** Full Name, `@username`, Specialty badge, total shoots completed, Light/Dark theme toggle, and Sign Out button.