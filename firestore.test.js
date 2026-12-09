const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_owner_01";
const ADMIN_EMAIL = "debjitd2@gmail.com";
const STAFF_APPROVED_UID = "staff_rahul_02";
const STAFF_OTHER_UID = "staff_priya_03";
const STAFF_PENDING_UID = "staff_new_04";
const STAFF_DISABLED_UID = "staff_ex_05";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTimestamp(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

async function seedStudioFixture() {
  const ts = pastTimestamp(10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("admins").doc(ADMIN_UID).set({
      uid: ADMIN_UID,
      email: ADMIN_EMAIL,
      grantedBy: ADMIN_UID,
      createdAt: ts,
    });
    await db.collection("users").doc(ADMIN_UID).set({
      uid: ADMIN_UID,
      fullName: "Debjit Studio Owner",
      username: "debjit_admin",
      email: ADMIN_EMAIL,
      phone: "+919876543210",
      role: "ADMIN",
      specialty: "Studio Owner",
      status: "APPROVED",
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc(STAFF_APPROVED_UID).set({
      uid: STAFF_APPROVED_UID,
      fullName: "Rahul Sen",
      username: "rahul_cam",
      email: "rahul@example.com",
      phone: "+919811111111",
      role: "STAFF",
      specialty: "Candid Photographer",
      status: "APPROVED",
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc(STAFF_OTHER_UID).set({
      uid: STAFF_OTHER_UID,
      fullName: "Priya Das",
      username: "priya_cine",
      email: "priya@example.com",
      phone: "+919822222222",
      role: "STAFF",
      specialty: "Cinematographer",
      status: "APPROVED",
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc(STAFF_PENDING_UID).set({
      uid: STAFF_PENDING_UID,
      fullName: "New Crew",
      username: "new_crew",
      email: "newcrew@example.com",
      phone: "+919833333333",
      role: "STAFF",
      specialty: "Drone Operator",
      status: "PENDING",
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc(STAFF_DISABLED_UID).set({
      uid: STAFF_DISABLED_UID,
      fullName: "Former Crew",
      username: "former_crew",
      email: "former@example.com",
      phone: "+919844444444",
      role: "STAFF",
      specialty: "Editor",
      status: "DISABLED",
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("clients").doc("client_1").set({
      fullName: "Ananya Sen",
      whatsappPhone: "+919800000001",
      altPhone: "",
      city: "Kolkata",
      notes: "Wedding package",
      createdBy: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("bookings").doc("booking_1").set({
      clientId: "client_1",
      clientName: "Ananya Sen",
      clientPhone: "+919800000001",
      title: "Sen Wedding",
      status: "CONFIRMED",
      notes: "3-day coverage",
      createdBy: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("events").doc("event_1").set({
      bookingId: "booking_1",
      clientId: "client_1",
      clientName: "Ananya Sen",
      bookingTitle: "Sen Wedding",
      bookingStatus: "CONFIRMED",
      eventName: "Haldi & Mehendi",
      eventDate: "2026-12-20",
      startTime: "09:00 AM",
      endTime: "04:00 PM",
      venueName: "ITC Royal Bengal",
      mapsUrl: "https://maps.google.com/?q=ITC+Royal+Bengal",
      notes: "Bring 85mm lens",
      createdBy: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("assignments").doc("assign_rahul").set({
      eventId: "event_1",
      bookingId: "booking_1",
      staffUid: STAFF_APPROVED_UID,
      staffName: "Rahul Sen",
      staffUsername: "rahul_cam",
      staffPhone: "+919811111111",
      dutyRole: "Lead Candid",
      reportingTime: "08:30 AM",
      eventDate: "2026-12-20",
      startTime: "09:00 AM",
      endTime: "04:00 PM",
      eventName: "Haldi & Mehendi",
      clientName: "Ananya Sen",
      venueName: "ITC Royal Bengal",
      mapsUrl: "https://maps.google.com/?q=ITC+Royal+Bengal",
      notes: "Bring 85mm lens",
      coCrewNames: ["Priya Das (Gimbal Operator)"],
      ackStatus: "PENDING",
      assignedBy: ADMIN_UID,
      assignedAt: ts,
      updatedAt: ts,
    });
    await db.collection("assignments").doc("assign_disabled").set({
      eventId: "event_1",
      bookingId: "booking_1",
      staffUid: STAFF_DISABLED_UID,
      staffName: "Former Crew",
      staffUsername: "former_crew",
      staffPhone: "+919844444444",
      dutyRole: "Editor",
      reportingTime: "08:30 AM",
      eventDate: "2026-12-20",
      startTime: "09:00 AM",
      endTime: "04:00 PM",
      eventName: "Haldi & Mehendi",
      clientName: "Ananya Sen",
      venueName: "ITC Royal Bengal",
      mapsUrl: "",
      notes: "",
      coCrewNames: [],
      ackStatus: "PENDING",
      assignedBy: ADMIN_UID,
      assignedAt: ts,
      updatedAt: ts,
    });
  });
}

test("Unauthenticated users are denied across all collections", async () => {
  await seedStudioFixture();
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ADMIN_UID).get());
  await assertFails(unauth.collection("usernames").doc("rahul_cam").get());
  await assertFails(unauth.collection("clients").get());
  await assertFails(unauth.collection("bookings").get());
  await assertFails(unauth.collection("events").get());
  await assertFails(unauth.collection("assignments").get());
  await assertFails(unauth.collection("notifications").get());
});

test("Email spoofing test: unverified admin email is rejected", async () => {
  await seedStudioFixture();
  const spoofed = testEnv
    .authenticatedContext("spoof_uid", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();
  await assertFails(spoofed.collection("clients").get());
  await assertFails(spoofed.collection("users").get());
});

test("Staff self-registration enforces PENDING status and blocks self-assigned ADMIN", async () => {
  const newUid = "fresh_staff_99";
  const staffDb = testEnv.authenticatedContext(newUid).firestore();
  const ts = pastTimestamp();

  // Check username availability via single-doc get; list must fail
  await assertSucceeds(staffDb.collection("usernames").doc("arjun_photo").get());
  await assertFails(staffDb.collection("usernames").get());

  // Reserve username
  await assertSucceeds(
    staffDb.collection("usernames").doc("arjun_photo").set({
      uid: newUid,
      username: "arjun_photo",
      createdAt: ts,
    })
  );

  // Self-assigned ADMIN or APPROVED must fail
  await assertFails(
    staffDb.collection("users").doc(newUid).set({
      uid: newUid,
      fullName: "Arjun Roy",
      username: "arjun_photo",
      email: "arjun@example.com",
      phone: "+919855555555",
      role: "ADMIN",
      specialty: "Candid Photographer",
      status: "APPROVED",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid PENDING STAFF registration succeeds
  await assertSucceeds(
    staffDb.collection("users").doc(newUid).set({
      uid: newUid,
      fullName: "Arjun Roy",
      username: "arjun_photo",
      email: "arjun@example.com",
      phone: "+919855555555",
      role: "STAFF",
      specialty: "Candid Photographer",
      status: "PENDING",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cannot self-approve or escalate role on update
  await assertFails(
    staffDb.collection("users").doc(newUid).update({
      status: "APPROVED",
      updatedAt: pastTimestamp(1000),
    })
  );
  await assertFails(
    staffDb.collection("users").doc(newUid).update({
      role: "ADMIN",
      updatedAt: pastTimestamp(1000),
    })
  );

  // Ghost field shadow update must fail
  await assertFails(
    staffDb.collection("users").doc(newUid).update({
      fullName: "Arjun Roy",
      isVerified: true,
      updatedAt: pastTimestamp(1000),
    })
  );

  // Valid notification for admin on signup succeeds
  await assertSucceeds(
    staffDb.collection("notifications").doc("notif_signup_1").set({
      recipientUid: "ADMIN_BROADCAST",
      recipientRole: "ADMIN",
      actorUid: newUid,
      actorName: "Arjun Roy",
      type: "NEW_STAFF_SIGNUP",
      title: "New Staff Sign-Up",
      message: "Arjun Roy registered as Candid Photographer.",
      relatedEventId: "",
      relatedBookingId: "",
      readStatus: "UNREAD",
      createdAt: ts,
    })
  );
});

test("Admin can manage clients, multi-day bookings, events, and assignments", async () => {
  await seedStudioFixture();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
  const ts = pastTimestamp();

  // Admin creates client, booking, event, assignment (exact Kotlin payloads, no "id" key)
  await assertSucceeds(
    adminDb.collection("clients").doc("client_2").set({
      fullName: "Rohan Mehta",
      whatsappPhone: "+919877777777",
      altPhone: "",
      city: "Mumbai",
      notes: "Destination wedding",
      createdBy: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    adminDb.collection("bookings").doc("booking_2").set({
      clientId: "client_2",
      clientName: "Rohan Mehta",
      clientPhone: "+919877777777",
      title: "Mehta Wedding",
      status: "CONFIRMED",
      notes: "",
      createdBy: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    adminDb.collection("events").doc("event_2").set({
      bookingId: "booking_2",
      clientId: "client_2",
      clientName: "Rohan Mehta",
      bookingTitle: "Mehta Wedding",
      bookingStatus: "CONFIRMED",
      eventName: "Reception",
      eventDate: "2026-12-22",
      startTime: "06:00 PM",
      endTime: "11:30 PM",
      venueName: "Taj Lands End",
      mapsUrl: "",
      notes: "",
      createdBy: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    adminDb.collection("assignments").doc("assign_2").set({
      eventId: "event_2",
      bookingId: "booking_2",
      staffUid: STAFF_APPROVED_UID,
      staffName: "Rahul Sen",
      staffUsername: "rahul_cam",
      staffPhone: "+919811111111",
      dutyRole: "Lead Candid",
      reportingTime: "05:30 PM",
      eventDate: "2026-12-22",
      startTime: "06:00 PM",
      endTime: "11:30 PM",
      eventName: "Reception",
      clientName: "Rohan Mehta",
      venueName: "Taj Lands End",
      mapsUrl: "",
      notes: "",
      coCrewNames: [],
      ackStatus: "PENDING",
      assignedBy: ADMIN_UID,
      assignedAt: ts,
      updatedAt: ts,
    })
  );

  // Double-booking query succeeds for Admin
  await assertSucceeds(
    adminDb
      .collection("assignments")
      .where("staffUid", "==", STAFF_APPROVED_UID)
      .where("eventDate", "==", "2026-12-22")
      .get()
  );

  // Tampered future timestamp rejected
  await assertFails(
    adminDb.collection("clients").doc("client_future").set({
      fullName: "Future Client",
      whatsappPhone: "+919899999999",
      altPhone: "",
      city: "Delhi",
      notes: "",
      createdBy: ADMIN_UID,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Extra @DocumentId `id` field rejected
  await assertFails(
    adminDb.collection("clients").doc("client_bad_id").set({
      id: "client_bad_id",
      fullName: "Bad Client",
      whatsappPhone: "+919899999999",
      altPhone: "",
      city: "Delhi",
      notes: "",
      createdBy: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Approved Staff isolation: reads own shifts only, confirms PENDING->CONFIRMED once, blocked from clients/bookings/other staff", async () => {
  await seedStudioFixture();
  const rahulDb = testEnv.authenticatedContext(STAFF_APPROVED_UID).firestore();
  const priyaDb = testEnv.authenticatedContext(STAFF_OTHER_UID).firestore();

  // Scoped own-shifts query succeeds
  await assertSucceeds(
    rahulDb.collection("assignments").where("staffUid", "==", STAFF_APPROVED_UID).get()
  );

  // Unfiltered query on assignments must fail
  await assertFails(rahulDb.collection("assignments").get());

  // Cross-staff read must fail
  await assertFails(priyaDb.collection("assignments").doc("assign_rahul").get());
  await assertFails(rahulDb.collection("users").doc(STAFF_OTHER_UID).get());

  // Direct read of clients, bookings, events must fail for staff
  await assertFails(rahulDb.collection("clients").get());
  await assertFails(rahulDb.collection("clients").doc("client_1").get());
  await assertFails(rahulDb.collection("bookings").get());
  await assertFails(rahulDb.collection("events").get());

  // Staff cannot edit dutyRole or venueName on assignment
  await assertFails(
    rahulDb.collection("assignments").doc("assign_rahul").update({
      dutyRole: "Director",
      updatedAt: pastTimestamp(1000),
    })
  );

  // Staff confirms shift: PENDING -> CONFIRMED succeeds
  await assertSucceeds(
    rahulDb.collection("assignments").doc("assign_rahul").update({
      ackStatus: "CONFIRMED",
      updatedAt: pastTimestamp(1000),
    })
  );

  // Terminal state lock: Staff cannot revert CONFIRMED -> PENDING
  await assertFails(
    rahulDb.collection("assignments").doc("assign_rahul").update({
      ackStatus: "PENDING",
      updatedAt: pastTimestamp(500),
    })
  );

  // Staff creates SHIFT_CONFIRMED notification for Admin
  await assertSucceeds(
    rahulDb.collection("notifications").doc("notif_conf_1").set({
      recipientUid: "ADMIN_BROADCAST",
      recipientRole: "ADMIN",
      actorUid: STAFF_APPROVED_UID,
      actorName: "Rahul Sen",
      type: "SHIFT_CONFIRMED",
      title: "Shift Confirmed",
      message: "Rahul Sen confirmed Haldi & Mehendi.",
      relatedEventId: "event_1",
      relatedBookingId: "booking_1",
      readStatus: "UNREAD",
      createdAt: pastTimestamp(500),
    })
  );
});

test("Pending and Disabled staff are blocked from reading studio schedules and assignments", async () => {
  await seedStudioFixture();
  const pendingDb = testEnv.authenticatedContext(STAFF_PENDING_UID).firestore();
  const disabledDb = testEnv.authenticatedContext(STAFF_DISABLED_UID).firestore();

  await assertFails(
    pendingDb.collection("assignments").where("staffUid", "==", STAFF_PENDING_UID).get()
  );
  await assertFails(
    disabledDb.collection("assignments").where("staffUid", "==", STAFF_DISABLED_UID).get()
  );
  await assertFails(disabledDb.collection("assignments").doc("assign_disabled").get());
  await assertFails(pendingDb.collection("clients").get());
  await assertFails(disabledDb.collection("bookings").get());
  await assertFails(pendingDb.collection("messages").where("staffUid", "==", STAFF_PENDING_UID).get());
  await assertFails(pendingDb.collection("payments").where("staffUid", "==", STAFF_PENDING_UID).get());
});

test("Staff multi-role signup without username, UPI profile updates, direct messaging, payments, and clear notifications", async () => {
  await seedStudioFixture();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
  const rahulDb = testEnv.authenticatedContext(STAFF_APPROVED_UID).firestore();
  const priyaDb = testEnv.authenticatedContext(STAFF_OTHER_UID).firestore();
  const ts = pastTimestamp();

  // New staff registers without username + multiple roles
  const multiUid = "staff_multi_role_09";
  const multiDb = testEnv.authenticatedContext(multiUid).firestore();
  await assertSucceeds(
    multiDb.collection("users").doc(multiUid).set({
      uid: multiUid,
      fullName: "Kabir Verma",
      username: "",
      email: "kabir@example.com",
      phone: "+919866666666",
      role: "STAFF",
      specialty: "Photographer, Drone Operator, Light Man",
      specialties: ["Photographer", "Drone Operator", "Light Man"],
      upiId: "",
      upiQrBase64: "",
      status: "PENDING",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Approved staff updates own multi-roles & UPI ID / QR
  await assertSucceeds(
    rahulDb.collection("users").doc(STAFF_APPROVED_UID).update({
      specialty: "Photographer, Candid Photographer, Drone Operator",
      specialties: ["Photographer", "Candid Photographer", "Drone Operator"],
      upiId: "rahul@okaxis",
      upiQrBase64: "iVBORw0KGgoAAAANSUhEUg==",
      updatedAt: pastTimestamp(1000),
    })
  );

  // Admin sends direct message + notification to Rahul
  await assertSucceeds(
    adminDb.collection("messages").doc("msg_1").set({
      staffUid: STAFF_APPROVED_UID,
      staffName: "Rahul Sen",
      senderUid: ADMIN_UID,
      senderName: "Debjit Studio Owner",
      senderRole: "ADMIN",
      body: "Please carry the spare drone batteries tomorrow.",
      readStatus: "UNREAD",
      createdAt: ts,
    })
  );
  await assertSucceeds(
    adminDb.collection("notifications").doc("notif_msg_1").set({
      recipientUid: STAFF_APPROVED_UID,
      recipientRole: "STAFF",
      actorUid: ADMIN_UID,
      actorName: "Debjit Studio Owner",
      type: "DIRECT_MESSAGE",
      title: "Message from Debjit Studio Owner",
      message: "Please carry the spare drone batteries tomorrow.",
      relatedEventId: "",
      relatedBookingId: "",
      readStatus: "UNREAD",
      createdAt: ts,
    })
  );

  // Rahul reads own messages and replies; Priya is blocked from Rahul's messages
  await assertSucceeds(
    rahulDb.collection("messages").where("staffUid", "==", STAFF_APPROVED_UID).get()
  );
  await assertFails(priyaDb.collection("messages").doc("msg_1").get());
  await assertSucceeds(
    rahulDb.collection("messages").doc("msg_reply_1").set({
      staffUid: STAFF_APPROVED_UID,
      staffName: "Rahul Sen",
      senderUid: STAFF_APPROVED_UID,
      senderName: "Rahul Sen",
      senderRole: "STAFF",
      body: "Sure, packed 3 extra batteries!",
      readStatus: "UNREAD",
      createdAt: pastTimestamp(500),
    })
  );

  // Rahul clears own notification; Priya cannot delete Rahul's notification
  await assertFails(priyaDb.collection("notifications").doc("notif_msg_1").delete());
  await assertSucceeds(rahulDb.collection("notifications").doc("notif_msg_1").delete());

  // Admin creates payment for Rahul; Rahul reads own payments; Staff cannot create or tamper with payments; Priya blocked
  await assertSucceeds(
    adminDb.collection("payments").doc("pay_1").set({
      staffUid: STAFF_APPROVED_UID,
      staffName: "Rahul Sen",
      staffUpiId: "rahul@okaxis",
      amountInr: 4500,
      shootTitle: "Sen Wedding - Haldi",
      note: "UPI transfer completed",
      referenceId: "UTR123456789",
      status: "PAID",
      paidByUid: ADMIN_UID,
      paidByName: "Debjit Studio Owner",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    rahulDb.collection("payments").where("staffUid", "==", STAFF_APPROVED_UID).get()
  );
  await assertFails(priyaDb.collection("payments").doc("pay_1").get());
  await assertFails(
    rahulDb.collection("payments").doc("pay_fake").set({
      staffUid: STAFF_APPROVED_UID,
      staffName: "Rahul Sen",
      staffUpiId: "rahul@okaxis",
      amountInr: 99999,
      shootTitle: "Fake",
      note: "",
      referenceId: "",
      status: "PAID",
      paidByUid: STAFF_APPROVED_UID,
      paidByName: "Rahul Sen",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

