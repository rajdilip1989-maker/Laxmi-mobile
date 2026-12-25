const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_shop_owner";
const BOB_UID = "bob_other_owner";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validJobPayload(uid, jobNo, overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    jobNo,
    customerName: "Rahul Sharma",
    phone: "9876543210",
    alternatePhone: "9123456780",
    company: "Vivo",
    model: "V29 Pro",
    imei1: "354918112233445",
    imei2: "",
    problem: "Display cracked, touch not working",
    condition: "Minor scratches on frame",
    workRequired: "Original AMOLED combo replacement",
    repairCharge: 400,
    partsCharge: 4500,
    advance: 1500,
    total: 4900,
    balance: 3400,
    status: "Pending",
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

test("Unauthenticated user cannot read, list, or write repair_jobs", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const jobId = "LM-261225-010000";
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/repair_jobs`).get());
  await assertFails(unauthDb.doc(`users/${ALICE_UID}/repair_jobs/${jobId}`).get());
  await assertFails(
    unauthDb.doc(`users/${ALICE_UID}/repair_jobs/${jobId}`).set(validJobPayload(ALICE_UID, jobId))
  );
});

test("Authenticated owner can create, list, partially update, and delete valid repair job", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const jobId = "LM-261225-120000";
  const created = new Date(Date.now() - 10000);
  const docRef = aliceDb.doc(`users/${ALICE_UID}/repair_jobs/${jobId}`);

  // Create
  await assertSucceeds(
    docRef.set(validJobPayload(ALICE_UID, jobId, { createdAt: created, updatedAt: created }))
  );

  // List own collection (matches Kotlin repository query)
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/repair_jobs`).get());

  // Quick status update
  await assertSucceeds(
    docRef.update({
      status: "Working",
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Full editable field update preserving createdAt, jobNo, userId
  await assertSucceeds(
    docRef.update({
      customerName: "Rahul Kumar Sharma",
      repairCharge: 500,
      partsCharge: 4500,
      advance: 2000,
      total: 5000,
      balance: 3000,
      status: "Completed",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Delete
  await assertSucceeds(docRef.delete());
});

test("Owner cannot list cross-user jobs or read/modify/delete another user's job", async () => {
  const jobId = "LM-261225-090000";
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .doc(`users/${BOB_UID}/repair_jobs/${jobId}`)
      .set(validJobPayload(BOB_UID, jobId));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection(`users/${BOB_UID}/repair_jobs`).get());
  await assertFails(aliceDb.doc(`users/${BOB_UID}/repair_jobs/${jobId}`).get());
  await assertFails(
    aliceDb.doc(`users/${BOB_UID}/repair_jobs/${jobId}`).update({
      status: "Delivered",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(aliceDb.doc(`users/${BOB_UID}/repair_jobs/${jobId}`).delete());
});

test("Schema validation blocks extra keys, invalid status, future timestamps, immutable edits, and spoofed userId", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const jobId = "LM-261225-150000";
  const docRef = aliceDb.doc(`users/${ALICE_UID}/repair_jobs/${jobId}`);

  // Spoofed userId
  await assertFails(docRef.set(validJobPayload(BOB_UID, jobId)));

  // Mismatched jobNo != docId
  await assertFails(docRef.set(validJobPayload(ALICE_UID, "LM-OTHER-123")));

  // Extra @DocumentId 'id' field rejected
  await assertFails(docRef.set(validJobPayload(ALICE_UID, jobId, { id: jobId })));

  // Invalid status enum
  await assertFails(docRef.set(validJobPayload(ALICE_UID, jobId, { status: "UNKNOWN" })));

  // Negative charge
  await assertFails(docRef.set(validJobPayload(ALICE_UID, jobId, { repairCharge: -50 })));

  // Future timestamp
  await assertFails(
    docRef.set(
      validJobPayload(ALICE_UID, jobId, {
        createdAt: new Date(Date.now() + 60000),
        updatedAt: new Date(Date.now() + 60000),
      })
    )
  );

  // Valid create, then test immutable field mutations
  const created = new Date(Date.now() - 10000);
  await assertSucceeds(
    docRef.set(validJobPayload(ALICE_UID, jobId, { createdAt: created, updatedAt: created }))
  );

  await assertFails(
    docRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    docRef.update({
      jobNo: "LM-CHANGED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    docRef.update({
      ghostField: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Empty collection list succeeds for owner", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/repair_jobs`).get());
});
