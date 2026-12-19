const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_owner";
const ADMIN_TOKEN = { email: "chauhanjignesh8320@gmail.com", email_verified: true };
const CUSTOMER_A_UID = "customer_a";
const CUSTOMER_A_TOKEN = { email: "customerA@gmail.com", email_verified: true };
const CUSTOMER_B_UID = "customer_b";
const CUSTOMER_B_TOKEN = { email: "customerB@gmail.com", email_verified: true };

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validStoreProfile(now) {
  return {
    storeName: "MarginMart Store",
    ownerName: "Jignesh Chauhan",
    ownerEmail: "chauhanjignesh8320@gmail.com",
    phone: "9876543210",
    defaultMarginPercent: 30,
    createdAt: now,
    updatedAt: now,
  };
}

function validProduct(ownerUid, now) {
  return {
    ownerUid,
    name: "Banarasi Silk Kurti",
    description: "Festive wear, sizes M-XXL",
    category: "FASHION",
    sellingPrice: 549.0,
    stockQty: 20,
    active: true,
    createdAt: now,
    updatedAt: now,
  };
}

function validCost(ownerUid, now) {
  return {
    ownerUid,
    supplierSource: "Surat Wholesale",
    supplierPrice: 350.0,
    updatedAt: now,
  };
}

function validOrder(customerUid, now) {
  return {
    customerUid,
    orderNumber: "ORD-1042",
    customerName: "Priya Shah",
    customerPhone: "9898012345",
    deliveryAddress: "12 MG Road, Ahmedabad",
    paymentMethod: "COD",
    itemSummary: "Banarasi Silk Kurti x2",
    lineItemsJson: '[{"productId":"prod_1","qty":2}]',
    totalItemsCount: 2,
    sellingTotal: 1098.0,
    status: "NEW",
    createdAt: now,
    updatedAt: now,
  };
}

function validWallet(uid, name, code, now) {
  return {
    userId: uid,
    displayName: name,
    referralCode: code,
    rewardPoints: 0,
    totalReferrals: 0,
    createdAt: now,
    updatedAt: now,
  };
}

function validReferralClaim(referredUid, referredName, referrerUid, referrerName, code, now) {
  return {
    referredUid,
    referredName,
    referrerUid,
    referrerName,
    referralCode: code,
    bonusPoints: 50,
    status: "PENDING",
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

test("Unauthenticated users cannot read or write any shared store or referral collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(unauth.collection("stores").doc("main").get());
  await assertFails(unauth.collection("products").get());
  await assertFails(unauth.collection("productCosts").get());
  await assertFails(unauth.collection("orders").get());
  await assertFails(unauth.collection("users").doc(CUSTOMER_A_UID).get());
  await assertFails(unauth.collection("referralCodes").doc("MMABC123").get());
  await assertFails(unauth.collection("referrals").doc(CUSTOMER_A_UID).get());
  await assertFails(unauth.collection("orders").doc("o1").set(validOrder(CUSTOMER_A_UID, past)));
});

test("Admin can manage store, products, and private product costs", async () => {
  const admin = testEnv.authenticatedContext(ADMIN_UID, ADMIN_TOKEN).firestore();
  const past = new Date(Date.now() - 10000);

  await assertSucceeds(admin.collection("stores").doc("main").set(validStoreProfile(past)));
  await assertSucceeds(
    admin.collection("stores").doc("main").update({
      upiId: "marginmart@ybl",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(admin.collection("products").doc("prod_1").set(validProduct(ADMIN_UID, past)));
  await assertSucceeds(admin.collection("productCosts").doc("prod_1").set(validCost(ADMIN_UID, past)));
  await assertSucceeds(
    admin.collection("products").doc("prod_1").update({
      sellingPrice: 599.0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    admin.collection("products").doc("prod_1").update({
      supplierPrice: 100.0,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Customers can browse shared store and products, but cannot read private costs or modify catalog", async () => {
  const past = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("stores").doc("main").set(validStoreProfile(past));
    await db.collection("products").doc("prod_1").set(validProduct(ADMIN_UID, past));
    await db.collection("productCosts").doc("prod_1").set(validCost(ADMIN_UID, past));
  });

  const customer = testEnv.authenticatedContext(CUSTOMER_A_UID, CUSTOMER_A_TOKEN).firestore();
  await assertSucceeds(customer.collection("stores").doc("main").get());
  await assertSucceeds(customer.collection("products").get());
  await assertFails(customer.collection("productCosts").get());
  await assertFails(customer.collection("productCosts").doc("prod_1").get());
  await assertFails(customer.collection("products").doc("prod_1").update({ sellingPrice: 1.0, updatedAt: new Date(Date.now() - 500) }));
  await assertFails(customer.collection("products").doc("prod_1").delete());
  await assertFails(customer.collection("stores").doc("main").update({ storeName: "Hacked", updatedAt: new Date(Date.now() - 500) }));
  await assertFails(customer.collection("stores").doc("main").update({ upiId: "scammer@ybl", updatedAt: new Date(Date.now() - 500) }));
});

test("Customers can place NEW orders and read only their own; admin reads all and advances status", async () => {
  const past = new Date(Date.now() - 10000);
  const customerA = testEnv.authenticatedContext(CUSTOMER_A_UID, CUSTOMER_A_TOKEN).firestore();
  const customerB = testEnv.authenticatedContext(CUSTOMER_B_UID, CUSTOMER_B_TOKEN).firestore();
  const admin = testEnv.authenticatedContext(ADMIN_UID, ADMIN_TOKEN).firestore();

  await assertFails(customerA.collection("orders").doc("o_bad1").set(validOrder(CUSTOMER_B_UID, past)));
  await assertFails(customerA.collection("orders").doc("o_bad2").set({ ...validOrder(CUSTOMER_A_UID, past), status: "CONFIRMED" }));
  await assertSucceeds(customerA.collection("orders").doc("ord_a").set(validOrder(CUSTOMER_A_UID, past)));
  await assertSucceeds(customerA.collection("orders").where("customerUid", "==", CUSTOMER_A_UID).get());
  await assertFails(customerB.collection("orders").doc("ord_a").get());
  await assertFails(customerB.collection("orders").get());
  await assertFails(customerA.collection("orders").doc("ord_a").update({ status: "DELIVERED", updatedAt: new Date(Date.now() - 500) }));
  await assertSucceeds(admin.collection("orders").get());
  await assertSucceeds(admin.collection("orders").doc("ord_a").update({ status: "CONFIRMED", updatedAt: new Date(Date.now() - 2000) }));
  await assertSucceeds(admin.collection("orders").doc("ord_a").update({ status: "DELIVERED", updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(admin.collection("orders").doc("ord_a").update({ status: "CANCELLED", updatedAt: new Date(Date.now() - 500) }));
});

test("Refer & Earn blocks self-referral and self-crediting; admin approves once and credits points", async () => {
  const past = new Date(Date.now() - 10000);
  const customerA = testEnv.authenticatedContext(CUSTOMER_A_UID, CUSTOMER_A_TOKEN).firestore();
  const customerB = testEnv.authenticatedContext(CUSTOMER_B_UID, CUSTOMER_B_TOKEN).firestore();
  const admin = testEnv.authenticatedContext(ADMIN_UID, ADMIN_TOKEN).firestore();

  // Cannot create wallet with free points
  await assertFails(customerA.collection("users").doc(CUSTOMER_A_UID).set({ ...validWallet(CUSTOMER_A_UID, "Alice", "MMALICE1", past), rewardPoints: 500 }));
  await assertSucceeds(customerA.collection("users").doc(CUSTOMER_A_UID).set(validWallet(CUSTOMER_A_UID, "Alice", "MMALICE1", past)));
  await assertSucceeds(customerA.collection("referralCodes").doc("MMALICE1").set({ ownerUid: CUSTOMER_A_UID, ownerName: "Alice", code: "MMALICE1", createdAt: past }));
  await assertSucceeds(customerB.collection("users").doc(CUSTOMER_B_UID).set(validWallet(CUSTOMER_B_UID, "Bob", "MMBOB123", past)));

  // Customer cannot self-inflate reward points
  await assertFails(customerA.collection("users").doc(CUSTOMER_A_UID).update({ rewardPoints: 100, updatedAt: new Date(Date.now() - 1000) }));
  // Bob can look up Alice's code by exact ID, but cannot list all codes
  await assertSucceeds(customerB.collection("referralCodes").doc("MMALICE1").get());
  await assertFails(customerB.collection("referralCodes").get());

  // Self-referral denied
  await assertFails(customerA.collection("referrals").doc(CUSTOMER_A_UID).set(validReferralClaim(CUSTOMER_A_UID, "Alice", CUSTOMER_A_UID, "Alice", "MMALICE1", past)));
  // Valid claim created by Bob once
  await assertSucceeds(customerB.collection("referrals").doc(CUSTOMER_B_UID).set(validReferralClaim(CUSTOMER_B_UID, "Bob", CUSTOMER_A_UID, "Alice", "MMALICE1", past)));
  // Bob cannot self-approve
  await assertFails(customerB.collection("referrals").doc(CUSTOMER_B_UID).update({ status: "APPROVED", updatedAt: new Date(Date.now() - 1000) }));
  // Admin lists & approves once, and credits both wallets
  await assertSucceeds(admin.collection("referrals").get());
  await assertSucceeds(admin.collection("referrals").doc(CUSTOMER_B_UID).update({ status: "APPROVED", updatedAt: new Date(Date.now() - 1000) }));
  await assertSucceeds(admin.collection("users").doc(CUSTOMER_A_UID).update({ rewardPoints: 50, totalReferrals: 1, updatedAt: new Date(Date.now() - 1000) }));
  await assertSucceeds(admin.collection("users").doc(CUSTOMER_B_UID).update({ rewardPoints: 50, updatedAt: new Date(Date.now() - 1000) }));
  // Cannot re-approve / modify after APPROVED
  await assertFails(admin.collection("referrals").doc(CUSTOMER_B_UID).update({ status: "REJECTED", updatedAt: new Date(Date.now() - 500) }));
});
