const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");
const process = require("node:process");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_1";
const OWNER_EMAIL = "01152574820h@gmail.com";
const STUDENT_UID = "student_1";
const OTHER_UID = "student_2";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function ownerDb() {
  return testEnv.authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true }).firestore();
}
function unverifiedOwnerDb() {
  return testEnv.authenticatedContext("spoof_1", { email: OWNER_EMAIL, email_verified: false }).firestore();
}
function studentDb(uid = STUDENT_UID) {
  return testEnv.authenticatedContext(uid, { email: `${uid}@example.com`, email_verified: true }).firestore();
}
function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(STUDENT_UID).get());
  await assertFails(db.collection("lessons").where("visibility", "==", "PUBLISHED").get());
  await assertFails(db.collection("subscription_codes").doc("QM-1234").get());
  await assertFails(db.collection("announcements").where("visibility", "==", "PUBLIC").get());
});

test("Spoofed unverified owner email is denied admin actions", async () => {
  const db = unverifiedOwnerDb();
  const now = pastDate();
  await assertFails(
    db.collection("subscription_codes").doc("QM-SPOOF1").set({
      code: "QM-SPOOF1",
      planTier: "MONTHLY",
      durationDays: 30,
      subjectScope: "ALL",
      gradeScope: "ALL",
      status: "ACTIVE",
      batchName: "Spoof",
      createdByUid: "spoof_1",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(db.collection("subscription_codes").get());
});

test("Student creates own profile with FREE/STUDENT only, cannot self-elevate or read others", async () => {
  const sDb = studentDb(STUDENT_UID);
  const oDb = studentDb(OTHER_UID);
  const now = pastDate();

  await assertSucceeds(
    sDb.collection("users").doc(STUDENT_UID).set({
      userId: STUDENT_UID,
      displayName: "أحمد محمد",
      grade: "THIRD",
      track: "SCIENCE",
      school: "الثانوية الجديدة",
      role: "STUDENT",
      planTier: "FREE",
      accountStatus: "ACTIVE",
      xp: 0,
      streakDays: 1,
      lessonsCompleted: 0,
      examsTaken: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user PII read blocked
  await assertFails(oDb.collection("users").doc(STUDENT_UID).get());
  await assertFails(oDb.collection("users").get());

  // Self role escalation blocked
  await assertFails(
    sDb.collection("users").doc(STUDENT_UID).update({
      role: "ADMIN",
      updatedAt: pastDate(1000),
    })
  );

  // Self plan escalation without code blocked
  await assertFails(
    sDb.collection("users").doc(STUDENT_UID).update({
      planTier: "YEARLY",
      updatedAt: pastDate(1000),
    })
  );

  // Safe progress update allowed
  await assertSucceeds(
    sDb.collection("users").doc(STUDENT_UID).update({
      xp: 120,
      lessonsCompleted: 2,
      updatedAt: pastDate(1000),
    })
  );

  // Shadow/extra field rejected
  await assertFails(
    sDb.collection("users").doc(STUDENT_UID).update({
      isVerified: true,
      updatedAt: pastDate(500),
    })
  );
});

test("Owner generates code and student atomically redeems it in a batch", async () => {
  const admin = ownerDb();
  const sDb = studentDb(STUDENT_UID);
  const now = pastDate(10000);

  await assertSucceeds(
    admin.collection("subscription_codes").doc("QM-GOLD-99").set({
      code: "QM-GOLD-99",
      planTier: "TERM",
      durationDays: 120,
      subjectScope: "ALL",
      gradeScope: "THIRD",
      status: "ACTIVE",
      batchName: "دفعة يناير",
      createdByUid: OWNER_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Student cannot list all codes
  await assertFails(sDb.collection("subscription_codes").get());
  // Owner can list all codes
  await assertSucceeds(admin.collection("subscription_codes").get());
  // Student can read the exact code
  await assertSucceeds(sDb.collection("subscription_codes").doc("QM-GOLD-99").get());

  await assertSucceeds(
    sDb.collection("users").doc(STUDENT_UID).set({
      userId: STUDENT_UID,
      displayName: "مريم علي",
      grade: "THIRD",
      track: "SCIENCE",
      role: "STUDENT",
      planTier: "FREE",
      accountStatus: "ACTIVE",
      xp: 0,
      streakDays: 1,
      lessonsCompleted: 0,
      examsTaken: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Atomic batch redemption
  const batch = sDb.batch();
  const redeemTime = pastDate(1000);
  batch.update(sDb.collection("subscription_codes").doc("QM-GOLD-99"), {
    status: "USED",
    usedByUid: STUDENT_UID,
    usedByName: "مريم علي",
    usedAt: redeemTime,
    updatedAt: redeemTime,
  });
  batch.update(sDb.collection("users").doc(STUDENT_UID), {
    planTier: "TERM",
    lastRedeemedCode: "QM-GOLD-99",
    updatedAt: redeemTime,
  });
  await assertSucceeds(batch.commit());

  // Re-using an already USED code fails
  const otherDb = studentDb(OTHER_UID);
  const batch2 = otherDb.batch();
  batch2.update(otherDb.collection("subscription_codes").doc("QM-GOLD-99"), {
    status: "USED",
    usedByUid: OTHER_UID,
    usedByName: "سارق",
    usedAt: pastDate(500),
    updatedAt: pastDate(500),
  });
  await assertFails(batch2.commit());
});

test("Lessons, Exams, Communities & Broadcast Channels access control", async () => {
  const admin = ownerDb();
  const sDb = studentDb(STUDENT_UID);
  const now = pastDate(10000);

  await assertSucceeds(
    admin.collection("lessons").doc("les_1").set({
      title: "قانون أوم للدائرة المغلقة",
      subject: "الفيزياء",
      unitName: "الكهربية",
      teacherName: "أ. كريم حسن",
      grade: "THIRD",
      track: "SCIENCE",
      durationMinutes: 42,
      accessLevel: "FREE",
      visibility: "PUBLISHED",
      orderIndex: 1,
      createdByUid: OWNER_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Student filtered query succeeds; unfiltered query fails
  await assertSucceeds(sDb.collection("lessons").where("visibility", "==", "PUBLISHED").get());
  await assertFails(sDb.collection("lessons").get());
  // Student cannot create or delete lessons
  await assertFails(sDb.collection("lessons").doc("les_hack").set({ title: "Hack" }));

  // Create GROUP and CHANNEL
  await assertSucceeds(
    admin.collection("communities").doc("grp_phys").set({
      name: "مجموعة الفيزياء تالتة ثانوي",
      description: "مناقشات وحل مسائل",
      communityType: "GROUP",
      grade: "THIRD",
      subject: "الفيزياء",
      accessLevel: "FREE",
      visibility: "PUBLIC",
      memberCount: 1,
      createdByUid: OWNER_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    admin.collection("communities").doc("ch_news").set({
      name: "قناة أخبار القمة",
      description: "إعلانات المالك فقط",
      communityType: "CHANNEL",
      grade: "ALL",
      subject: "عام",
      accessLevel: "FREE",
      visibility: "PUBLIC",
      memberCount: 1,
      createdByUid: OWNER_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Student can post in GROUP
  await assertSucceeds(
    sDb.collection("communities").doc("grp_phys").collection("messages").doc("msg_1").set({
      communityId: "grp_phys",
      communityType: "GROUP",
      communityVisibility: "PUBLIC",
      authorUid: STUDENT_UID,
      authorName: "أحمد",
      authorRole: "STUDENT",
      body: "ممكن شرح سؤال المقاومات؟",
      createdAt: pastDate(1000),
    })
  );

  // Student CANNOT post in broadcast CHANNEL
  await assertFails(
    sDb.collection("communities").doc("ch_news").collection("messages").doc("msg_2").set({
      communityId: "ch_news",
      communityType: "CHANNEL",
      communityVisibility: "PUBLIC",
      authorUid: STUDENT_UID,
      authorName: "أحمد",
      authorRole: "STUDENT",
      body: "محاولة نشر في قناة",
      createdAt: pastDate(1000),
    })
  );

  // Owner CAN post in broadcast CHANNEL
  await assertSucceeds(
    admin.collection("communities").doc("ch_news").collection("messages").doc("msg_3").set({
      communityId: "ch_news",
      communityType: "CHANNEL",
      communityVisibility: "PUBLIC",
      authorUid: OWNER_UID,
      authorName: "مالك القمة",
      authorRole: "ADMIN",
      body: "بث مباشر مراجعة الفيزياء الساعة 8 مساءً",
      createdAt: pastDate(1000),
    })
  );

  // Filtered message query succeeds
  await assertSucceeds(
    sDb.collection("communities").doc("ch_news").collection("messages").where("communityVisibility", "==", "PUBLIC").get()
  );
});

test("Student attempts and study tasks are strictly owner-scoped", async () => {
  const sDb = studentDb(STUDENT_UID);
  const oDb = studentDb(OTHER_UID);
  const now = pastDate(2000);

  await assertSucceeds(
    sDb.collection("users").doc(STUDENT_UID).collection("attempts").doc("att_1").set({
      examId: "ex_1",
      examTitle: "اختبار الفصل الأول",
      subject: "الفيزياء",
      score: 9,
      totalQuestions: 10,
      percent: 90,
      passed: true,
      createdAt: now,
    })
  );
  await assertSucceeds(sDb.collection("users").doc(STUDENT_UID).collection("attempts").get());
  await assertFails(oDb.collection("users").doc(STUDENT_UID).collection("attempts").get());

  await assertSucceeds(
    sDb.collection("users").doc(STUDENT_UID).collection("study_tasks").doc("task_1").set({
      title: "مراجعة الفصل الثاني",
      subject: "الكيمياء",
      dueLabel: "اليوم 7:00 م",
      priority: "HIGH",
      completed: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    sDb.collection("users").doc(STUDENT_UID).collection("study_tasks").doc("task_1").update({
      completed: true,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(oDb.collection("users").doc(STUDENT_UID).collection("study_tasks").get());
});

test("Library, Shorts, Competitions, Rankings, Ask Teacher & Support access control", async () => {
  const admin = ownerDb();
  const sDb = studentDb(STUDENT_UID);
  const oDb = studentDb(OTHER_UID);
  const now = pastDate(5000);

  await assertSucceeds(
    admin.collection("library_items").doc("lib_1").set({
      title: "ملخص قوانين الفيزياء",
      subject: "الفيزياء",
      grade: "THIRD",
      teacherName: "أ. كريم حسن",
      description: "ملخص شامل للفصل الأول",
      pagesCount: 24,
      accessLevel: "FREE",
      visibility: "PUBLISHED",
      createdByUid: OWNER_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(sDb.collection("library_items").where("visibility", "==", "PUBLISHED").get());
  await assertFails(sDb.collection("library_items").get());

  await assertSucceeds(
    admin.collection("shorts").doc("sh_1").set({
      title: "حيلة سريعة في قانون أوم",
      subject: "الفيزياء",
      grade: "THIRD",
      teacherName: "أ. كريم حسن",
      durationSec: 45,
      keyTakeaway: "تذكر دائماً أن القدرة تزداد طردياً مع مربع التيار",
      likesCount: 10,
      visibility: "PUBLISHED",
      createdByUid: OWNER_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(sDb.collection("shorts").doc("sh_1").update({ likesCount: 11, updatedAt: pastDate(500) }));

  await assertSucceeds(
    admin.collection("competitions").doc("comp_1").set({
      title: "تحدي الفيزياء الأسبوعي",
      subject: "الفيزياء",
      grade: "THIRD",
      track: "SCIENCE",
      durationMinutes: 5,
      prizeBadge: "وسام بطل الفيزياء",
      status: "ACTIVE",
      participantCount: 1,
      questionCount: 1,
      questions: [{ text: "سؤال", options: ["أ", "ب"], correctIndex: 0, explanation: "شرح" }],
      visibility: "PUBLISHED",
      createdByUid: OWNER_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    sDb.collection("competitions").doc("comp_1").collection("rankings").doc(STUDENT_UID).set({
      competitionId: "comp_1",
      userId: STUDENT_UID,
      displayName: "سارة",
      grade: "THIRD",
      score: 1,
      totalQuestions: 1,
      percent: 100,
      timeTakenSec: 18,
      pointsEarned: 150,
      visibility: "PUBLIC",
      updatedAt: now,
    })
  );
  await assertFails(
    oDb.collection("competitions").doc("comp_1").collection("rankings").doc(STUDENT_UID).update({
      pointsEarned: 9999,
      updatedAt: pastDate(500),
    })
  );

  // Ask Teacher isolation
  await assertSucceeds(
    sDb.collection("teacher_questions").doc("tq_1").set({
      userId: STUDENT_UID,
      studentName: "سارة",
      subject: "الكيمياء",
      grade: "THIRD",
      questionText: "لماذا الحديد يمتلك حالات تأكسد متعددة؟",
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(oDb.collection("teacher_questions").doc("tq_1").get());
  await assertSucceeds(
    admin.collection("teacher_questions").doc("tq_1").update({
      answerText: "لتقارب طاقتي 4s و 3d",
      answeredByName: "أ. منى",
      status: "ANSWERED",
      updatedAt: pastDate(500),
    })
  );

  // Support ticket isolation
  await assertSucceeds(
    sDb.collection("support_tickets").doc("tk_1").set({
      userId: STUDENT_UID,
      studentName: "سارة",
      category: "TECHNICAL",
      subject: "استفسار عن الكود",
      message: "أحتاج مساعدة في تفعيل كود الترم",
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(oDb.collection("support_tickets").doc("tk_1").get());
  await assertSucceeds(
    admin.collection("support_tickets").doc("tk_1").update({
      adminReply: "تم التحقق وتفعيل الحساب",
      status: "RESOLVED",
      updatedAt: pastDate(500),
    })
  );
});

test("Reels accessLevel, cloud comments & creator short_submissions zero-trust rules", async () => {
  const admin = ownerDb();
  const sDb = studentDb(STUDENT_UID);
  const oDb = studentDb(OTHER_UID);
  const unauth = testEnv.unauthenticatedContext().firestore();
  const now = pastDate(5000);

  // Admin creates VIP reel
  await assertSucceeds(
    admin.collection("shorts").doc("reel_vip_1").set({
      title: "ملخص التفاضل في دقيقة",
      subject: "الرياضيات",
      grade: "THIRD",
      teacherName: "أ. أحمد علي",
      durationSec: 60,
      keyTakeaway: "مشتقة حاصل الضرب = الأولى في مشتقة الثانية + الثانية في مشتقة الأولى",
      likesCount: 5,
      accessLevel: "PRO",
      visibility: "PUBLISHED",
      createdByUid: OWNER_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Student CANNOT change accessLevel (VIP flag)
  await assertFails(
    sDb.collection("shorts").doc("reel_vip_1").update({
      accessLevel: "FREE",
      updatedAt: pastDate(500),
    })
  );

  // Admin CAN toggle accessLevel
  await assertSucceeds(
    admin.collection("shorts").doc("reel_vip_1").update({
      accessLevel: "FREE",
      updatedAt: pastDate(500),
    })
  );

  // Student posts public comment on reel
  await assertSucceeds(
    sDb.collection("shorts").doc("reel_vip_1").collection("comments").doc("cm_1").set({
      shortId: "reel_vip_1",
      authorUid: STUDENT_UID,
      authorName: "أحمد",
      authorRole: "STUDENT",
      body: "شرح ممتاز جداً!",
      visibility: "PUBLIC",
      createdAt: pastDate(1000),
    })
  );

  // Unauth cannot read reel comments
  await assertFails(unauth.collection("shorts").doc("reel_vip_1").collection("comments").where("visibility", "==", "PUBLIC").get());
  // Signed-in filtered query succeeds
  await assertSucceeds(sDb.collection("shorts").doc("reel_vip_1").collection("comments").where("visibility", "==", "PUBLIC").get());
  // Other student cannot spoof ADMIN role in comment
  await assertFails(
    oDb.collection("shorts").doc("reel_vip_1").collection("comments").doc("cm_hack").set({
      shortId: "reel_vip_1",
      authorUid: OTHER_UID,
      authorName: "مخترق",
      authorRole: "ADMIN",
      body: "إعلان وهمي",
      visibility: "PUBLIC",
      createdAt: pastDate(1000),
    })
  );
  // Other student cannot delete Alice's comment; author can
  await assertFails(oDb.collection("shorts").doc("reel_vip_1").collection("comments").doc("cm_1").delete());
  await assertSucceeds(sDb.collection("shorts").doc("reel_vip_1").collection("comments").doc("cm_1").delete());

  // Creator short submission flow
  await assertSucceeds(
    sDb.collection("short_submissions").doc("sub_1").set({
      creatorUid: STUDENT_UID,
      creatorName: "يوسف كريم",
      creatorUsername: "youssef_k",
      title: "قاعدة لوشاتيليه في 45 ثانية",
      subject: "الكيمياء",
      grade: "THIRD",
      durationSec: 45,
      keyTakeaway: "النظام يعكس أي تغيير يطرأ عليه من حرارة أو ضغط أو تركيز",
      videoUrl: "https://example.com/clip.mp4",
      bioNote: "طالب ثالثة ثانوي",
      status: "PENDING",
      vipOnly: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Student CANNOT self-approve or mark vipOnly on create
  await assertFails(
    sDb.collection("short_submissions").doc("sub_hack").set({
      creatorUid: STUDENT_UID,
      creatorName: "يوسف",
      creatorUsername: "youssef_k",
      title: "محاولة اعتماد ذاتي",
      subject: "الكيمياء",
      grade: "THIRD",
      durationSec: 45,
      keyTakeaway: "خلاصة اختبار",
      status: "APPROVED",
      vipOnly: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user read & unfiltered list blocked for students
  await assertFails(oDb.collection("short_submissions").doc("sub_1").get());
  await assertFails(oDb.collection("short_submissions").get());
  // Creator filtered own list allowed
  await assertSucceeds(sDb.collection("short_submissions").where("creatorUid", "==", STUDENT_UID).get());
  // Student cannot update status to APPROVED
  await assertFails(
    sDb.collection("short_submissions").doc("sub_1").update({
      status: "APPROVED",
      updatedAt: pastDate(500),
    })
  );

  // Owner can list all & approve with vipOnly + ownerNote
  await assertSucceeds(admin.collection("short_submissions").get());
  await assertSucceeds(
    admin.collection("short_submissions").doc("sub_1").update({
      status: "APPROVED",
      vipOnly: true,
      ownerNote: "ممتاز، تم النشر كريل VIP",
      updatedAt: pastDate(500),
    })
  );

  // Shadow extra field blocked
  await assertFails(
    admin.collection("short_submissions").doc("sub_1").update({
      status: "APPROVED",
      ghostField: true,
      updatedAt: pastDate(300),
    })
  );

  // Creator cannot delete once APPROVED; owner can delete
  await assertFails(sDb.collection("short_submissions").doc("sub_1").delete());
  await assertSucceeds(admin.collection("short_submissions").doc("sub_1").delete());
});

test("Real community membership (0->1->0), Egypt loc_* school groups & message reactions", async () => {
  const sDb = studentDb(STUDENT_UID);
  const oDb = studentDb(OTHER_UID);
  const now = pastDate(5000);
  const schoolId = "loc_school_beni_suef_a1b2c3_d4e5f6a7";

  // Student CANNOT create a school group with fake non-zero memberCount
  await assertFails(
    sDb.collection("communities").doc(schoolId).set({
      name: "جروب مدرسة الواسطى الثانوية بنين",
      description: "تجمع طلاب مركز الواسطى بمحافظة بني سويف",
      communityType: "GROUP",
      grade: "ALL",
      subject: "مدرستي",
      accessLevel: "FREE",
      visibility: "PUBLIC",
      memberCount: 48,
      createdByUid: STUDENT_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Student CAN create deterministic Egypt school group with honest memberCount = 0
  await assertSucceeds(
    sDb.collection("communities").doc(schoolId).set({
      name: "جروب مدرسة الواسطى الثانوية بنين",
      description: "تجمع طلاب مركز الواسطى بمحافظة بني سويف",
      communityType: "GROUP",
      grade: "ALL",
      subject: "مدرستي",
      accessLevel: "FREE",
      visibility: "PUBLIC",
      memberCount: 0,
      createdByUid: STUDENT_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Fake direct memberCount inflation without member doc MUST FAIL
  await assertFails(
    sDb.collection("communities").doc(schoolId).update({
      memberCount: 999,
      updatedAt: pastDate(1000),
    })
  );

  // Atomic join: memberCount 0 -> 1 WITH /members/{uid} doc succeeds!
  const joinBatch = sDb.batch();
  const joinTs = pastDate(1000);
  joinBatch.set(sDb.collection("communities").doc(schoolId).collection("members").doc(STUDENT_UID), {
    communityId: schoolId,
    userId: STUDENT_UID,
    displayName: "أحمد",
    joinedAt: joinTs,
  });
  joinBatch.update(sDb.collection("communities").doc(schoolId), {
    memberCount: 1,
    updatedAt: joinTs,
  });
  await assertSucceeds(joinBatch.commit());

  // Second student joins: 1 -> 2 succeeds!
  const joinBatch2 = oDb.batch();
  const joinTs2 = pastDate(800);
  joinBatch2.set(oDb.collection("communities").doc(schoolId).collection("members").doc(OTHER_UID), {
    communityId: schoolId,
    userId: OTHER_UID,
    displayName: "سارة",
    joinedAt: joinTs2,
  });
  joinBatch2.update(oDb.collection("communities").doc(schoolId), {
    memberCount: 2,
    updatedAt: joinTs2,
  });
  await assertSucceeds(joinBatch2.commit());

  // Double-join by already-joined student MUST FAIL (prevents fake inflation)
  const doubleJoin = sDb.batch();
  doubleJoin.set(sDb.collection("communities").doc(schoolId).collection("members").doc(STUDENT_UID), {
    communityId: schoolId,
    userId: STUDENT_UID,
    displayName: "أحمد",
    joinedAt: pastDate(600),
  });
  doubleJoin.update(sDb.collection("communities").doc(schoolId), {
    memberCount: 3,
    updatedAt: pastDate(600),
  });
  await assertFails(doubleJoin.commit());

  // Atomic leave: 2 -> 1 WITH deleting own member doc succeeds!
  const leaveBatch = sDb.batch();
  leaveBatch.delete(sDb.collection("communities").doc(schoolId).collection("members").doc(STUDENT_UID));
  leaveBatch.update(sDb.collection("communities").doc(schoolId), {
    memberCount: 1,
    updatedAt: pastDate(400),
  });
  await assertSucceeds(leaveBatch.commit());

  // Post message & react with allowed emoji
  const msgRef = sDb.collection("communities").doc(schoolId).collection("messages").doc("m_1");
  await assertSucceeds(
    msgRef.set({
      communityId: schoolId,
      communityType: "GROUP",
      communityVisibility: "PUBLIC",
      authorUid: STUDENT_UID,
      authorName: "أحمد",
      authorRole: "STUDENT",
      body: "أهلاً يا دفعة الواسطى!",
      createdAt: pastDate(300),
    })
  );

  const oMsgRef = oDb.collection("communities").doc(schoolId).collection("messages").doc("m_1");

  // Spoofing another user's reaction MUST FAIL
  await assertFails(
    msgRef.collection("reactions").doc(OTHER_UID).set({
      userId: OTHER_UID,
      emoji: "🔥",
      updatedAt: pastDate(200),
    })
  );

  // Real user reacting on their own doc succeeds
  await assertSucceeds(
    oMsgRef.collection("reactions").doc(OTHER_UID).set({
      userId: OTHER_UID,
      emoji: "🔥",
      updatedAt: pastDate(200),
    })
  );

  // Invalid emoji rejected
  await assertFails(
    msgRef.collection("reactions").doc(STUDENT_UID).set({
      userId: STUDENT_UID,
      emoji: "SPAM",
      updatedAt: pastDate(200),
    })
  );

  // Other user CANNOT delete student's reaction; owner of reaction can
  await assertFails(msgRef.collection("reactions").doc(OTHER_UID).delete());
  await assertSucceeds(oMsgRef.collection("reactions").doc(OTHER_UID).delete());
  await assertSucceeds(msgRef.delete());
});

test("Upgraded Shorts fields, short_reports, and approved_sources rules", async () => {
  const admin = ownerDb();
  const sDb = studentDb(STUDENT_UID);
  const oDb = studentDb(OTHER_UID);
  const now = pastDate(5000);

  // Admin creates short with new optional fields (track, bacTrack, lessonId, sourceType, orderIndex)
  await assertSucceeds(
    admin.collection("shorts").doc("sh_upgraded").set({
      title: "مشتقة الدالة المركبة",
      subject: "الرياضيات",
      grade: "THIRD",
      teacherName: "أ. كريم",
      durationSec: 55,
      keyTakeaway: "مشتقة الخارج في مشتقة الداخل",
      youtubeUrl: "https://www.youtube.com/shorts/abcDEF12345",
      description: "تطبيق سريع على قاعدة السلسلة",
      track: "MATH",
      bacTrack: "ENGINEERING_CS",
      lessonId: "les_1",
      sourceType: "YOUTUBE",
      orderIndex: 1,
      sourceChannel: "قناة القمة",
      likesCount: 0,
      accessLevel: "FREE",
      visibility: "PUBLISHED",
      createdByUid: OWNER_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Student submits report for short
  await assertSucceeds(
    sDb.collection("short_reports").doc("rep_1").set({
      shortId: "sh_upgraded",
      shortTitle: "مشتقة الدالة المركبة",
      reporterUid: STUDENT_UID,
      reporterName: "أحمد",
      reason: "WRONG_SUBJECT",
      details: "المقطع مخصص لثانية ثانوي وليس ثالثة",
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Other student cannot read or modify another student's report
  await assertFails(oDb.collection("short_reports").doc("rep_1").get());
  await assertFails(sDb.collection("short_reports").doc("rep_1").update({ status: "REVIEWED", updatedAt: pastDate(500) }));

  // Admin CAN review report
  await assertSucceeds(
    admin.collection("short_reports").doc("rep_1").update({
      status: "REVIEWED",
      adminNote: "تمت المراجعة والتعديل",
      updatedAt: pastDate(500),
    })
  );

  // Student CANNOT create approved source; Admin CAN
  await assertFails(
    sDb.collection("approved_sources").doc("src_1").set({
      name: "قناة مخترقة",
      platform: "YOUTUBE",
      channelUrl: "https://www.youtube.com/@hack",
      subject: "الفيزياء",
      grade: "THIRD",
      enabled: true,
      createdByUid: STUDENT_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    admin.collection("approved_sources").doc("src_1").set({
      name: "قناة الفيزياء المعتمدة",
      platform: "YOUTUBE",
      channelUrl: "https://www.youtube.com/@alqimmaphysics",
      subject: "الفيزياء",
      grade: "THIRD",
      enabled: true,
      createdByUid: OWNER_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  // Signed-in student can read enabled approved source
  await assertSucceeds(sDb.collection("approved_sources").doc("src_1").get());
});

test("Admin audit logs are admin-only and strictly immutable", async () => {
  const admin = ownerDb();
  const sDb = studentDb(STUDENT_UID);
  const now = pastDate(5000);

  await assertFails(
    sDb.collection("admin_audit_logs").doc("log_1").set({
      actorUid: STUDENT_UID,
      actorName: "طالب",
      action: "CREATE_LESSON",
      targetType: "LESSON",
      targetId: "l1",
      summary: "محاولة تزوير سجل إداري",
      createdAt: now,
    })
  );

  await assertSucceeds(
    admin.collection("admin_audit_logs").doc("log_1").set({
      actorUid: OWNER_UID,
      actorName: "المالك",
      action: "CREATE_LESSON",
      targetType: "LESSON",
      targetId: "l1",
      summary: "إضافة درس فيزياء للصف الثالث",
      createdAt: now,
    })
  );

  await assertFails(sDb.collection("admin_audit_logs").doc("log_1").get());
  await assertSucceeds(admin.collection("admin_audit_logs").doc("log_1").get());
  await assertFails(admin.collection("admin_audit_logs").doc("log_1").update({ summary: "تعديل مرفوض" }));
  await assertFails(admin.collection("admin_audit_logs").doc("log_1").delete());
});

test("AI Agent sessions and tasks are strictly owner-isolated; AI usage logs are immutable and admin-readable", async () => {
  const admin = ownerDb();
  const sDb = studentDb(STUDENT_UID);
  const oDb = studentDb(OTHER_UID);
  const now = pastDate(5000);

  // Student saves own AI session
  await assertSucceeds(
    sDb.collection("users").doc(STUDENT_UID).collection("ai_sessions").doc("sess_1").set({
      userId: STUDENT_UID,
      title: "مراجعة قانون أوم",
      mode: "AGENT",
      grade: "THIRD",
      messageCount: 2,
      messagesJson: "[]",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Neither other student nor admin can read student's private AI session
  await assertFails(oDb.collection("users").doc(STUDENT_UID).collection("ai_sessions").doc("sess_1").get());
  await assertFails(admin.collection("users").doc(STUDENT_UID).collection("ai_sessions").doc("sess_1").get());

  // Student saves own resumable AI task
  await assertSucceeds(
    sDb.collection("users").doc(STUDENT_UID).collection("ai_tasks").doc("task_1").set({
      userId: STUDENT_UID,
      sessionId: "sess_1",
      goal: "خطة مراجعة فيزياء",
      status: "WAITING_APPROVAL",
      planJson: "[]",
      summary: "بانتظار الموافقة",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(oDb.collection("users").doc(STUDENT_UID).collection("ai_tasks").doc("task_1").get());

  // Student logs non-PII AI usage metric for self
  await assertSucceeds(
    sDb.collection("ai_usage_logs").doc("ai_1").set({
      userId: STUDENT_UID,
      feature: "AGENT_PLAN",
      modelName: "gemini-4-hydrogen",
      status: "SUCCESS",
      latencyMs: 1450,
      errorCode: "",
      grade: "THIRD",
      createdAt: now,
    })
  );

  // Student cannot spoof another userId or read usage logs
  await assertFails(
    sDb.collection("ai_usage_logs").doc("ai_spoof").set({
      userId: OTHER_UID,
      feature: "CHAT",
      modelName: "gemini-4-hydrogen",
      status: "SUCCESS",
      latencyMs: 500,
      grade: "THIRD",
      createdAt: now,
    })
  );
  await assertFails(sDb.collection("ai_usage_logs").doc("ai_1").get());
  // Admin CAN read AI usage logs, CANNOT modify or delete them
  await assertSucceeds(admin.collection("ai_usage_logs").doc("ai_1").get());
  await assertFails(admin.collection("ai_usage_logs").doc("ai_1").update({ status: "ERROR" }));
  await assertFails(admin.collection("ai_usage_logs").doc("ai_1").delete());
});

test("Official channels cannot be left by students; friend requests gate private direct chats", async () => {
  const admin = ownerDb();
  const sDb = studentDb(STUDENT_UID);
  const oDb = studentDb(OTHER_UID);
  const thirdDb = studentDb("student_3");
  const now = pastDate(5000);

  // Admin creates an official CHANNEL
  await assertSucceeds(
    admin.collection("communities").doc("ch_official").set({
      name: "قناة القمة الرسمية",
      description: "أخبار وتحديثات القمة",
      communityType: "CHANNEL",
      grade: "ALL",
      subject: "عام",
      accessLevel: "FREE",
      visibility: "PUBLIC",
      memberCount: 1,
      createdByUid: OWNER_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    sDb.collection("communities").doc("ch_official").collection("members").doc(STUDENT_UID).set({
      communityId: "ch_official",
      userId: STUDENT_UID,
      displayName: "أحمد",
      joinedAt: now,
    })
  );
  // Student CANNOT leave official CHANNEL
  await assertFails(
    sDb.collection("communities").doc("ch_official").collection("members").doc(STUDENT_UID).delete()
  );

  // Friend request flow
  const pairId = [STUDENT_UID, OTHER_UID].sort().join("__");
  await assertSucceeds(
    sDb.collection("friend_requests").doc(pairId).set({
      fromUid: STUDENT_UID,
      fromName: "أحمد",
      toUid: OTHER_UID,
      toName: "يوسف",
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );
  // Cannot create DM BEFORE friend request is accepted
  await assertFails(
    sDb.collection("direct_chats").doc(pairId).set({
      participantIds: [STUDENT_UID, OTHER_UID].sort(),
      participantNames: { [STUDENT_UID]: "أحمد", [OTHER_UID]: "يوسف" },
      createdAt: now,
      updatedAt: now,
    })
  );
  // Sender cannot self-accept
  await assertFails(
    sDb.collection("friend_requests").doc(pairId).update({ status: "ACCEPTED", updatedAt: pastDate(1000) })
  );
  // Recipient accepts
  await assertSucceeds(
    oDb.collection("friend_requests").doc(pairId).update({ status: "ACCEPTED", updatedAt: pastDate(1000) })
  );
  // Now DM room creation succeeds
  await assertSucceeds(
    oDb.collection("direct_chats").doc(pairId).set({
      participantIds: [STUDENT_UID, OTHER_UID].sort(),
      participantNames: { [STUDENT_UID]: "أحمد", [OTHER_UID]: "يوسف" },
      createdAt: now,
      updatedAt: now,
    })
  );
  // Third-party student CANNOT read DM
  await assertFails(thirdDb.collection("direct_chats").doc(pairId).get());
  // Participant CAN send private message
  await assertSucceeds(
    sDb.collection("direct_chats").doc(pairId).collection("messages").doc("dm_1").set({
      chatId: pairId,
      senderUid: STUDENT_UID,
      senderName: "أحمد",
      body: "أهلاً يا يوسف!",
      createdAt: now,
    })
  );
  // Third-party CANNOT read private message
  await assertFails(thirdDb.collection("direct_chats").doc(pairId).collection("messages").doc("dm_1").get());
});




