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
const ADMIN_UID = "admin_789";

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

test("Unauthenticated user cannot read or write lessons, homeworks, profiles, textbooks, or tickets", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);

  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("lessons").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("homeworks").get()
  );
  await assertFails(
    unauthDb.collection("userProfiles").doc(ALICE_UID).get()
  );
  await assertFails(
    unauthDb.collection("leaderboard").where("isPublic", "==", true).get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("lessons")
      .doc("lesson_1")
      .set({
        userId: ALICE_UID,
        dayOfWeek: 1,
        orderIndex: 1,
        subject: "Алгебра",
        startTime: "09:00",
        endTime: "09:45",
        room: "204",
        teacher: "",
        createdAt: past,
        updatedAt: past,
      })
  );
});

test("Owner can create, list, update, and delete lessons and textbooks with Kotlin-aligned payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  const lessonsCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("lessons");

  await assertSucceeds(lessonsCol.get());

  await assertSucceeds(
    lessonsCol.doc("lesson_1").set({
      userId: ALICE_UID,
      dayOfWeek: 1,
      orderIndex: 1,
      subject: "Алгебра",
      startTime: "09:00",
      endTime: "09:45",
      room: "каб. 204",
      teacher: "Иванова М.П.",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    lessonsCol.doc("lesson_1").update({
      subject: "Алгебра и начала анализа",
      room: "каб. 206",
      updatedAt: updated,
    })
  );

  await assertFails(
    lessonsCol.doc("lesson_2").set({
      id: "lesson_2",
      userId: ALICE_UID,
      dayOfWeek: 1,
      orderIndex: 2,
      subject: "Физика",
      startTime: "10:00",
      endTime: "10:45",
      room: "",
      teacher: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  const booksCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("textbooks");
  await assertSucceeds(
    booksCol.doc("book_1").set({
      userId: ALICE_UID,
      subject: "Алгебра",
      title: "Алгебра 8 класс",
      author: "Макарычев",
      grade: "8А",
      fileUriOrUrl: "https://example.com/book.pdf",
      localPhotoPath: "",
      notes: "Глава 3",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(booksCol.get());
  await assertSucceeds(booksCol.doc("book_1").delete());
  await assertSucceeds(lessonsCol.doc("lesson_1").delete());
});

test("User profile registration prevents self-escalation; verified admin can manage users and support tickets", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: "timurdavidkhan@gmail.com",
      email_verified: true,
    })
    .firestore();
  const spoofedAdminDb = testEnv
    .authenticatedContext("spoof_1", {
      email: "timurdavidkhan@gmail.com",
      email_verified: false,
    })
    .firestore();

  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  // Alice cannot register as admin
  await assertFails(
    aliceDb.collection("userProfiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Алиса",
      className: "8А",
      institution: "Школа 1543",
      schoolWebsiteUrl: "",
      points: 100,
      favoriteStickerId: "starter",
      unlockedStickers: ["starter"],
      role: "admin",
      blocked: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Alice creates valid student profile & leaderboard entry
  await assertSucceeds(
    aliceDb.collection("userProfiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Алиса",
      className: "8А",
      institution: "Школа 1543",
      schoolWebsiteUrl: "https://sch1543.mskobr.ru",
      points: 50,
      favoriteStickerId: "starter",
      unlockedStickers: ["starter"],
      role: "student",
      blocked: false,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Алиса",
      className: "8А",
      institution: "Школа 1543",
      points: 50,
      stickersCount: 1,
      badgeEmoji: "⭐",
      isPublic: true,
      updatedAt: created,
    })
  );

  // Alice cannot self-promote or list other users' profiles
  await assertFails(
    aliceDb.collection("userProfiles").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: updated,
    })
  );
  await assertFails(aliceDb.collection("userProfiles").get());

  // Bob can query public leaderboard, but cannot overwrite Alice's profile
  await assertSucceeds(
    bobDb.collection("leaderboard").where("isPublic", "==", true).get()
  );
  await assertFails(bobDb.collection("leaderboard").get());
  await assertFails(bobDb.collection("userProfiles").doc(ALICE_UID).get());

  // Spoofed unverified email admin is rejected
  await assertFails(spoofedAdminDb.collection("userProfiles").get());

  // Verified admin can list all user profiles, award or deduct points, update titles/themes, and answer support tickets
  await assertSucceeds(adminDb.collection("userProfiles").get());
  await assertSucceeds(
    adminDb.collection("userProfiles").doc(ALICE_UID).update({
      points: 200,
      blocked: false,
      equippedTitle: "Гроза доски",
      unlockedTitles: ["Новичок", "Гроза доски"],
      activeThemeId: "cosmos",
      unlockedThemes: ["chalkboard", "cosmos"],
      updatedAt: updated,
    })
  );
  // Anti-abuse point subtraction (200 -> 15) succeeds, while negative points (-5) fail
  await assertSucceeds(
    adminDb.collection("userProfiles").doc(ALICE_UID).update({
      points: 15,
      updatedAt: updated,
    })
  );
  await assertFails(
    adminDb.collection("userProfiles").doc(ALICE_UID).update({
      points: -5,
      updatedAt: updated,
    })
  );

  // Alice sends support ticket, admin replies
  await assertSucceeds(
    aliceDb.collection("supportTickets").doc("ticket_1").set({
      userId: ALICE_UID,
      senderName: "Алиса",
      message: "Не загружается сайт школы",
      adminReply: "",
      status: "open",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    bobDb.collection("supportTickets").where("userId", "==", ALICE_UID).get()
  );
  await assertSucceeds(
    aliceDb.collection("supportTickets").where("userId", "==", ALICE_UID).get()
  );
  await assertSucceeds(adminDb.collection("supportTickets").get());
  await assertSucceeds(
    adminDb.collection("supportTickets").doc("ticket_1").update({
      adminReply: "Проверьте ссылку https://...",
      status: "answered",
      updatedAt: updated,
    })
  );
});

test("Cross-user access to homeworks is strictly denied", async () => {
  const past = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection("users")
      .doc(BOB_UID)
      .collection("homeworks")
      .doc("bob_hw")
      .set({
        userId: BOB_UID,
        subject: "История",
        title: "Параграф 5",
        details: "",
        aiHelp: "",
        localPhotoPath: "",
        sourceType: "manual",
        targetDayOfWeek: 1,
        completed: false,
        createdAt: past,
        updatedAt: past,
      });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("homeworks")
      .doc("bob_hw")
      .get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("homeworks")
      .doc("bob_hw")
      .delete()
  );
});
