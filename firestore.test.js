const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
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

test("Unauthenticated user: denied read/write across all user subcollections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection(`users/${ALICE_UID}/operation_logs`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/firmware_verifications`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/diagnostic_sessions`).get());

  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/operation_logs`).doc("log_1").set({
      userId: ALICE_UID,
      category: "DEVICE_SCAN",
      title: "Unauthorized",
      details: "Test",
      status: "SUCCESS",
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Authenticated owner: valid operation_logs create, list, update, and reject shadow fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/operation_logs`).doc("log_1").set({
      userId: ALICE_UID,
      category: "DEVICE_SCAN",
      title: "Scan appareil complet",
      details: "Android 15 • Batterie 92%",
      status: "SUCCESS",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/operation_logs`).orderBy("createdAt", "desc").get()
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/operation_logs`).doc("log_1").update({
      title: "Scan appareil mis à jour",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/operation_logs`).doc("log_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject @DocumentId `id` injection or ghost fields
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/operation_logs`).doc("log_2").set({
      id: "log_2",
      userId: ALICE_UID,
      category: "DEVICE_SCAN",
      title: "Ghost ID",
      details: "Test",
      status: "SUCCESS",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future tampered timestamp
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/operation_logs`).doc("log_3").set({
      userId: ALICE_UID,
      category: "DEVICE_SCAN",
      title: "Future time",
      details: "Test",
      status: "SUCCESS",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: created,
    })
  );
});

test("Authenticated owner: firmware_verifications with optional expectedSha256 omitted or valid", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const validSha = "a".repeat(64);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/firmware_verifications`).doc("fw_1").set({
      userId: ALICE_UID,
      fileName: "firmware_official.zip",
      fileSizeBytes: 1048576,
      sha256Hash: validSha,
      matchResult: "UNCHECKED",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/firmware_verifications`).doc("fw_1").update({
      expectedSha256: validSha,
      matchResult: "MATCH",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Authenticated owner: diagnostic_sessions bounds and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/diagnostic_sessions`).doc("diag_1").set({
      userId: ALICE_UID,
      profileName: "Samsung",
      passedCount: 3,
      totalCount: 4,
      summary: "3/4 points de contrôle validés",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject passedCount > totalCount
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/diagnostic_sessions`).doc("diag_invalid").set({
      userId: ALICE_UID,
      profileName: "Samsung",
      passedCount: 5,
      totalCount: 4,
      summary: "Invalid",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cross-user read & write denial
  await assertFails(bobDb.collection(`users/${ALICE_UID}/diagnostic_sessions`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/diagnostic_sessions`).doc("diag_1").get());
  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/diagnostic_sessions`).doc("diag_1").update({
      summary: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
