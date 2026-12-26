const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "rider_alice_101";
const BOB_UID = "rider_bob_202";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, ts) {
  return {
    userId: uid,
    displayName: "Arjun Das",
    email: "arjun@example.com",
    phone: "+91 9830011223",
    vehicleType: "SCOOTER",
    vehicleNumber: "WB02AB1234",
    zone: "Salt Lake Sector V",
    currencySymbol: "₹",
    dailyTarget: 1200,
    online: false,
    shiftStartedAtMs: 0,
    rating: 4.9,
    acceptanceRate: 96,
    totalDeliveries: 0,
    totalEarnings: 0,
    totalDistanceKm: 0,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validDeliveryPayload(uid, ts, status = "AVAILABLE") {
  return {
    userId: uid,
    orderCode: "CR-4821",
    status,
    merchantName: "Arsalan Express",
    pickupAddress: "Park Circus 7-Point, Kolkata",
    customerName: "Riya Sen",
    customerPhone: "+91 9831122334",
    dropAddress: "Ballygunge Place, Flat 4B",
    itemSummary: "2x Chicken Biryani, 1x Firni",
    itemCount: 3,
    distanceKm: 4.2,
    baseFare: 55,
    bonusAmount: 20,
    tipAmount: 0,
    totalPayout: 75,
    paymentMode: "PREPAID",
    codAmount: 0,
    otpCode: "4821",
    etaMinutes: 22,
    completedDayKey: "",
    notes: "Call on arrival at gate",
    createdAt: ts,
    updatedAt: ts,
  };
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write riders or deliveries", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("riders").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("riders").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, ts)));
  await assertFails(unauthDb.collection("riders").doc(ALICE_UID).collection("deliveries").get());
  await assertFails(unauthDb.collection("riders").doc(ALICE_UID).collection("deliveries").doc("ord_1").set(validDeliveryPayload(ALICE_UID, ts)));
});

test("Rider owner can create, read, toggle shift, update settings, and increment stats", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const profileRef = aliceDb.collection("riders").doc(ALICE_UID);

  await assertSucceeds(profileRef.set(validProfilePayload(ALICE_UID, created)));
  await assertSucceeds(profileRef.get());

  // Listing all riders is denied
  await assertFails(aliceDb.collection("riders").get());

  // Shift toggle action
  await assertSucceeds(profileRef.update({
    online: true,
    shiftStartedAtMs: Date.now() - 5000,
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Profile edit action
  await assertSucceeds(profileRef.update({
    vehicleType: "EV",
    zone: "New Town Action Area I",
    currencySymbol: "৳",
    dailyTarget: 1800,
    updatedAt: new Date(Date.now() - 500),
  }));

  // Stats increment action
  await assertSucceeds(profileRef.update({
    totalDeliveries: 1,
    totalEarnings: 95,
    totalDistanceKm: 4.2,
    updatedAt: new Date(Date.now() - 200),
  }));

  // Shadow field injection must fail
  await assertFails(profileRef.update({
    isAdmin: true,
    updatedAt: new Date(Date.now() - 100),
  }));

  // Future timestamp must fail
  await assertFails(profileRef.update({
    online: false,
    updatedAt: new Date(Date.now() + 60000),
  }));
});

test("Rider cannot access or modify another rider's profile or deliveries", async () => {
  const ts = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("riders").doc(BOB_UID).set(validProfilePayload(BOB_UID, ts));
    await db.collection("riders").doc(BOB_UID).collection("deliveries").doc("ord_bob").set(validDeliveryPayload(BOB_UID, ts));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("riders").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("riders").doc(BOB_UID).update({ online: false, updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(aliceDb.collection("riders").doc(BOB_UID).collection("deliveries").get());
  await assertFails(aliceDb.collection("riders").doc(BOB_UID).collection("deliveries").doc("ord_bob").get());
});

test("Delivery lifecycle transitions and terminal locking work strictly", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const deliveries = aliceDb.collection("riders").doc(ALICE_UID).collection("deliveries");

  // Empty list query succeeds on user-scoped subcollection
  await assertSucceeds(deliveries.get());

  // Valid create (no @DocumentId id field)
  const docRef = deliveries.doc("ord_100");
  await assertSucceeds(docRef.set(validDeliveryPayload(ALICE_UID, created, "AVAILABLE")));

  // Extra id field rejected
  await assertFails(deliveries.doc("ord_bad_id").set({
    ...validDeliveryPayload(ALICE_UID, created),
    id: "ord_bad_id",
  }));

  // Skipping AVAILABLE -> DELIVERED must fail
  await assertFails(docRef.update({
    status: "DELIVERED",
    completedDayKey: "2026-12-26",
    updatedAt: new Date(Date.now() - 4000),
  }));

  // Valid step-by-step lifecycle
  await assertSucceeds(docRef.update({ status: "ASSIGNED", updatedAt: new Date(Date.now() - 3000) }));
  await assertSucceeds(docRef.update({ status: "AT_PICKUP", updatedAt: new Date(Date.now() - 2500) }));
  await assertSucceeds(docRef.update({ status: "PICKED_UP", updatedAt: new Date(Date.now() - 2000) }));

  // Update tip while active
  await assertSucceeds(docRef.update({
    tipAmount: 25,
    totalPayout: 100,
    updatedAt: new Date(Date.now() - 1500),
  }));

  // Complete delivery
  await assertSucceeds(docRef.update({
    status: "DELIVERED",
    completedDayKey: "2026-12-26",
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Terminal state locking: no updates allowed after DELIVERED
  await assertFails(docRef.update({
    status: "CANCELLED",
    updatedAt: new Date(Date.now() - 500),
  }));
  await assertFails(docRef.update({
    tipAmount: 500,
    totalPayout: 575,
    updatedAt: new Date(Date.now() - 500),
  }));

  // Owner can delete delivery record
  await assertSucceeds(docRef.delete());
});

test("Invalid OTP, immutable field change, and oversized values fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 10000);
  const deliveries = aliceDb.collection("riders").doc(ALICE_UID).collection("deliveries");

  // Non-numeric OTP rejected
  await assertFails(deliveries.doc("ord_otp").set({
    ...validDeliveryPayload(ALICE_UID, ts),
    otpCode: "ABCD",
  }));

  // Valid doc created
  const docRef = deliveries.doc("ord_200");
  await assertSucceeds(docRef.set(validDeliveryPayload(ALICE_UID, ts, "ASSIGNED")));

  // Mutating createdAt rejected
  await assertFails(docRef.update({
    createdAt: new Date(Date.now() - 2000),
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Oversized notes rejected
  await assertFails(docRef.update({
    notes: "x".repeat(350),
    updatedAt: new Date(Date.now() - 1000),
  }));
});
