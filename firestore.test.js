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

function buildSavedTimetableCreatePayload(userId, now) {
  return {
    userId,
    title: "NECTA Mock O-Level & A-Level (Ago 2026)",
    examScopeName: "BOTH",
    oLevelTypeCode: "CSEE",
    startDateIso: "2026-08-10",
    endDateIso: "2026-08-21",
    workingDaysCount: 10,
    totalScheduledPapers: 24,
    compressedMode: false,
    clientCreatedAtMillis: 1765874271000,
    payload: {
      totalSlotsCount: 20,
      days: [
        {
          dayIndex: 0,
          date: { year: 2026, month: 8, day: 10 },
          morningExams: [],
          afternoonExams: [],
          advanceInstructionsDue: [],
        },
      ],
      skippedDays: [],
      warnings: [],
      unscheduledPapers: [],
    },
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated user: denied read and write across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Hacker",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("saved_timetables").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("saved_timetables")
      .doc("tt_1")
      .set(buildSavedTimetableCreatePayload(ALICE_UID, past))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("configs").doc("necta_profile").get()
  );
});

test("UserProfile: owner can create, read, and update; cross-user and ghost fields denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Mwl. Alice",
      email: "alice@school.tz",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Mwl. Alice Updated",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read/write denied (PII isolation)
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Ghost field & immutable createdAt tampering denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("SavedTimetable: valid Kotlin-aligned create, list, update, delete succeed; invalid payloads and cross-user fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Empty subcollection list must succeed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_timetables").get()
  );

  const validPayload = buildSavedTimetableCreatePayload(ALICE_UID, created);
  const aliceDocRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("saved_timetables")
    .doc("tt_abc-123");

  await assertSucceeds(aliceDocRef.set(validPayload));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_timetables").get()
  );

  // Partial update preserving createdAt & userId succeeds
  await assertSucceeds(
    aliceDocRef.update({
      title: "NECTA Mock Updated",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject @DocumentId 'id' field in write payload
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("saved_timetables")
      .doc("tt_with_id")
      .set({
        id: "tt_with_id",
        ...validPayload,
      })
  );

  // Reject future timestamp (> request.time)
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("saved_timetables")
      .doc("tt_future")
      .set(buildSavedTimetableCreatePayload(ALICE_UID, new Date(Date.now() + 60000)))
  );

  // Reject invalid examScopeName enum
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("saved_timetables")
      .doc("tt_bad_scope")
      .set({
        ...validPayload,
        examScopeName: "PRIMARY_ONLY",
      })
  );

  // Cross-user access denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("saved_timetables").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("saved_timetables")
      .doc("tt_abc-123")
      .delete()
  );

  // Owner delete succeeds
  await assertSucceeds(aliceDocRef.delete());
});

test("UserConfig: necta_profile and school_timetable create/update succeed; unknown configId & cross-user fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  const nectaRef = aliceDb.collection("users").doc(ALICE_UID).collection("configs").doc("necta_profile");
  await assertSucceeds(
    nectaRef.set({
      userId: ALICE_UID,
      configType: "NECTA_PROFILE",
      inputData: {
        title: "NECTA Mock",
        oLevelCoreCandidates: 120,
      },
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    nectaRef.update({
      inputData: {
        title: "NECTA Mock v2",
        oLevelCoreCandidates: 140,
      },
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  const schoolRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("configs")
    .doc("school_timetable");

  await assertSucceeds(
    schoolRef.set({
      userId: ALICE_UID,
      configType: "SCHOOL_TIMETABLE",
      inputData: { title: "Ratiba Kuu" },
      generatedData: { totalPlacedPeriods: 40 },
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject invalid configId
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("configs").doc("arbitrary_doc").set({
      userId: ALICE_UID,
      configType: "NECTA_PROFILE",
      inputData: {},
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject cross-user read
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("configs").doc("necta_profile").get()
  );
});
