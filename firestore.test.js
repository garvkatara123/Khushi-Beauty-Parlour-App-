const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_customer_123";
const BOB_UID = "bob_customer_456";
const STAFF_UID = "sneha_staff_789";
const ADMIN_UID = "admin_garv_001";
const ADMIN_EMAIL = "kataragarv899@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTimestamp() {
  // Past timestamp guaranteed <= request.time in emulator rules evaluation
  return new Date(Date.now() - 5000);
}

function validServicePayload(ownerUid = ADMIN_UID, overrides = {}) {
  const ts = pastTimestamp();
  return {
    numericId: 101,
    name: "Bridal Makeup",
    category: "Makeup",
    description: "HD & Airbrush royal bridal makeover",
    durationMinutes: 180,
    price: 8999,
    originalPrice: 12999,
    rating: 4.9,
    reviewsCount: 145,
    imageUrl: "",
    eligibleStaffIds: [1, 2],
    isPopular: true,
    isTrending: true,
    isActive: true,
    inclusions: ["Pre-Bridal Prep", "HD Makeup", "Drape"],
    salonId: 1,
    imageRes: 0,
    createdByUid: ownerUid,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validBookingPayload(userId = ALICE_UID, overrides = {}) {
  const ts = pastTimestamp();
  return {
    userId,
    numericId: 505,
    bookingRef: "KB-1505",
    customerId: 1,
    customerName: "Priya Sharma",
    customerPhone: "+91 98112 33445",
    serviceId: 101,
    serviceName: "Bridal Makeup",
    serviceDurationMinutes: 180,
    staffId: 1,
    staffName: "Sneha Sharma",
    staffUid: STAFF_UID,
    date: "2026-11-20",
    timeSlot: "05:00 PM",
    status: "CONFIRMED",
    amount: 8099,
    paymentMethod: "UPI",
    paymentStatus: "PAID",
    notes: "Promo GLOW10 applied",
    createdAtLabel: "14 Nov 2026, 10:30 AM",
    salonId: 1,
    salonName: "Khushi Beauty Parlour",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validAuditLogPayload(userId = ALICE_UID, overrides = {}) {
  return {
    userId,
    numericId: 905,
    actionType: "BOOKING_CREATED",
    actorRole: "Priya Sharma",
    title: "Booking Created (#KB-1505)",
    details: "Bridal Makeup • 2026-11-20 at 05:00 PM • ₹8099",
    timestampLabel: "14 Nov 2026, 10:30 AM",
    createdAt: pastTimestamp(),
    ...overrides,
  };
}

function validProductPayload(ownerUid = ADMIN_UID, overrides = {}) {
  const ts = pastTimestamp();
  return {
    numericId: 701,
    name: "Rose Gold Vitamin C Glow Serum",
    category: "Skincare",
    description: "Brightening botanical radiance drops for glass-skin finish.",
    sizeLabel: "30 ml",
    price: 799,
    originalPrice: 999,
    inStock: true,
    isBestseller: true,
    isActive: true,
    imageUrl: "",
    imageRes: 0,
    createdByUid: ownerUid,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validOrderPayload(userId = ALICE_UID, overrides = {}) {
  const ts = pastTimestamp();
  return {
    userId,
    numericId: 801,
    orderRef: "KSO-2801",
    customerId: 1,
    customerName: "Priya Sharma",
    customerPhone: "+91 98112 33445",
    itemsSummary: "Rose Gold Vitamin C Glow Serum x1",
    itemCount: 1,
    totalAmount: 799,
    fulfillmentMethod: "PICKUP",
    deliveryAddress: "Pick Up at Khushi Beauty Parlour",
    paymentMethod: "UPI",
    paymentStatus: "PAID",
    status: "PLACED",
    createdAtLabel: "14 Nov 2026, 11:00 AM",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validStaffRequestPayload(requestedByUid = STAFF_UID, overrides = {}) {
  const ts = pastTimestamp();
  return {
    requestedByUid,
    numericId: 601,
    fullName: "Meera Joshi",
    phone: "9876543210",
    passwordHash: "a665a45920422f9d417e4867efdc4fb8a04a1f3fff1fa07e998e86f7f7a27ae3",
    adminOtp: "482910",
    status: "PENDING",
    createdAtLabel: "14 Nov 2026, 11:15 AM",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validStaffUserPayload(userId = STAFF_UID, overrides = {}) {
  const ts = pastTimestamp();
  return {
    userId,
    numericId: 601,
    fullName: "Meera Joshi",
    phone: "9876543210",
    passwordHash: "a665a45920422f9d417e4867efdc4fb8a04a1f3fff1fa07e998e86f7f7a27ae3",
    verified: true,
    specialization: "Beautician & Stylist",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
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

// --- 1. PUBLIC SERVICES READ & UNAUTHENTICATED PROTECTION ---

test("Unauthenticated user can read active services only, and cannot write services or access bookings, auditLogs, or admins", async () => {
  const adminDb = adminContext().firestore();
  await assertSucceeds(
    adminDb.collection("services").doc("service_101").set(validServicePayload(ADMIN_UID))
  );
  await assertSucceeds(
    adminDb.collection("services").doc("service_102").set(
      validServicePayload(ADMIN_UID, { numericId: 102, name: "Hidden Draft", isActive: false })
    )
  );

  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertSucceeds(unauthDb.collection("services").where("isActive", "==", true).get());
  await assertSucceeds(unauthDb.collection("services").doc("service_101").get());
  await assertFails(unauthDb.collection("services").doc("service_102").get());
  await assertFails(
    unauthDb.collection("services").doc("service_103").set(validServicePayload("guest"))
  );
  await assertFails(unauthDb.collection("bookings").get());
  await assertFails(unauthDb.collection("auditLogs").get());
  await assertFails(unauthDb.collection("admins").doc("someone").get());
  await assertFails(
    unauthDb.collection("bookings").doc("b1").set(validBookingPayload(ALICE_UID))
  );
});

// --- 2. SERVICES COLLECTION & RBAC ---

test("Bootstrapped verified admin can create, update price, and delete services; customer can list active only", async () => {
  const adminDb = adminContext().firestore();
  await assertSucceeds(
    adminDb.collection("services").doc("service_101").set(validServicePayload(ADMIN_UID))
  );
  await assertSucceeds(
    adminDb.collection("services").doc("service_102").set(
      validServicePayload(ADMIN_UID, { numericId: 102, name: "Draft Ritual", isActive: false })
    )
  );
  await assertSucceeds(
    adminDb.collection("services").doc("service_101").update({
      price: 9499,
      updatedAt: pastTimestamp(),
    })
  );

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  // Active services query succeeds
  await assertSucceeds(aliceDb.collection("services").where("isActive", "==", true).get());
  // Inactive draft service cannot be read by non-admin customer
  await assertFails(aliceDb.collection("services").doc("service_102").get());
  // Non-admin customer cannot create or mutate service pricing
  await assertFails(
    aliceDb.collection("services").doc("service_103").set(validServicePayload(ALICE_UID))
  );
  await assertFails(
    aliceDb.collection("services").doc("service_101").update({ price: 1, updatedAt: pastTimestamp() })
  );
  await assertFails(aliceDb.collection("services").doc("service_101").delete());

  // Verified admin can delete
  await assertSucceeds(adminDb.collection("services").doc("service_102").delete());
});

test("Email spoofing with unverified admin email is rejected", async () => {
  const spoofDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();

  await assertFails(
    spoofDb.collection("services").doc("service_spoof").set(validServicePayload("spoof_uid"))
  );
});

// --- 3. BOOKINGS COLLECTION, PII ISOLATION, STATE LOCKING & RED TEAM TESTS ---

test("Customer can create, list own, reschedule, and cancel own booking; cross-user PII isolated", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Create own booking
  await assertSucceeds(
    aliceDb.collection("bookings").doc("booking_505").set(validBookingPayload(ALICE_UID))
  );

  // List own bookings with userId filter succeeds
  await assertSucceeds(
    aliceDb.collection("bookings").where("userId", "==", ALICE_UID).get()
  );

  // Unfiltered list fails for non-admin customer (rules are not filters)
  await assertFails(aliceDb.collection("bookings").get());

  // Cross-user get/list/update fails (PII protection)
  await assertFails(bobDb.collection("bookings").doc("booking_505").get());
  await assertFails(bobDb.collection("bookings").where("userId", "==", ALICE_UID).get());
  await assertFails(
    bobDb.collection("bookings").doc("booking_505").update({
      status: "CANCELLED",
      updatedAt: pastTimestamp(),
    })
  );

  // Customer reschedule succeeds
  await assertSucceeds(
    aliceDb.collection("bookings").doc("booking_505").update({
      date: "2026-11-22",
      timeSlot: "02:00 PM",
      status: "CONFIRMED",
      updatedAt: pastTimestamp(),
    })
  );

  // Customer cancel succeeds
  await assertSucceeds(
    aliceDb.collection("bookings").doc("booking_505").update({
      status: "CANCELLED",
      updatedAt: pastTimestamp(),
    })
  );

  // Terminal state lock: customer cannot reopen a CANCELLED booking
  await assertFails(
    aliceDb.collection("bookings").doc("booking_505").update({
      date: "2026-11-24",
      timeSlot: "04:00 PM",
      status: "CONFIRMED",
      updatedAt: pastTimestamp(),
    })
  );
});

test("Bookings block identity spoofing, state shortcutting, ghost fields, and resource poisoning", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Identity spoofing: Alice tries setting userId = BOB_UID
  await assertFails(
    aliceDb.collection("bookings").doc("b_spoof").set(validBookingPayload(BOB_UID))
  );

  // State shortcutting: creating booking directly as COMPLETED fails
  await assertFails(
    aliceDb.collection("bookings").doc("b_done").set(
      validBookingPayload(ALICE_UID, { status: "COMPLETED" })
    )
  );

  // Ghost field injection fails
  await assertFails(
    aliceDb.collection("bookings").doc("b_ghost").set(
      validBookingPayload(ALICE_UID, { isVipFree: true })
    )
  );

  // Resource poisoning: > 300 chars serviceName or > 128 chars doc ID fails
  await assertFails(
    aliceDb.collection("bookings").doc("b_poison").set(
      validBookingPayload(ALICE_UID, { serviceName: "x".repeat(350) })
    )
  );
  await assertFails(
    aliceDb.collection("bookings").doc("x".repeat(140)).set(validBookingPayload(ALICE_UID))
  );
});

test("Assigned staff and verified admin can advance booking lifecycle and assign staff", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const staffDb = testEnv.authenticatedContext(STAFF_UID).firestore();
  const adminDb = adminContext().firestore();

  await assertSucceeds(
    aliceDb.collection("bookings").doc("booking_506").set(validBookingPayload(ALICE_UID))
  );

  // Staff assigned via staffUid can advance CONFIRMED -> IN_PROGRESS -> COMPLETED
  await assertSucceeds(
    staffDb.collection("bookings").doc("booking_506").update({
      status: "IN_PROGRESS",
      updatedAt: pastTimestamp(),
    })
  );
  // Staff cannot tamper with amount or customerPhone
  await assertFails(
    staffDb.collection("bookings").doc("booking_506").update({
      amount: 0,
      updatedAt: pastTimestamp(),
    })
  );
  await assertSucceeds(
    staffDb.collection("bookings").doc("booking_506").update({
      status: "COMPLETED",
      paymentStatus: "PAID",
      updatedAt: pastTimestamp(),
    })
  );

  // Admin can reassign staff and list all bookings across customers
  await assertSucceeds(
    adminDb.collection("bookings").doc("booking_506").update({
      staffId: 2,
      staffName: "Anjali Singh",
      updatedAt: pastTimestamp(),
    })
  );
  await assertSucceeds(adminDb.collection("bookings").get());
});

// --- 4. AUDIT LOGS IMMUTABILITY & ACCESS ---

test("Audit logs support owner create/list and admin list, and forbid updates/deletes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = adminContext().firestore();

  await assertSucceeds(
    aliceDb.collection("auditLogs").doc("log_905").set(validAuditLogPayload(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection("auditLogs").where("userId", "==", ALICE_UID).get()
  );

  // Identity spoofing / cross-user access rejected
  await assertFails(
    aliceDb.collection("auditLogs").doc("log_spoof").set(validAuditLogPayload(BOB_UID))
  );
  await assertFails(bobDb.collection("auditLogs").doc("log_905").get());
  await assertFails(aliceDb.collection("auditLogs").get());

  // Admin can read all auditLogs
  await assertSucceeds(adminDb.collection("auditLogs").get());

  // Append-only immutability: nobody can update or delete an audit log
  await assertFails(
    aliceDb.collection("auditLogs").doc("log_905").update({ title: "Tampered" })
  );
  await assertFails(adminDb.collection("auditLogs").doc("log_905").delete());
});

// --- 5. ADMINS COLLECTION LOCKDOWN ---

test("Admins collection blocks self-promotion and listing", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("admins").doc(ALICE_UID).set({
      uid: ALICE_UID,
      email: "alice@test.com",
      createdAt: pastTimestamp(),
    })
  );
  await assertFails(aliceDb.collection("admins").get());
});

// --- 6. COSMETICS SHOP PRODUCTS & ORDERS ---

test("Guests can read active products only; only verified admin can create/update/toggle stock", async () => {
  const adminDb = adminContext().firestore();
  await assertSucceeds(
    adminDb.collection("products").doc("product_701").set(validProductPayload(ADMIN_UID))
  );
  await assertSucceeds(
    adminDb.collection("products").doc("product_702").set(
      validProductPayload(ADMIN_UID, { numericId: 702, name: "Hidden Sample", isActive: false })
    )
  );

  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertSucceeds(unauthDb.collection("products").where("isActive", "==", true).get());
  await assertSucceeds(unauthDb.collection("products").doc("product_701").get());
  await assertFails(unauthDb.collection("products").doc("product_702").get());

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("products").doc("product_703").set(validProductPayload(ALICE_UID))
  );
  await assertFails(
    aliceDb.collection("products").doc("product_701").update({ inStock: false, updatedAt: pastTimestamp() })
  );

  await assertSucceeds(
    adminDb.collection("products").doc("product_701").update({
      inStock: false,
      price: 849,
      updatedAt: pastTimestamp(),
    })
  );
});

test("Shop orders enforce userId ownership, initial PLACED status, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = adminContext().firestore();

  await assertSucceeds(
    aliceDb.collection("orders").doc("order_801").set(validOrderPayload(ALICE_UID))
  );
  await assertSucceeds(aliceDb.collection("orders").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("orders").get());

  // Cross-user isolation & state shortcutting
  await assertFails(bobDb.collection("orders").doc("order_801").get());
  await assertFails(
    aliceDb.collection("orders").doc("order_bad").set(
      validOrderPayload(ALICE_UID, { status: "COMPLETED" })
    )
  );

  // Admin can list and update status
  await assertSucceeds(adminDb.collection("orders").get());
  await assertSucceeds(
    adminDb.collection("orders").doc("order_801").update({
      status: "CONFIRMED",
      updatedAt: pastTimestamp(),
    })
  );
});

// --- 7. STAFF REGISTRATION REQUESTS & VERIFIED STAFF USERS ---

test("Staff onboarding requests and verified staffUsers enforce OTP immutability and owner/admin isolation", async () => {
  const staffDb = testEnv.authenticatedContext(STAFF_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = adminContext().firestore();

  await assertSucceeds(
    staffDb.collection("staffRequests").doc("req_601").set(validStaffRequestPayload(STAFF_UID))
  );

  // Cross-user isolation
  await assertFails(bobDb.collection("staffRequests").doc("req_601").get());
  await assertFails(staffDb.collection("staffRequests").get());

  // Admin can inspect pending requests and OTP
  await assertSucceeds(adminDb.collection("staffRequests").get());

  // Requester cannot mutate OTP while verifying
  await assertFails(
    staffDb.collection("staffRequests").doc("req_601").update({
      adminOtp: "000000",
      status: "VERIFIED",
      updatedAt: pastTimestamp(),
    })
  );

  // Valid PENDING -> VERIFIED status update + staffUsers creation
  await assertSucceeds(
    staffDb.collection("staffRequests").doc("req_601").update({
      status: "VERIFIED",
      updatedAt: pastTimestamp(),
    })
  );
  await assertSucceeds(
    staffDb.collection("staffUsers").doc("staff_601").set(validStaffUserPayload(STAFF_UID))
  );
  await assertFails(bobDb.collection("staffUsers").doc("staff_601").get());
  await assertSucceeds(adminDb.collection("staffUsers").get());
});

// --- 8. DISTINCT PRIMARY KEY COLLECTIONS & CROSS-DEVICE LIVE SYNC ---

const MUMMY_UID = "mummy_admin_321";
const MUMMY_EMAIL = "mummy.khushi@gmail.com";
const STAFF_EMAIL = "sneha.stylist@gmail.com";

function mummyContext() {
  return testEnv.authenticatedContext(MUMMY_UID, {
    email: MUMMY_EMAIL,
    email_verified: true,
  });
}

function staffEmailContext() {
  return testEnv.authenticatedContext(STAFF_UID, {
    email: STAFF_EMAIL,
    email_verified: true,
  });
}

function validParlourSettingsPayload(overrides = {}) {
  return {
    parlourName: "Khushi Beauty Parlour",
    businessHours: "10:00 AM - 08:00 PM",
    whatsappNumber: "+91 9410448040",
    simpleAdminName: "Mummy (Admin)",
    isSimpleAdminEnabled: true,
    allowAdminCancelBooking: true,
    allowAdminCollectPayment: true,
    adminEmails: [ADMIN_EMAIL, MUMMY_EMAIL],
    updatedAt: pastTimestamp(),
    ...overrides,
  };
}

function validCustomerPayload(uid = ALICE_UID, overrides = {}) {
  const ts = pastTimestamp();
  return {
    userId: uid,
    customerKey: `CUST_${uid}`,
    numericId: 1,
    fullName: "Alice Customer",
    phone: "+91 98112 33445",
    email: "alice@gmail.com",
    address: "Hathras, UP",
    gender: "Female",
    dateOfBirth: "1998-05-14",
    accountStatus: "ACTIVE",
    authorizedEmails: [ADMIN_EMAIL, MUMMY_EMAIL],
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validStaffPayload(createdByUid = ADMIN_UID, overrides = {}) {
  const ts = pastTimestamp();
  return {
    staffKey: "STAFF_1",
    numericId: 1,
    fullName: "Sneha Sharma",
    email: STAFF_EMAIL,
    phone: "+91 98765 43210",
    specialization: "Hair & Bridal Expert",
    experienceYears: 6,
    gender: "Female",
    isApproved: true,
    isAvailable: true,
    rating: 4.9,
    reviewsCount: 120,
    staffUid: "",
    salonId: 1,
    createdByUid,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validOfferPayload(createdByUid = ADMIN_UID, overrides = {}) {
  const ts = pastTimestamp();
  return {
    offerKey: "OFFER_301",
    numericId: 301,
    code: "GLOW10",
    title: "Flat 10% OFF",
    discountPercent: 10,
    category: "All",
    validTill: "31 Dec 2026",
    minSpend: 0,
    description: "Instant 10% off all services",
    isActive: true,
    createdByUid,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validReviewPayload(uid = ALICE_UID, overrides = {}) {
  const ts = pastTimestamp();
  return {
    userId: uid,
    reviewKey: "REV_505",
    numericId: 901,
    bookingId: 505,
    bookingRef: "KB-1505",
    customerKey: `CUST_${uid}`,
    staffKey: "STAFF_1",
    customerName: "Alice Customer",
    serviceName: "Bridal Makeup",
    staffName: "Sneha Sharma",
    rating: 5,
    tags: ["Friendly Staff", "Great Glow"],
    comment: "Loved the bridal look!",
    authorizedEmails: [ADMIN_EMAIL, MUMMY_EMAIL, STAFF_EMAIL],
    createdAtLabel: "28 Nov 2026, 05:00 PM",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

test("Customers collection enforces distinct CUST_<uid> primary key and PII isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const mummyDb = mummyContext().firestore();
  const adminDb = adminContext().firestore();

  // Wrong primary key format rejected
  await assertFails(
    aliceDb.collection("customers").doc("WRONG_KEY").set(validCustomerPayload(ALICE_UID))
  );

  // Valid CUST_<uid> create & self update succeeds
  await assertSucceeds(
    aliceDb.collection("customers").doc(`CUST_${ALICE_UID}`).set(validCustomerPayload(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection("customers").doc(`CUST_${ALICE_UID}`).update({
      fullName: "Alice Updated",
      updatedAt: pastTimestamp(),
    })
  );

  // Cross-user isolation (Bob cannot read Alice)
  await assertFails(bobDb.collection("customers").doc(`CUST_${ALICE_UID}`).get());
  await assertFails(bobDb.collection("customers").get());

  // Mummy (via authorizedEmails) and Super Admin can list live customers
  await assertSucceeds(
    mummyDb.collection("customers").where("authorizedEmails", "array-contains", MUMMY_EMAIL).get()
  );
  await assertSucceeds(adminDb.collection("customers").get());
});

test("Cross-device live booking sync: Customer creates -> Staff & Delegated Admin (Mummy) see live and update", async () => {
  const adminDb = adminContext().firestore();
  const mummyDb = mummyContext().firestore();
  const staffDb = staffEmailContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Super Admin publishes parlourSettings with Mummy's Gmail, PIN toggle & salted PBKDF2 portal hashes
  await assertSucceeds(
    adminDb.collection("parlourSettings").doc("parlour_main").set({
      ...validParlourSettingsPayload(),
      isPinTestingEnabled: false,
      adminLoginPhone: "9811223344",
      adminPasswordHash: "pbkdf2$0123456789abcdef0123456789abcdef$0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
      superAdminLoginPhone: "9410448040",
      superAdminPasswordHash: "pbkdf2$fedcba9876543210fedcba9876543210$fedcba9876543210fedcba9876543210fedcba9876543210fedcba9876543210",
    })
  );
  // Customer cannot mutate parlourSettings (including isPinTestingEnabled / hashes) or list settings
  await assertFails(
    aliceDb.collection("parlourSettings").doc("parlour_main").update({ parlourName: "Hacked" })
  );
  await assertFails(
    aliceDb.collection("parlourSettings").doc("parlour_main").update({ isPinTestingEnabled: true })
  );
  await assertFails(aliceDb.collection("parlourSettings").get());
  // Signed-in customer can read singleton parlour_main
  await assertSucceeds(aliceDb.collection("parlourSettings").doc("parlour_main").get());

  // Device 1: Customer Alice creates booking with distinct keys & authorizedEmails
  await assertSucceeds(
    aliceDb.collection("bookings").doc("BOOK_901_abc12345").set(
      validBookingPayload(ALICE_UID, {
        bookingKey: "BOOK_901_abc12345",
        customerKey: `CUST_${ALICE_UID}`,
        staffKey: "STAFF_1",
        serviceKey: "SRV_101",
        staffUid: "",
        staffEmail: STAFF_EMAIL,
        authorizedEmails: [ADMIN_EMAIL, MUMMY_EMAIL, STAFF_EMAIL],
        numericId: 901,
        bookingRef: "KB-1901",
      })
    )
  );

  // Device 2 (Staff via verified email): lists live bookings and completes service
  await assertSucceeds(
    staffDb.collection("bookings").where("authorizedEmails", "array-contains", STAFF_EMAIL).get()
  );
  await assertSucceeds(
    staffDb.collection("bookings").doc("BOOK_901_abc12345").update({
      status: "IN_PROGRESS",
      updatedAt: pastTimestamp(),
    })
  );
  await assertSucceeds(
    staffDb.collection("bookings").doc("BOOK_901_abc12345").update({
      status: "COMPLETED",
      paymentStatus: "PAID",
      updatedAt: pastTimestamp(),
    })
  );

  // Device 2 (Delegated Admin Mummy): lists live bookings, collects payment, adds walk-in, adds staff & edits service price
  await assertSucceeds(
    mummyDb.collection("bookings").where("authorizedEmails", "array-contains", MUMMY_EMAIL).get()
  );
  await assertSucceeds(
    mummyDb.collection("bookings").doc("BOOK_902_walkin01").set(
      validBookingPayload(MUMMY_UID, {
        bookingKey: "BOOK_902_walkin01",
        customerKey: `CUST_${MUMMY_UID}`,
        staffKey: "STAFF_1",
        serviceKey: "SRV_101",
        staffEmail: STAFF_EMAIL,
        authorizedEmails: [ADMIN_EMAIL, MUMMY_EMAIL, STAFF_EMAIL],
        numericId: 902,
        bookingRef: "KW-1902",
        status: "COMPLETED",
        paymentStatus: "PAID",
      })
    )
  );
  await assertSucceeds(
    mummyDb.collection("services").doc("SRV_201").set(
      validServicePayload(MUMMY_UID, { serviceKey: "SRV_201", numericId: 201 })
    )
  );
  await assertSucceeds(
    mummyDb.collection("staff").doc("STAFF_1").set(validStaffPayload(MUMMY_UID))
  );

  // Staff can toggle own duty availability via verified email, but cannot change isApproved
  await assertSucceeds(
    staffDb.collection("staff").doc("STAFF_1").update({
      isAvailable: false,
      updatedAt: pastTimestamp(),
    })
  );
  await assertFails(
    staffDb.collection("staff").doc("STAFF_1").update({
      isApproved: false,
      updatedAt: pastTimestamp(),
    })
  );

  // Unauthorized customer Bob is blocked from listing Mummy's bookings or modifying staff/services
  await assertFails(
    bobDb.collection("bookings").where("authorizedEmails", "array-contains", MUMMY_EMAIL).get()
  );
  await assertFails(
    bobDb.collection("staff").doc("STAFF_1").update({ isAvailable: false, updatedAt: pastTimestamp() })
  );
});

test("Reviews and Offers enforce distinct primary keys, ownership, and RBAC", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const mummyDb = mummyContext().firestore();

  // Offers: Super Admin creates active & paused offers; guests/customers see active only
  await assertSucceeds(
    adminDb.collection("offers").doc("OFFER_301").set(validOfferPayload(ADMIN_UID))
  );
  await assertSucceeds(
    adminDb.collection("offers").doc("OFFER_302").set(
      validOfferPayload(ADMIN_UID, { offerKey: "OFFER_302", numericId: 302, code: "HIDDEN", isActive: false })
    )
  );
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertSucceeds(unauthDb.collection("offers").where("isActive", "==", true).get());
  await assertFails(unauthDb.collection("offers").doc("OFFER_302").get());
  await assertFails(aliceDb.collection("offers").doc("OFFER_303").set(validOfferPayload(ALICE_UID)));

  // Reviews: Alice submits REV_505; Mummy & Super Admin see it; Bob cannot
  await assertSucceeds(
    aliceDb.collection("reviews").doc("REV_505").set(validReviewPayload(ALICE_UID))
  );
  await assertSucceeds(
    mummyDb.collection("reviews").where("authorizedEmails", "array-contains", MUMMY_EMAIL).get()
  );
  await assertSucceeds(adminDb.collection("reviews").get());
  await assertFails(bobDb.collection("reviews").doc("REV_505").get());
  await assertFails(bobDb.collection("reviews").get());
});

function validGalleryPhotoPayload(createdByUid = ADMIN_UID, overrides = {}) {
  const ts = pastTimestamp();
  return {
    photoKey: "GAL_1001",
    numericId: 1001,
    title: "Royal Bridal Look",
    category: "Bridal",
    caption: "HD bridal makeup with traditional jewellery setting",
    imageBase64: "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==",
    imageUrl: "",
    imageRes: 0,
    uploadedBy: "Khushi Beauty Parlour",
    uploadedAtLabel: "30 Nov 2026",
    isActive: true,
    createdByUid,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

test("Gallery photos allow public active reads and Admin/Delegated Admin uploads while blocking customers and oversized images", async () => {
  const adminDb = adminContext().firestore();
  const mummyDb = mummyContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  // Super Admin saves parlourSettings with aboutBio, parlourAddress and Mummy's email
  await assertSucceeds(
    adminDb.collection("parlourSettings").doc("parlour_main").set(
      validParlourSettingsPayload({
        aboutBio: "Hathras trusted bridal & beauty studio.",
        parlourAddress: "Main Market, Hathras, UP",
      })
    )
  );

  // Super Admin and Delegated Admin (Mummy) can upload active gallery photos
  await assertSucceeds(
    adminDb.collection("galleryPhotos").doc("GAL_1001").set(validGalleryPhotoPayload(ADMIN_UID))
  );
  await assertSucceeds(
    mummyDb.collection("galleryPhotos").doc("GAL_1002").set(
      validGalleryPhotoPayload(MUMMY_UID, { photoKey: "GAL_1002", numericId: 1002, title: "Arabic Mehndi" })
    )
  );

  // Customers & guests can automatically read/list active gallery photos
  await assertSucceeds(unauthDb.collection("galleryPhotos").where("isActive", "==", true).get());
  await assertSucceeds(aliceDb.collection("galleryPhotos").where("isActive", "==", true).get());

  // Customer cannot upload, edit, or delete gallery photos
  await assertFails(
    aliceDb.collection("galleryPhotos").doc("GAL_1003").set(
      validGalleryPhotoPayload(ALICE_UID, { photoKey: "GAL_1003", numericId: 1003 })
    )
  );
  await assertFails(aliceDb.collection("galleryPhotos").doc("GAL_1001").delete());

  // Oversized base64 payload (> 350,000 chars) is rejected
  await assertFails(
    adminDb.collection("galleryPhotos").doc("GAL_HUGE").set(
      validGalleryPhotoPayload(ADMIN_UID, {
        photoKey: "GAL_HUGE",
        numericId: 1009,
        imageBase64: "A".repeat(360000),
      })
    )
  );

  // Delegated Admin can delete photo
  await assertSucceeds(mummyDb.collection("galleryPhotos").doc("GAL_1002").delete());
});


