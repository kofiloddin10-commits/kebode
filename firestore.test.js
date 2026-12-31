const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_EMAIL = "kofiloddin10@gmail.com";
const NEW_ADMIN_EMAIL = "newadmin@example.com";
const ADMIN_UID = "admin_uid_1";
const ALICE_UID = "alice_123";
const ALICE_EMAIL = "alice@example.com";
const BOB_UID = "bob_456";
const BOB_EMAIL = "bob@example.com";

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

function adminCtx(email = ADMIN_EMAIL, verified = true) {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email,
    email_verified: verified,
  });
}

function userCtx(uid, email, verified = true) {
  return testEnv.authenticatedContext(uid, {
    email,
    email_verified: verified,
  });
}

test("Unauthenticated users cannot read or write config, users, or purchases", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("config").doc("payment").get());
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("purchases").get());
});

test("Bootstrap admin can write payment config; regular user & unverified spoofed admin cannot", async () => {
  const adminDb = adminCtx().firestore();
  const spoofDb = adminCtx(ADMIN_EMAIL, false).firestore();
  const aliceDb = userCtx(ALICE_UID, ALICE_EMAIL).firestore();
  const now = new Date(Date.now() - 1000);

  const validConfig = {
    priceBdt: 299,
    bkashNumber: "01712345678",
    nagadNumber: "01812345678",
    adminEmail: ADMIN_EMAIL,
    paymentNote: "Send Money করে TrxID দিন।",
    updatedAt: now,
  };

  await assertFails(spoofDb.collection("config").doc("payment").set(validConfig));
  await assertFails(aliceDb.collection("config").doc("payment").set(validConfig));
  await assertSucceeds(adminDb.collection("config").doc("payment").set(validConfig));

  // Signed-in user can read payment config
  await assertSucceeds(aliceDb.collection("config").doc("payment").get());

  // Cannot list config collection
  await assertFails(aliceDb.collection("config").get());

  // Dynamic admin email switch works after config update
  await assertSucceeds(
    adminDb.collection("config").doc("payment").update({
      adminEmail: NEW_ADMIN_EMAIL,
      priceBdt: 350,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  const newAdminDb = testEnv
    .authenticatedContext("new_admin_uid", {
      email: NEW_ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
  await assertSucceeds(
    newAdminDb.collection("config").doc("payment").update({
      priceBdt: 399,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Users can create own profile without self-granting license, and cannot read others", async () => {
  const aliceDb = userCtx(ALICE_UID, ALICE_EMAIL).firestore();
  const bobDb = userCtx(BOB_UID, BOB_EMAIL).firestore();
  const adminDb = adminCtx().firestore();
  const past = new Date(Date.now() - 5000);

  // Self-granting licenseActive = true on create MUST fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: ALICE_EMAIL,
      displayName: "Alice",
      licenseActive: true,
      licenseMethod: "BKASH",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Valid initial profile
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: ALICE_EMAIL,
      displayName: "Alice",
      licenseActive: false,
      licenseMethod: "",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Bob cannot read Alice's profile
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());

  // Alice cannot self-upgrade licenseActive
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      licenseActive: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Alice can update displayName
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice Rahman",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin can activate license
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      licenseActive: true,
      licenseMethod: "BKASH",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("bKash/Nagad purchase flow enforces ownership, PENDING status, and admin-only approval", async () => {
  const aliceDb = userCtx(ALICE_UID, ALICE_EMAIL).firestore();
  const bobDb = userCtx(BOB_UID, BOB_EMAIL).firestore();
  const adminDb = adminCtx().firestore();
  const past = new Date(Date.now() - 5000);

  const validPurchase = {
    userId: ALICE_UID,
    userEmail: ALICE_EMAIL,
    userName: "Alice",
    method: "BKASH",
    senderNumber: "01799887766",
    trxId: "BKX987654",
    amountBdt: 299,
    status: "PENDING",
    createdAt: past,
    updatedAt: past,
  };

  // Buyer cannot submit directly as APPROVED
  await assertFails(
    aliceDb
      .collection("purchases")
      .doc("p_spoof")
      .set({ ...validPurchase, status: "APPROVED" })
  );

  // Buyer cannot include @DocumentId `id` field
  await assertFails(
    aliceDb
      .collection("purchases")
      .doc("p_with_id")
      .set({ ...validPurchase, id: "p_with_id" })
  );

  // Valid PENDING bKash submission succeeds
  await assertSucceeds(
    aliceDb.collection("purchases").doc("p_alice_1").set(validPurchase)
  );

  // Scoped list succeeds for buyer; unfiltered list fails for buyer
  await assertSucceeds(
    aliceDb.collection("purchases").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("purchases").get());

  // Cross-user read/update denied
  await assertFails(bobDb.collection("purchases").doc("p_alice_1").get());
  await assertFails(
    aliceDb.collection("purchases").doc("p_alice_1").update({
      status: "APPROVED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin can list all and approve
  await assertSucceeds(adminDb.collection("purchases").get());
  await assertSucceeds(
    adminDb.collection("purchases").doc("p_alice_1").update({
      status: "APPROVED",
      adminNote: "Verified bKash TrxID",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb
      .collection("purchases")
      .doc("p_future")
      .set({ ...validPurchase, createdAt: new Date(Date.now() + 60000) })
  );
});
