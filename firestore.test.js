const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_deepa";
const OWNER_EMAIL = "narivurudeepa2000@gmail.com";
const ALICE_UID = "customer_alice";
const BOB_UID = "customer_bob";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validPicklePayload(overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    name: "Andhra Chicken Pickle",
    category: "non_veg",
    description: "Crispy boneless chicken tossed in Guntur chili garlic masala.",
    spiceLevel: "fiery",
    imageKey: "chicken_pickle",
    price250g: 320,
    price500g: 620,
    price1kg: 1180,
    stockQty: 24,
    shelfLifeDays: 120,
    oilType: "Cold-pressed Sesame Oil",
    featured: true,
    available: true,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validOrderPayload(customerId, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    customerId,
    customerEmail: "alice@example.com",
    customerName: "Alice Rao",
    phone: "9876543210",
    deliveryAddress: "14 Banjara Hills Road, Hyderabad 500034",
    items: [
      {
        pickleId: "chicken_boneless",
        pickleName: "Andhra Chicken Pickle",
        category: "non_veg",
        weightGrams: 500,
        unitPriceInr: 620,
        quantity: 2,
      },
    ],
    subtotalInr: 1240,
    deliveryFeeInr: 0,
    totalInr: 1240,
    status: "placed",
    paymentMethod: "cod_upi",
    stockDeducted: false,
    createdAt: now,
    updatedAt: now,
    ...overrides,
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("pickles").get());
  await assertFails(unauthDb.collection("orders").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("pickles").doc("p1").set(validPicklePayload()));
  await assertFails(unauthDb.collection("orders").doc("o1").set(validOrderPayload(ALICE_UID)));
});

test("Verified owner can create, update, adjust stock, and delete pickles", async () => {
  const ownerDb = testEnv
    .authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true })
    .firestore();

  await assertSucceeds(ownerDb.collection("pickles").doc("chicken_1").set(validPicklePayload()));
  await assertSucceeds(
    ownerDb.collection("pickles").doc("chicken_1").update({
      stockQty: 18,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Reject immutable createdAt modification
  await assertFails(
    ownerDb.collection("pickles").doc("chicken_1").update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );
  // Reject ghost field on create
  await assertFails(
    ownerDb.collection("pickles").doc("chicken_2").set(validPicklePayload({ id: "chicken_2" }))
  );
  await assertSucceeds(ownerDb.collection("pickles").doc("chicken_1").delete());
});

test("Spoofed unverified owner email and regular customers cannot write pickles", async () => {
  const spoofDb = testEnv
    .authenticatedContext("spoof_1", { email: OWNER_EMAIL, email_verified: false })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true })
    .firestore();

  await assertFails(spoofDb.collection("pickles").doc("p1").set(validPicklePayload()));
  await assertFails(aliceDb.collection("pickles").doc("p1").set(validPicklePayload()));
  await assertFails(spoofDb.collection("orders").get());

  // Customer can read catalog
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("pickles").doc("p1").set(validPicklePayload());
  });
  await assertSucceeds(aliceDb.collection("pickles").get());
});

test("Customer order creation, ownership isolation, cancellation, and owner fulfillment", async () => {
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true })
    .firestore();
  const ownerDb = testEnv
    .authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true })
    .firestore();

  // Valid order with optional notes omitted (matches .filterValues { it != null })
  await assertSucceeds(aliceDb.collection("orders").doc("ord_1").set(validOrderPayload(ALICE_UID)));

  // Reject tampered totalInr
  await assertFails(
    aliceDb.collection("orders").doc("ord_bad_total").set(validOrderPayload(ALICE_UID, { totalInr: 1 }))
  );

  // Reject customer creating order as someone else
  await assertFails(aliceDb.collection("orders").doc("ord_spoof").set(validOrderPayload(BOB_UID)));

  // Reject future timestamp
  await assertFails(
    aliceDb
      .collection("orders")
      .doc("ord_future")
      .set(validOrderPayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) }))
  );

  // Filtered customer query succeeds; unfiltered customer query fails
  await assertSucceeds(aliceDb.collection("orders").where("customerId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("orders").get());

  // Cross-user isolation: Bob cannot read or mutate Alice's order
  await assertFails(bobDb.collection("orders").doc("ord_1").get());
  await assertFails(
    bobDb.collection("orders").doc("ord_1").update({
      status: "cancelled",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Owner can list all orders and advance status + mark stockDeducted
  await assertSucceeds(ownerDb.collection("orders").get());
  await assertSucceeds(
    ownerDb.collection("orders").doc("ord_1").update({
      status: "packing",
      stockDeducted: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Customer cannot cancel once order is already packing
  await assertFails(
    aliceDb.collection("orders").doc("ord_1").update({
      status: "cancelled",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Customer CAN cancel a newly placed order
  await assertSucceeds(aliceDb.collection("orders").doc("ord_2").set(validOrderPayload(ALICE_UID)));
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_2").update({
      status: "cancelled",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Nobody can delete orders
  await assertFails(ownerDb.collection("orders").doc("ord_1").delete());
  await assertFails(aliceDb.collection("orders").doc("ord_2").delete());
});

test("User profiles are PII-isolated and admin markers are read-only", async () => {
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true })
    .firestore();
  const ownerDb = testEnv
    .authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true })
    .firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Rao",
      email: "alice@example.com",
      phone: "9876543210",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot read Alice's PII profile
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  // Owner can read customer profile
  await assertSucceeds(ownerDb.collection("users").doc(ALICE_UID).get());
  // Self-assigned admin write must fail
  await assertFails(aliceDb.collection("admins").doc(ALICE_UID).set({ role: "owner" }));
});
