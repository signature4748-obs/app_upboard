const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_student_123";
const BOB_UID = "bob_student_456";
const ADMIN_UID = "admin_teacher_001";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validQuestion(idx = 1) {
  return {
    id: `q_${idx}`,
    question_hi: `प्रश्न ${idx}: ओम का नियम क्या है?`,
    question_en: `Question ${idx}: What is Ohm's law?`,
    options_hi: ["V = IR", "V = I/R", "P = IV", "F = ma"],
    options_en: ["V = IR", "V = I/R", "P = IV", "F = ma"],
    correctIndex: 0,
    explanation_hi: "V = I × R",
    explanation_en: "V = I × R",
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

test("Unauthenticated user: denied across students, quizzes, chapter_bank, ncert_chapters", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("students").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("quizzes").where("active", "==", true).get());
  await assertFails(unauthDb.collection("chapter_bank").doc("10th_science_1").get());
  await assertFails(unauthDb.collection("ncert_chapters").doc("10th_science_1").get());
  await assertFails(
    unauthDb.collection("students").doc(ALICE_UID).set({
      userId: ALICE_UID,
      studentName: "Anon",
      rollNumber: "1",
      classLevel: "10th",
      totalQuizzesTaken: 0,
      totalCorrect: 0,
      totalQuestions: 0,
      bestScore: 0,
      recentHistory: [],
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Student profile: owner create, partial update, bookmark update, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();

  const created = new Date(Date.now() - 10000);
  await assertSucceeds(
    aliceDb.collection("students").doc(ALICE_UID).set({
      userId: ALICE_UID,
      studentName: "Alice Verma",
      rollNumber: "UP10234",
      classLevel: "10th",
      totalQuizzesTaken: 0,
      totalCorrect: 0,
      totalQuestions: 0,
      bestScore: 0,
      currentStreak: 0,
      longestStreak: 0,
      lastStudyDate: "",
      recentHistory: [],
      bookmarkedChapters: [],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial profile & bookmark update mirrors StudentProfileRepository
  await assertSucceeds(
    aliceDb.collection("students").doc(ALICE_UID).update({
      bookmarkedChapters: ["10th_science_1"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // History + streak update mirrors recordCompletedQuiz
  await assertSucceeds(
    aliceDb.collection("students").doc(ALICE_UID).update({
      totalQuizzesTaken: 1,
      totalCorrect: 8,
      totalQuestions: 10,
      bestScore: 200,
      currentStreak: 1,
      longestStreak: 1,
      lastStudyDate: "2026-12-17",
      recentHistory: [
        {
          roomCode: "10TH_SCIENCE_1",
          title_hi: "रासायनिक अभिक्रियाएँ",
          title_en: "Chemical Reactions",
          subject: "Science",
          score: 200,
          correctCount: 8,
          totalQuestions: 10,
          accuracy: 80,
          playedAt: "2026-12-17T08:00:00Z",
        },
      ],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Tampered future timestamp must fail
  await assertFails(
    aliceDb.collection("students").doc(ALICE_UID).update({
      studentName: "Future Alice",
      updatedAt: new Date(Date.now() + 120_000),
    })
  );

  // Immutable createdAt mutation must fail
  await assertFails(
    aliceDb.collection("students").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Bob cannot read or overwrite Alice's student profile
  await assertFails(bobDb.collection("students").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("students").doc(ALICE_UID).update({ studentName: "Hijacked" }));
});

test("Admin security: verified allowlisted admin can create/update quizzes; spoofed unverified email rejected", async () => {
  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "akasharyan4748@gmail.com",
    email_verified: true,
  }).firestore();

  const spoofedAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: "akasharyan4748@gmail.com",
    email_verified: false,
  }).firestore();

  const studentDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();

  const created = new Date(Date.now() - 10000);
  const quizPayload = {
    roomCode: "UP10SCI01",
    classLevel: "10th",
    subject: "Science",
    chapterNumber: 1,
    title_hi: "रासायनिक अभिक्रियाएँ एवं समीकरण",
    title_en: "Chemical Reactions and Equations",
    mode: "live",
    scheduledDate: "2026-12-17",
    scheduledTime: "18:00",
    timePerQuestion: 30,
    active: true,
    questionCount: 1,
    questions: [validQuestion(1)],
    createdBy: ADMIN_UID,
    createdAt: created,
    updatedAt: created,
  };

  // Unverified spoof and student cannot create quiz rooms
  await assertFails(spoofedAdminDb.collection("quizzes").doc("UP10SCI01").set({ ...quizPayload, createdBy: "spoof_uid" }));
  await assertFails(studentDb.collection("quizzes").doc("UP10SCI01").set({ ...quizPayload, createdBy: ALICE_UID }));

  // Verified admin creates room cleanly
  await assertSucceeds(realAdminDb.collection("quizzes").doc("UP10SCI01").set(quizPayload));

  // Admin partial toggle update
  await assertSucceeds(
    realAdminDb.collection("quizzes").doc("UP10SCI01").update({
      active: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Student filtered active quiz query mirrors QuizRepository.observeActiveQuizzes
  await assertSucceeds(
    studentDb.collection("quizzes")
      .where("active", "==", true)
      .where("classLevel", "==", "10th")
      .limit(20)
      .get()
  );

  // Student unfiltered quizzes list must fail
  await assertFails(studentDb.collection("quizzes").get());

  // Student submits official leaderboard attempt
  const attemptId = `r_10234_alice_${ALICE_UID.slice(0, 12)}`;
  await assertSucceeds(
    studentDb.collection("quizzes").doc("UP10SCI01").collection("leaderboard").doc(attemptId).set({
      userId: ALICE_UID,
      studentName: "Alice Verma",
      rollNumber: "10234",
      roomCode: "UP10SCI01",
      score: 140,
      baseScore: 100,
      speedBonus: 40,
      correctCount: 1,
      totalQuestions: 1,
      accuracy: 100,
      timeTaken: 12,
      submittedAt: new Date(Date.now() - 500),
    })
  );

  // Duplicate update on attempt is denied (`allow update: if false`)
  await assertFails(
    studentDb.collection("quizzes").doc("UP10SCI01").collection("leaderboard").doc(attemptId).update({
      score: 9999,
    })
  );

  // Filtered leaderboard query mirrors QuizRepository.observeLeaderboard
  await assertSucceeds(
    studentDb.collection("quizzes").doc("UP10SCI01").collection("leaderboard")
      .where("roomCode", "==", "UP10SCI01")
      .limit(100)
      .get()
  );
});

test("Chapter bank & NCERT chapters: signed-in create + filtered meta list; admin-only update", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "signature4748@gmail.com",
    email_verified: true,
  }).firestore();

  const ts = new Date(Date.now() - 5000);
  const bankRef = aliceDb.collection("chapter_bank").doc("10th_science_1");
  const metaRef = aliceDb.collection("chapter_bank_meta").doc("10th_science_1");

  const batch = aliceDb.batch();
  batch.set(bankRef, {
    chapterKey: "10th_science_1",
    classLevel: "10th",
    subject: "Science",
    chapterNumber: 1,
    title_hi: "रासायनिक अभिक्रियाएँ",
    title_en: "Chemical Reactions",
    questionCount: 1,
    questions: [validQuestion(1)],
    createdAt: ts,
    updatedAt: ts,
  });
  batch.set(metaRef, {
    chapterKey: "10th_science_1",
    classLevel: "10th",
    subject: "Science",
    chapterNumber: 1,
    questionCount: 1,
    updatedAt: ts,
  });
  await assertSucceeds(batch.commit());

  // Filtered meta query mirrors ChapterBankRepository.observeChapterBankMeta
  await assertSucceeds(
    aliceDb.collection("chapter_bank_meta").where("classLevel", "==", "10th").limit(100).get()
  );

  // Student cannot overwrite cached bank; admin can
  await assertFails(
    aliceDb.collection("chapter_bank").doc("10th_science_1").update({
      questionCount: 2,
      questions: [validQuestion(1), validQuestion(2)],
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    adminDb.collection("chapter_bank").doc("10th_science_1").update({
      questionCount: 2,
      questions: [validQuestion(1), validQuestion(2)],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // NCERT batch create & filtered meta list
  const ncertBatch = aliceDb.batch();
  ncertBatch.set(aliceDb.collection("ncert_chapters").doc("10th_science_1"), {
    chapterKey: "10th_science_1",
    classLevel: "10th",
    subject: "Science",
    chapterNumber: 1,
    title_hi: "रासायनिक अभिक्रियाएँ",
    title_en: "Chemical Reactions",
    intextCount: 1,
    exerciseCount: 1,
    intextQuestions: [
      {
        id: "in_1",
        label_hi: "पाठ के भीतर · प्र. 1",
        label_en: "In-Text · Q1",
        question_hi: "मैग्नीशियम रिबन को जलाने से पहले साफ क्यों किया जाता है?",
        question_en: "Why should a magnesium ribbon be cleaned before burning in air?",
        answer_hi: "ऑक्साइड की परत हटाने के लिए।",
        answer_en: "To remove the protective magnesium oxide layer.",
      },
    ],
    exerciseQuestions: [
      {
        id: "ex_1",
        label_hi: "अभ्यास · प्र. 1",
        label_en: "Exercise · Q1",
        question_hi: "संतुलित रासायनिक समीकरण क्या है?",
        question_en: "What is a balanced chemical equation?",
        answer_hi: "जिसमें दोनों ओर परमाणु बराबर हों।",
        answer_en: "One with equal atoms on both sides.",
      },
    ],
    createdAt: ts,
    updatedAt: ts,
  });
  ncertBatch.set(aliceDb.collection("ncert_chapters_meta").doc("10th_science_1"), {
    chapterKey: "10th_science_1",
    classLevel: "10th",
    subject: "Science",
    chapterNumber: 1,
    intextCount: 1,
    exerciseCount: 1,
    updatedAt: ts,
  });
  await assertSucceeds(ncertBatch.commit());

  await assertSucceeds(
    aliceDb.collection("ncert_chapters_meta").where("classLevel", "==", "10th").limit(100).get()
  );
});
