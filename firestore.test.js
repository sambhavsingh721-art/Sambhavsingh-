const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_student_1";
const BOB_UID = "bob_student_2";
const ADMIN_UID = "admin_bheeshm";
const ADMIN_EMAIL = "Bheeshmsingh.06@gmail.com";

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write profiles or questions", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("questions").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("questions").doc("q_1").set({
      prompt: "Hack question",
      questionType: "MCQ",
      subject: "Math",
      chapter: "Algebra",
      gradeClass: 10,
      board: "CBSE",
      difficulty: "EASY",
      correctAnswer: "1",
      explanation: "None",
      hint: "None",
      marks: 1,
      pyq: false,
      repeated: false,
      createdBy: "anon",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Student can create & update own profile but cannot escalate role or read another student", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Alice Sharma",
      email: "alice@example.com",
      gradeClass: 10,
      board: "CBSE",
      role: "STUDENT",
      dailyGoalMinutes: 120,
      studiedMinutesToday: 0,
      totalStudyHours: 0,
      streakDays: 1,
      completedChapters: 0,
      totalChapters: 45,
      xpPoints: 0,
      weeklyChallengeDone: 0,
      weeklyChallengeTarget: 5,
      weeklyRewardClaimed: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      xpPoints: 50,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Self role escalation must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "ADMIN",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read must fail
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
});

test("Students cannot modify official questions; verified admin can publish questions", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  const qPayload = {
    prompt: "If D = b^2 - 4ac = 0, what is the nature of roots?",
    questionType: "MCQ",
    subject: "Mathematics",
    chapter: "Quadratic Equations",
    gradeClass: 10,
    board: "CBSE",
    difficulty: "MEDIUM",
    optionsCsv: "Equal real|Distinct real|Imaginary|None",
    correctAnswer: "Equal real",
    explanation: "Discriminant zero yields equal real roots.",
    hint: "Recall quadratic formula.",
    marks: 1,
    yearTag: "2024",
    pyq: true,
    repeated: true,
    createdBy: ADMIN_UID,
    createdAt: now,
    updatedAt: now,
  };

  await assertFails(aliceDb.collection("questions").doc("q_1").set({ ...qPayload, createdBy: ALICE_UID }));
  await assertSucceeds(adminDb.collection("questions").doc("q_1").set(qPayload));
  await assertSucceeds(aliceDb.collection("questions").get());
  await assertFails(aliceDb.collection("questions").doc("q_1").update({ correctAnswer: "Fake", updatedAt: new Date(Date.now() - 500) }));
});

test("Student test results are immutable after creation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("testResults").doc("res_1").set({
      userId: ALICE_UID,
      paperTitle: "CBSE Mock 1",
      subject: "Mathematics",
      totalQuestions: 10,
      attempted: 10,
      correct: 8,
      wrong: 2,
      markedForReview: 0,
      scorePercent: 80,
      timeTakenSeconds: 600,
      mode: "Smart Timer",
      createdAt: now,
    })
  );

  // Student cannot tamper with score after submission
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("testResults").doc("res_1").update({
      scorePercent: 100,
    })
  );
});

test("Unverified admin email spoof is rejected", async () => {
  const spoofDb = testEnv.authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false }).firestore();
  await assertFails(spoofDb.collection("managedUsers").get());
});

test("Students cannot spoof authorRole or spam unbatched post reports", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  const postData = {
    userId: ALICE_UID,
    authorName: "Alice",
    authorRole: "STUDENT",
    category: "DOUBT",
    subject: "Physics",
    chapter: "Optics",
    title: "Concave mirror doubt",
    body: "How does magnification change between F and P?",
    reportedCount: 0,
    createdAt: now,
    updatedAt: now,
  };

  // Spoofing ADMIN badge on create must fail
  await assertFails(aliceDb.collection("communityPosts").doc("post_spoof").set({ ...postData, authorRole: "ADMIN" }));
  await assertSucceeds(aliceDb.collection("communityPosts").doc("post_1").set(postData));

  // Direct reportedCount bump without atomic report doc must fail
  await assertFails(
    bobDb.collection("communityPosts").doc("post_1").update({
      reportedCount: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Atomic batch with deterministic report ID postId_uid succeeds
  const batch = bobDb.batch();
  batch.set(bobDb.collection("communityReports").doc(`post_1_${BOB_UID}`), {
    postId: "post_1",
    postTitle: "Concave mirror doubt",
    reporterUid: BOB_UID,
    reason: "Off topic",
    status: "OPEN",
    createdAt: new Date(Date.now() - 500),
  });
  batch.update(bobDb.collection("communityPosts").doc("post_1"), {
    reportedCount: 1,
    updatedAt: new Date(Date.now() - 500),
  });
  await assertSucceeds(batch.commit());
});

test("Daily quiz entries enforce scorePercent integrity and immutability", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);
  const id = `2026-12-19_${ALICE_UID}`;

  // Forged scorePercent must fail
  await assertFails(
    aliceDb.collection("dailyQuizEntries").doc(id).set({
      userId: ALICE_UID,
      displayName: "Alice",
      dateKey: "2026-12-19",
      score: 2,
      totalQuestions: 10,
      scorePercent: 100,
      timeTakenSeconds: 120,
      createdAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("dailyQuizEntries").doc(id).set({
      userId: ALICE_UID,
      displayName: "Alice",
      dateKey: "2026-12-19",
      score: 8,
      totalQuestions: 10,
      scorePercent: 80,
      timeTakenSeconds: 120,
      createdAt: now,
    })
  );

  // Student cannot overwrite own daily quiz score after submission
  await assertFails(
    aliceDb.collection("dailyQuizEntries").doc(id).update({
      score: 10,
      scorePercent: 100,
    })
  );
});

test("EduAsk threads, messages, and artifacts enforce strict owner isolation and schema invariants", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);
  const threadId = "thr_1";
  const msgId = "msg_u_1";
  const artId = "art_1";

  const threadRef = aliceDb.collection("users").doc(ALICE_UID).collection("eduaskThreads").doc(threadId);
  const msgRef = threadRef.collection("messages").doc(msgId);
  const artRef = threadRef.collection("artifacts").doc(artId);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("eduaskThreads").get());

  await assertSucceeds(
    threadRef.set({
      userId: ALICE_UID,
      title: "Ohm's Law Revision",
      subject: "Physics",
      chapter: "Electricity",
      language: "English",
      mode: "STANDARD",
      difficulty: "STANDARD",
      activeLeafMessageId: msgId,
      pinned: false,
      archived: false,
      messageCount: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Invalid mode rejected
  await assertFails(threadRef.update({ mode: "UNKNOWN_MODE", updatedAt: new Date(Date.now() - 500) }));

  // Bob cannot read or modify Alice's thread
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("eduaskThreads").doc(threadId).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("eduaskThreads").doc(threadId).delete());

  // Valid message creation + update
  await assertSucceeds(
    msgRef.set({
      userId: ALICE_UID,
      threadId,
      parentMessageId: null,
      branchIndex: 0,
      role: "USER",
      content: "Explain Ohm's Law with units.",
      status: "COMPLETED",
      modelId: "",
      mode: "STANDARD",
      difficulty: "STANDARD",
      language: "English",
      imageUri: null,
      citationsJson: "[]",
      toolCallsJson: "[]",
      followUpsJson: "[]",
      artifactId: null,
      inputTokens: 0,
      outputTokens: 0,
      reasoningTokens: 0,
      estimatedCostUsd: 0.0,
      latencyMs: 0,
      errorCode: null,
      errorMessage: null,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Immutable branch metadata cannot be altered
  await assertFails(msgRef.update({ branchIndex: 2, updatedAt: new Date(Date.now() - 500) }));

  // Artifact create & cross-user deny
  await assertSucceeds(
    artRef.set({
      userId: ALICE_UID,
      threadId,
      messageId: msgId,
      title: "Electricity Study Sheet",
      format: "MARKDOWN",
      version: 1,
      content: "# Ohm's Law\nV = IR",
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("eduaskThreads").doc(threadId).collection("artifacts").doc(artId).get());
});
