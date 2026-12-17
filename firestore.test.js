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
const TODAY_KEY = "2026-12-16";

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

test("Unauthenticated user cannot read or write any user collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("mealLogs").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("shoppingItems").doc("item_1").set({
      userId: ALICE_UID,
      name: "Avena",
      quantity: "500g",
      category: "GRANOS",
      checked: false,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Authenticated owner: valid UserProfile create and partial update succeed; cross-user fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Ana",
      goalType: "DIABETES",
      age: 34,
      weightKg: 68.5,
      heightCm: 165.0,
      gender: "FEMALE",
      activityLevel: "MODERATE",
      dailyCalorieTarget: 1850,
      proteinTargetG: 115,
      carbsTargetG: 160,
      fatTargetG: 65,
      waterTargetMl: 2400,
      stepsTarget: 8500,
      streakDays: 3,
      longestStreakDays: 5,
      streakFreezeTokens: 2,
      lastActiveDateKey: TODAY_KEY,
      previousBrokenStreak: 0,
      tutorialCompleted: false,
      invitesSentCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      weightKg: 67.2,
      dailyCalorieTarget: 1800,
      streakDays: 4,
      tutorialCompleted: true,
      invitesSentCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      age: 35,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject cross-user read or write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("MealLog & DailyLog: create, list, update, and reject invalid IDs/immutable createdAt", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("mealLogs").doc("meal_1").set({
      userId: ALICE_UID,
      dateKey: TODAY_KEY,
      name: "Salmón con quinoa",
      mealSlot: "ALMUERZO",
      calories: 520,
      proteinG: 38,
      carbsG: 42,
      fatG: 20,
      fiberG: 8,
      glycemicTag: "Bajo IG",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("mealLogs").where("dateKey", "==", TODAY_KEY).get()
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("mealLogs").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("dailyLogs").doc(TODAY_KEY).set({
      userId: ALICE_UID,
      dateKey: TODAY_KEY,
      waterMl: 1250,
      steps: 6420,
      activeCalories: 280,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("dailyLogs").doc(TODAY_KEY).update({
      waterMl: 1500,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject mutating createdAt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("dailyLogs").doc(TODAY_KEY).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("ShoppingItems, CustomRecipes, and RehabLogs enforce ownership & schema", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("shoppingItems").doc("shop_1").set({
      userId: ALICE_UID,
      name: "Aguacate",
      quantity: "2 piezas",
      category: "VERDURAS",
      checked: false,
      recipeName: "Bowl Mediterráneo",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("shoppingItems").doc("shop_1").update({
      checked: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject extra `id` field matching @DocumentId trap
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("shoppingItems").doc("shop_2").set({
      id: "shop_2",
      userId: ALICE_UID,
      name: "Espinacas",
      quantity: "1 bolsa",
      category: "VERDURAS",
      checked: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("customRecipes").doc("rec_1").set({
      userId: ALICE_UID,
      title: "Tortilla de claras con espinacas",
      goalCategory: "DIABETES",
      prepMinutes: 12,
      calories: 280,
      proteinG: 26,
      carbsG: 8,
      fatG: 14,
      fiberG: 4,
      glycemicNote: "Carga glucémica muy baja, ideal para control estable.",
      ingredients: ["4 claras de huevo", "1 taza de espinacas", "1 cdta aceite de oliva"],
      steps: ["Saltear espinacas", "Agregar claras y cocinar a fuego medio"],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("rehabLogs").doc("rehab_1").set({
      userId: ALICE_UID,
      protocolId: "sciatica_1",
      protocolTitle: "Descompresión lumbar y ciática",
      conditionCategory: "Ciática",
      durationMinutes: 12,
      painBefore: 6,
      painAfter: 3,
      dateKey: TODAY_KEY,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("achievements").doc("first_meal").set({
      userId: ALICE_UID,
      badgeId: "first_meal",
      title: "Primer Paso Vital",
      tier: "BRONZE",
      unlockedYear: 2026,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject cross-user achievement read/write
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("achievements").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("achievements").doc("hacked").set({
      userId: ALICE_UID,
      badgeId: "hacked",
      title: "Fake",
      tier: "GOLD",
      unlockedYear: 2026,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("glucoseLogs").doc("gluc_1").set({
      userId: ALICE_UID,
      dateKey: TODAY_KEY,
      valueMgDl: 112,
      moment: "FASTING",
      timeLabel: "08:15",
      note: "Antes de desayunar",
      timestampMs: Date.now() - 5000,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("glucoseLogs").doc("gluc_1").delete()
  );

  // Reject out-of-range glucose or cross-user read
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("glucoseLogs").doc("gluc_bad").set({
      userId: ALICE_UID,
      dateKey: TODAY_KEY,
      valueMgDl: 950,
      moment: "GENERAL",
      timeLabel: "09:00",
      note: "",
      timestampMs: Date.now(),
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("glucoseLogs").get());
});
