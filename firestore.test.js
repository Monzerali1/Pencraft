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

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("review_cards").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("writing_entries").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("child_profiles").get());
});

test("Owner can create and partially update UserProfile; shadow fields & immutable mutations fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Layla",
      ageTrack: "ADULT_PRO",
      cefrLevel: "B1",
      masteryScore: 72,
      xp: 120,
      streakDays: 3,
      dailyGoalMinutes: 15,
      parentalConsentGranted: false,
      placementCompleted: true,
      completedLessonIds: ["sp_a1_1"],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      cefrLevel: "B2",
      xp: 180,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt overwrite
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Future",
      ageTrack: "ADULT_PRO",
      cefrLevel: "A1",
      masteryScore: 0,
      xp: 0,
      streakDays: 0,
      dailyGoalMinutes: 10,
      parentalConsentGranted: false,
      placementCompleted: false,
      completedLessonIds: [],
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Cross-user isolation blocks Bob from Alice subcollections", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("review_cards").doc("card_1").set({
      userId: ALICE_UID,
      term: "accommodate",
      phoneticBreakdown: "ac + com + mo + date",
      meaningAr: "يستوعب / يوفّر سكنًا",
      exampleSentence: "The hotel can accommodate 200 guests.",
      sourceSkill: "SPELLING",
      cefrLevel: "B2",
      easeFactor: 2.5,
      intervalDays: 1,
      repetitions: 0,
      lapses: 1,
      weak: true,
      nextReviewEpochMs: Date.now(),
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("review_cards").get()
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("review_cards").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("review_cards").doc("card_1").update({
      weak: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create and update WritingEntry and ChildProfile with strict validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("writing_entries").doc("entry_1").set({
      userId: ALICE_UID,
      title: "IELTS Task 2 Practice",
      mode: "IELTS_TASK2",
      planNotes: "Thesis: Renewable energy reduces emissions.",
      draftText: "Governments should invest heavily in clean energy.",
      aiSummary: "Strong topic sentence; expand supporting evidence.",
      estimatedBand: "Band 6.5 (B2)",
      spellingScore: 92,
      grammarScore: 84,
      cohesionScore: 80,
      wordCount: 7,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("writing_entries").doc("entry_2").set({
      userId: ALICE_UID,
      title: "Literature Review",
      mode: "ACADEMIC_RESEARCH",
      planNotes: "Synthesize Smith (2023)",
      draftText: "Spaced retrieval doubles 30-day retention (Smith, 2023).",
      aiSummary: "Accurate citation and paraphrasing.",
      estimatedBand: "Band 8.0 (C1)",
      spellingScore: 98,
      grammarScore: 95,
      cohesionScore: 92,
      wordCount: 8,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("child_profiles").doc("child_1").set({
      userId: ALICE_UID,
      nickname: "Omar",
      ageYears: 6,
      stars: 12,
      masteredLetters: ["S", "A", "T"],
      sessionLimitMinutes: 10,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject out-of-range child age (10 > 9)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("child_profiles").doc("child_bad").set({
      userId: ALICE_UID,
      nickname: "TooOld",
      ageYears: 12,
      stars: 0,
      masteredLetters: [],
      sessionLimitMinutes: 10,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject `@DocumentId` `id` field injection
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("writing_entries").doc("entry_bad").set({
      id: "entry_bad",
      userId: ALICE_UID,
      title: "Bad",
      mode: "JOURNAL",
      planNotes: "",
      draftText: "Hello",
      aiSummary: "",
      estimatedBand: "",
      spellingScore: 80,
      grammarScore: 80,
      cohesionScore: 80,
      wordCount: 1,
      createdAt: now,
      updatedAt: now,
    })
  );
});
