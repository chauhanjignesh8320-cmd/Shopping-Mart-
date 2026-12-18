const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_store";
const BOB_UID = "bob_store";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validStoreProfile(uid, now) {
  return {
    userId: uid,
    storeName: "Patel Boutique",
    ownerName: "Aks Patel",
    phone: "9876543210",
    defaultMarginPercent: 30,
    createdAt: now,
    updatedAt: now,
  };
}

function validProduct(uid, now) {
  return {
    userId: uid,
    name: "Banarasi Silk Kurti",
    description: "Festive wear, sizes M-XXL",
    category: "FASHION",
    supplierSource: "Surat Wholesale",
    supplierPrice: 350.0,
    sellingPrice: 549.0,
    stockQty: 20,
    active: true,
    createdAt: now,
    updatedAt: now,
  };
}

function validOrder(uid, now) {
  return {
    userId: uid,
    orderNumber: "ORD-1042",
    customerName: "Priya Shah",
    customerPhone: "9898012345",
    deliveryAddress: "12 MG Road, Ahmedabad",
    paymentMethod: "COD",
    itemSummary: "Banarasi Silk Kurti x2",
    totalItemsCount: 2,
    supplierTotal: 700.0,
    sellingTotal: 1098.0,
    profitTotal: 398.0,
    status: "NEW",
    createdAt: now,
    updatedAt: now,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write store profile, products, or orders", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).set(validStoreProfile(ALICE_UID, past)));
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("products").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("orders").get());
});

test("Owner can create products, update selling price, and reject ghost/immutable mutations", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 10000);
  const prodRef = alice.collection("users").doc(ALICE_UID).collection("products").doc("prod_1");

  await assertSucceeds(prodRef.set(validProduct(ALICE_UID, past)));

  // Update selling price & active status
  await assertSucceeds(
    prodRef.update({
      sellingPrice: 599.0,
      active: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // List products succeeds for owner
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("products").get());

  // Reject ghost field & immutable createdAt mutation
  await assertFails(prodRef.update({ isFeatured: true, updatedAt: new Date(Date.now() - 500) }));
  await assertFails(prodRef.update({ createdAt: new Date(Date.now() - 500), updatedAt: new Date(Date.now() - 500) }));
});

test("Cross-user isolation: Bob cannot read or modify Alice's products or customer orders", async () => {
  const past = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set(validStoreProfile(ALICE_UID, past));
    await db.collection("users").doc(ALICE_UID).collection("products").doc("p1").set(validProduct(ALICE_UID, past));
    await db.collection("users").doc(ALICE_UID).collection("orders").doc("o1").set(validOrder(ALICE_UID, past));
  });

  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("products").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("orders").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("orders").doc("o1").update({ status: "CANCELLED", updatedAt: new Date(Date.now() - 500) }));
});

test("Orders enforce NEW creation and terminal locking after DELIVERED", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 10000);
  const orderRef = alice.collection("users").doc(ALICE_UID).collection("orders").doc("ord_1");

  // Must start as NEW
  await assertFails(orderRef.set({ ...validOrder(ALICE_UID, past), status: "DELIVERED" }));
  await assertSucceeds(orderRef.set(validOrder(ALICE_UID, past)));

  // Transition NEW -> CONFIRMED -> DELIVERED
  await assertSucceeds(orderRef.update({ status: "CONFIRMED", updatedAt: new Date(Date.now() - 2000) }));
  await assertSucceeds(orderRef.update({ status: "DELIVERED", updatedAt: new Date(Date.now() - 1000) }));

  // Terminal lock: cannot modify after DELIVERED
  await assertFails(orderRef.update({ status: "CANCELLED", updatedAt: new Date(Date.now() - 500) }));
});
