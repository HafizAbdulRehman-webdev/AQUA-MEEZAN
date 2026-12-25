const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_meezan_001";
const ADMIN_EMAIL = "ar7392645@gmail.com";
const ALICE_UID = "alice_meezan_123";
const BOB_UID = "bob_meezan_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

function makeOrder(uid, overrides = {}) {
  const ts = pastDate(5000);
  return {
    userId: uid,
    customerName: "Alice Khan",
    customerPhone: "03001234567",
    productType: "JAR_19L",
    productTitle: "19L Pure Dispenser Jar",
    quantity: 3,
    unitPrice: 220,
    deliveryFee: 0,
    totalPrice: 660,
    deliveryAddress: "Suite 12, Gulberg",
    deliverySlot: "Morning 8-11 AM",
    status: "SCHEDULED",
    emptyJarsReturned: 2,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

test("Admin can manage catalog products; non-admins and spoofed emails cannot", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const spoofDb = testEnv
    .authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true })
    .firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  const productRef = adminDb.collection("products").doc("jar_12l");
  const created = pastDate(8000);

  await assertSucceeds(
    productRef.set({
      title: "12L Slim Dispenser Jar",
      subtitle: "Compact mineral water jar for small families",
      unitLabel: "jar",
      unitPrice: 170.0,
      imageKey: "JAR",
      returnable: true,
      active: true,
      sortOrder: 4,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("products").get());
  await assertFails(unauthDb.collection("products").get());

  await assertFails(
    spoofDb.collection("products").doc("jar_12l").update({
      unitPrice: 1.0,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    aliceDb.collection("products").doc("jar_12l").update({
      unitPrice: 10.0,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(aliceDb.collection("products").doc("jar_12l").delete());

  await assertSucceeds(
    productRef.update({
      unitPrice: 185.0,
      updatedAt: pastDate(1000),
    })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("orders")
      .doc("order_12l")
      .set(makeOrder(ALICE_UID, { productType: "jar_12l", productTitle: "12L Slim Dispenser Jar", unitPrice: 185, totalPrice: 555 }))
  );

  await assertSucceeds(productRef.delete());
});

test("Orders require a valid Pakistani mobile number (03XXXXXXXXX)", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ordersCol = aliceDb.collection("users").doc(ALICE_UID).collection("orders");

  // Missing phone -> DENIED
  const noPhone = makeOrder(ALICE_UID);
  delete noPhone.customerPhone;
  await assertFails(ordersCol.doc("no_phone").set(noPhone));

  // Invalid phone formats -> DENIED
  await assertFails(ordersCol.doc("bad_1").set(makeOrder(ALICE_UID, { customerPhone: "1234567" })));
  await assertFails(ordersCol.doc("bad_2").set(makeOrder(ALICE_UID, { customerPhone: "04212345678" })));
  await assertFails(ordersCol.doc("bad_3").set(makeOrder(ALICE_UID, { customerPhone: "0300-1234567" })));
  await assertFails(ordersCol.doc("bad_4").set(makeOrder(ALICE_UID, { customerPhone: "+923001234567" })));

  // Valid normalized PK mobile number -> ALLOWED on both user orders & /all_orders mirror
  const validOrder = makeOrder(ALICE_UID, { customerPhone: "03219876543" });
  await assertSucceeds(ordersCol.doc("ok_1").set(validOrder));
  await assertSucceeds(aliceDb.collection("all_orders").doc("ok_1").set(validOrder));
});

test("Admin can trace and manage all customer orders; regular users cannot list /all_orders", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const aliceOrder = makeOrder(ALICE_UID, { customerName: "Alice", customerPhone: "03001112223" });
  const bobOrder = makeOrder(BOB_UID, { customerName: "Bob", customerPhone: "03334445556" });

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("ord_a").set(aliceOrder));
  await assertSucceeds(aliceDb.collection("all_orders").doc("ord_a").set(aliceOrder));
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).collection("orders").doc("ord_b").set(bobOrder));
  await assertSucceeds(bobDb.collection("all_orders").doc("ord_b").set(bobOrder));

  // Regular users CANNOT list /all_orders or read each other's order
  await assertFails(aliceDb.collection("all_orders").get());
  await assertFails(bobDb.collection("all_orders").get());
  await assertFails(bobDb.collection("all_orders").doc("ord_a").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("orders").get());

  // Admin CAN list all_orders and assign driver / advance status on Alice's order
  const snap = await assertSucceeds(adminDb.collection("all_orders").get());
  if (snap.size !== 2) {
    throw new Error(`Expected 2 orders for admin, got ${snap.size}`);
  }
  await assertSucceeds(
    adminDb.collection("all_orders").doc("ord_a").update({
      status: "DISPATCHED",
      assignedDriver: "Rider Bilal",
      adminNote: "Call 10 min before arrival",
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).collection("orders").doc("ord_a").update({
      status: "DISPATCHED",
      assignedDriver: "Rider Bilal",
      adminNote: "Call 10 min before arrival",
      updatedAt: pastDate(1000),
    })
  );
});

test("Admin can update /settings/plant; customers can read only", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  const settingsPayload = {
    plantName: "Aqua Meezan",
    helplinePhone: "03001234567",
    acceptingOrders: true,
    announcement: "Same-day chilled water delivery!",
    deliveryFee: 50,
    freeDeliveryThreshold: 1000,
    expressFee: 100,
    tdsPpm: 68,
    phLevel: 7.4,
    flowLph: "1.4k L/h",
    updatedAt: pastDate(1000),
  };

  await assertFails(aliceDb.collection("settings").doc("plant").set(settingsPayload));
  await assertSucceeds(adminDb.collection("settings").doc("plant").set(settingsPayload));
  await assertSucceeds(aliceDb.collection("settings").doc("plant").get());
  await assertFails(unauthDb.collection("settings").doc("plant").get());
});

test("Owner lifecycle transitions lock terminal states", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const orderRef = aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("order_101");

  await assertSucceeds(orderRef.set(makeOrder(ALICE_UID)));
  await assertSucceeds(orderRef.update({ status: "DISPATCHED", updatedAt: pastDate(2000) }));
  await assertSucceeds(orderRef.update({ status: "DELIVERED", emptyJarsReturned: 3, updatedAt: pastDate(1000) }));
  await assertFails(orderRef.update({ status: "CANCELLED", updatedAt: pastDate(500) }));
});

test("Owner can manage subscriptions and append concierge messages", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(8000);

  const subRef = aliceDb.collection("users").doc(ALICE_UID).collection("subscriptions").doc("sub_weekly");
  await assertSucceeds(
    subRef.set({
      userId: ALICE_UID,
      planName: "Home Weekly Refill",
      productType: "jar_12l",
      quantity: 4,
      cadence: "WEEKLY",
      deliveryDay: "Monday",
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(subRef.update({ active: false, updatedAt: pastDate(1000) }));

  const msgRef = aliceDb.collection("users").doc(ALICE_UID).collection("concierge_messages").doc("msg_1");
  await assertSucceeds(
    msgRef.set({
      userId: ALICE_UID,
      sender: "HALA",
      content: "Welcome to Aqua Meezan!",
      createdAt: pastDate(1000),
    })
  );
  await assertFails(msgRef.update({ content: "Tampered message" }));
});
