const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_somna_123";
const BOB_UID = "bob_somna_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTime(offsetMs = 2000) {
  return new Date(Date.now() - offsetMs);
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

test("Unauthenticated user cannot read or write any Somna collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("sleep_sessions")
      .get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("sleep_sessions")
      .doc("sess_1")
      .set({
        userId: ALICE_UID,
        sessionDateKey: "2026-11-23",
        lastActivityAtMs: 1763850000000,
        estimatedRestStartMs: 1763850300000,
        totalRestMinutes: 465,
        sleepScore: 88,
        sleepConsistencyScore: 90,
        detectionSource: "PHONE_SCREEN_OFF",
        confidenceLevel: "HIGH",
        sessionStatus: "COMPLETED",
        createdAt: pastTime(),
        updatedAt: pastTime(),
      })
  );
});

test("UserProfile create, partial update, shadow field rejection, and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastTime(10000);

  const validProfile = {
    userId: ALICE_UID,
    displayName: "Elena Vance",
    email: "elena@example.com",
    preferredBedtimeMinutes: 1365,
    preferredWakeMinutes: 390,
    sleepGoalMinutes: 480,
    activityLevel: "ACTIVE",
    nightWindowStartMinutes: 1200,
    nightWindowEndMinutes: 660,
    morningReportNotifEnabled: true,
    bedtimeReminderEnabled: true,
    healthConnectEnabled: true,
    usageAccessEnabled: true,
    onboardingCompleted: true,
    streakCount: 3,
    personalBestSleepMinutes: 510,
    createdAt: created,
    updatedAt: created,
  };

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfile));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Partial update allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      sleepGoalMinutes: 495,
      streakCount: 4,
      updatedAt: pastTime(1000),
    })
  );

  // Reject ghost/shadow field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastTime(1000),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastTime(500),
      updatedAt: pastTime(500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      sleepGoalMinutes: 450,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user isolation
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: pastTime(1000),
    })
  );
  await assertFails(aliceDb.collection("users").get());
});

test("SleepSession create, update, list query, delete, and @DocumentId parity", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastTime(10000);

  const validSession = {
    userId: ALICE_UID,
    sessionDateKey: "2026-11-23",
    lastActivityAtMs: 1763880120000,
    screenOffAtMs: 1763880300000,
    estimatedRestStartMs: 1763880300000,
    estimatedWakeMs: 1763908200000,
    totalRestMinutes: 465,
    sleepScore: 86,
    sleepConsistencyScore: 88,
    detectionSource: "PHONE_SCREEN_OFF",
    confidenceLevel: "HIGH",
    sessionStatus: "AWAITING_CONFIRMATION",
    createdAt: created,
    updatedAt: created,
  };

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("sleep_sessions")
      .doc("sess_2026_11_23")
      .set(validSession)
  );

  // Reject redundant "id" field matching @DocumentId trap
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("sleep_sessions")
      .doc("sess_with_id")
      .set({
        id: "sess_with_id",
        ...validSession,
      })
  );

  // Confirm wake-up time update succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("sleep_sessions")
      .doc("sess_2026_11_23")
      .update({
        confirmedRestStartMs: 1763880300000,
        confirmedWakeMs: 1763908200000,
        totalRestMinutes: 465,
        sessionStatus: "COMPLETED",
        updatedAt: pastTime(1000),
      })
  );

  // Owner list query succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sleep_sessions").get()
  );

  // Bob cannot list, read, update, or delete Alice's sleep sessions
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("sleep_sessions").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("sleep_sessions")
      .doc("sess_2026_11_23")
      .delete()
  );

  // Owner delete succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("sleep_sessions")
      .doc("sess_2026_11_23")
      .delete()
  );
});

test("RecoveryRecord, MotivationHistory, SleepAchievement, ConnectedDevice rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastTime(5000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("recovery_records")
      .doc("rec_2026_11_23")
      .set({
        userId: ALICE_UID,
        measurementDateKey: "2026-11-23",
        recoveryScore: 88,
        recoveryStatus: "EXCELLENT",
        restingHeartRateBpm: 54.0,
        hrvRmssdMs: 62.5,
        calculationVersion: "v1.0",
        recommendationText: "Your recovery looks great! Make the most of your day.",
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("motivation_history")
      .doc("mot_1")
      .set({
        userId: ALICE_UID,
        messageId: "good_sleep_1",
        category: "GOOD_SLEEP",
        messageText: "Amazing! You had a great night's sleep. Your body is ready for a fresh new day!",
        sleepSessionId: "sess_2026_11_23",
        dateKey: "2026-11-23",
        createdAt: created,
      })
  );

  // motivation_history is append-only (no update)
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("motivation_history")
      .doc("mot_1")
      .update({
        messageText: "Tampered",
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("sleep_achievements")
      .doc("ach_streak_5")
      .set({
        userId: ALICE_UID,
        achievementKey: "STREAK_5",
        title: "5-Night Sleep Streak",
        description: "Achieved your sleep goal for 5 consecutive nights!",
        unlockedDateKey: "2026-11-23",
        createdAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("connected_devices")
      .doc("health_connect")
      .set({
        userId: ALICE_UID,
        deviceName: "Android Health Connect",
        platformSource: "ANDROID_HEALTH_CONNECT",
        syncStatus: "CONNECTED",
        lastSyncedAtMs: 1763908500000,
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("recovery_records").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("connected_devices").get()
  );
});

test("GymWorkoutLog create, update, list query, validation, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastTime(5000);

  const validWorkout = {
    userId: ALICE_UID,
    workoutDateKey: "2026-12-08",
    workoutNames: ["Push Day", "Core & Abs"],
    exercisesCompleted: ["Flat Bench Press", "Incline Dumbbell Press", "Forearm Plank Hold"],
    totalExercisesPlanned: 9,
    durationMinutes: 55,
    waterIntakeLiters: 2.5,
    waterTargetLiters: 3.4,
    recoveryChecklistDone: 2,
    motivationMessage: "Polichuu! Session #1 logged.",
    completedAtMs: 1765190000000,
    createdAt: created,
    updatedAt: created,
  };

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("gym_workouts")
      .doc("gym_20261208_1")
      .set(validWorkout)
  );

  // Partial update allowed
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("gym_workouts")
      .doc("gym_20261208_1")
      .update({
        waterIntakeLiters: 3.5,
        recoveryChecklistDone: 4,
        updatedAt: pastTime(1000),
      })
  );

  // List query succeeds for owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("gym_workouts").get()
  );

  // Reject empty exercisesCompleted or missing @DocumentId trap
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("gym_workouts")
      .doc("gym_bad")
      .set({
        ...validWorkout,
        exercisesCompleted: [],
      })
  );

  // Reject cross-user reads/writes/deletes
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("gym_workouts").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("gym_workouts")
      .doc("gym_20261208_1")
      .delete()
  );

  // Owner delete succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("gym_workouts")
      .doc("gym_20261208_1")
      .delete()
  );
});
