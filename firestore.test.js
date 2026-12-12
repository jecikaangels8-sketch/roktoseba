const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";
const CHARLIE_UID = "charlie_uid_789";
const DAVE_UID = "dave_uid_999";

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

function buildDonorPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    name: "রাফি আহমেদ",
    bloodGroup: "O+",
    division: "ঢাকা",
    area: "মিরপুর-১০, ওয়ার্ড-৩",
    lastDonationDate: "2026-06-15",
    availabilityStatus: "AVAILABLE",
    phonePrivacy: "PUBLIC_TO_VERIFIED",
    phone: "01711223344",
    totalDonations: 3,
    emergencyResponses: 1,
    badges: ["FIRST_DROP", "LIFE_SAVER", "RAPID_RESPONDER"],
    alertsEnabled: true,
    directoryActive: true,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function buildRequestPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    requesterName: "করিম হোসেন",
    bloodGroup: "A+",
    hospitalName: "ঢাকা মেডিকেল কলেজ হাসপাতাল",
    division: "ঢাকা",
    area: "শাহবাগ",
    bagsNeeded: 2,
    urgency: "CRITICAL",
    contactPhone: "01811223344",
    patientNote: "জরুরি অপারেশনের জন্য প্রয়োজন",
    status: "ACTIVE",
    reportCount: 0,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test("Unauthenticated users cannot read or write donors, requests, or contacts", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("donors").where("directoryActive", "==", true).get());
  await assertFails(unauthDb.collection("blood_requests").where("status", "==", "ACTIVE").get());
  await assertFails(unauthDb.collection("emergency_contacts").where("verified", "==", true).get());
  await assertFails(unauthDb.collection("donors").doc(ALICE_UID).set(buildDonorPayload(ALICE_UID)));
});

test("Donor profile creation, partial updates, privacy enforcement, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Create valid donor profile + private contact
  await assertSucceeds(
    aliceDb.collection("donors").doc(ALICE_UID).set(buildDonorPayload(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("contact").set({
      userId: ALICE_UID,
      phone: "01711223344",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field / @DocumentId 'id' injection
  await assertFails(
    bobDb.collection("donors").doc(BOB_UID).set(buildDonorPayload(BOB_UID, { id: BOB_UID }))
  );

  // Reject ON_REQUEST_ONLY privacy with non-empty public phone (PII leak guard)
  await assertFails(
    bobDb.collection("donors").doc(BOB_UID).set(
      buildDonorPayload(BOB_UID, { phonePrivacy: "ON_REQUEST_ONLY", phone: "01900000000" })
    )
  );

  // Valid ON_REQUEST_ONLY privacy with empty public phone succeeds
  await assertSucceeds(
    bobDb.collection("donors").doc(BOB_UID).set(
      buildDonorPayload(BOB_UID, { phonePrivacy: "ON_REQUEST_ONLY", phone: "" })
    )
  );

  // Partial update: Alice records donation & toggles resting status
  await assertSucceeds(
    aliceDb.collection("donors").doc(ALICE_UID).update({
      lastDonationDate: "2026-12-12",
      availabilityStatus: "RESTING",
      totalDonations: 4,
      emergencyResponses: 2,
      badges: ["FIRST_DROP", "LIFE_SAVER", "RAPID_RESPONDER"],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user isolation: Bob cannot modify Alice's donor doc or read Alice's private contact
  await assertFails(
    bobDb.collection("donors").doc(ALICE_UID).update({
      availabilityStatus: "RESTING",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("private").doc("contact").get()
  );

  // Filtered query matching Kotlin BloodRepository succeeds; unfiltered list fails
  await assertSucceeds(
    bobDb.collection("donors").where("directoryActive", "==", true).get()
  );
  await assertFails(bobDb.collection("donors").get());
});

test("Blood requests: creation, owner fulfillment, terminal state locking, and atomic spam moderation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const daveDb = testEnv.authenticatedContext(DAVE_UID).firestore();

  const reqRef = aliceDb.collection("blood_requests").doc("req_1");
  await assertSucceeds(reqRef.set(buildRequestPayload(ALICE_UID)));

  // Filtered active list & owner list queries succeed; unfiltered list fails
  await assertSucceeds(
    bobDb.collection("blood_requests").where("status", "==", "ACTIVE").get()
  );
  await assertSucceeds(
    aliceDb.collection("blood_requests").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(bobDb.collection("blood_requests").get());

  // Non-owner cannot directly mark fulfilled or hijack reportCount without report doc
  await assertFails(
    bobDb.collection("blood_requests").doc("req_1").update({
      status: "FULFILLED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    bobDb.collection("blood_requests").doc("req_1").update({
      reportCount: 1,
      status: "ACTIVE",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Atomic community moderation reports (Bob, Charlie, Dave -> 3rd report auto-hides!)
  for (const [idx, [uid, db]] of [
    [BOB_UID, bobDb],
    [CHARLIE_UID, charlieDb],
    [DAVE_UID, daveDb],
  ].entries()) {
    const batch = db.batch();
    batch.set(db.collection("blood_requests").doc("req_1").collection("reports").doc(uid), {
      reporterId: uid,
      reason: "মেয়াদোত্তীর্ণ অনুরোধ",
      createdAt: new Date(Date.now() - 500),
    });
    batch.update(db.collection("blood_requests").doc("req_1"), {
      reportCount: idx + 1,
      status: idx + 1 >= 3 ? "HIDDEN" : "ACTIVE",
      updatedAt: new Date(Date.now() - 500),
    });
    await assertSucceeds(batch.commit());
  }

  // Terminal state lock: once HIDDEN (or FULFILLED), even owner cannot reopen
  await assertFails(
    aliceDb.collection("blood_requests").doc("req_1").update({
      status: "ACTIVE",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Emergency contacts: verified queries and owner-only edits", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("emergency_contacts").doc("c_1").set({
      userId: ALICE_UID,
      name: "উত্তরা আধুনিক মেডিকেল কলেজ",
      category: "HOSPITAL",
      division: "ঢাকা",
      area: "উত্তরা সেক্টর-৯",
      phone: "01711000000",
      open24Hours: true,
      verified: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    bobDb.collection("emergency_contacts").where("verified", "==", true).get()
  );
  await assertFails(bobDb.collection("emergency_contacts").get());
  await assertFails(
    bobDb.collection("emergency_contacts").doc("c_1").update({
      phone: "01800000000",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
