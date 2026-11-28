const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const DATABASE_ID = "ai-studio-android-parchegg-0419bb4b-1a06-439e-8d64-bb85035b4ac7";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function getDb(context) {
  return context.firestore(DATABASE_ID);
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

test("Unauthenticated users cannot read or write user favorites or fcm_tokens", async () => {
  const unauthDb = getDb(testEnv.unauthenticatedContext());
  const validTs = new Date(Date.now() - 1000);

  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("favorites").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("favorites")
      .doc("fav1")
      .set({
        areaId: "fav1",
        name: "Piazza Vittorio",
        streetName: "Piazza Vittorio Emanuele II",
        latitude: 41.8948,
        longitude: 12.5046,
        savedAt: validTs,
        updatedAt: validTs,
      })
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("fcm_tokens")
      .doc("tok1")
      .set({
        userId: ALICE_UID,
        token: "fcm_sample_token_1234567890",
        platform: "android",
        alertThresholdPercent: 50,
        alertsEnabled: true,
        updatedAt: validTs,
      })
  );
});

test("Cross-user access to favorites and fcm_tokens is denied", async () => {
  const validTs = new Date(Date.now() - 2000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = getDb(ctx);
    await adminDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("favorites")
      .doc("fav_roma")
      .set({
        areaId: "fav_roma",
        name: "Via Giolitti",
        streetName: "Via Giovanni Giolitti",
        latitude: 41.8978,
        longitude: 12.5042,
        alertThresholdPercent: 55,
        alertsEnabled: true,
        savedAt: validTs,
        updatedAt: validTs,
      });
  });

  const bobDb = getDb(testEnv.authenticatedContext(BOB_UID));
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("favorites")
      .doc("fav_roma")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("favorites")
      .doc("fav_roma")
      .delete()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("fcm_tokens")
      .doc("tok_bob")
      .set({
        userId: ALICE_UID,
        token: "fcm_bob_attempt_1234567890",
        platform: "android",
        alertThresholdPercent: 50,
        alertsEnabled: true,
        updatedAt: validTs,
      })
  );
});

test("Owner can create, list, update, read, and delete valid favorite spot and fcm_token", async () => {
  const aliceDb = getDb(testEnv.authenticatedContext(ALICE_UID));
  const favRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("favorites")
    .doc("pza_vittorio_nord");
  const createdTs = new Date(Date.now() - 5000);

  await assertSucceeds(
    favRef.set({
      areaId: "pza_vittorio_nord",
      name: "Piazza Vittorio Nord",
      streetName: "Piazza Vittorio Emanuele II",
      latitude: 41.8948,
      longitude: 12.5046,
      tariff: "Gratis (Strisce Bianche)",
      baselineAvailability: 72,
      alertThresholdPercent: 50,
      alertsEnabled: true,
      hasEvCharging: true,
      isZtlBoundary: false,
      isPinnedQuickAccess: true,
      savedAt: createdTs,
      updatedAt: createdTs,
    })
  );

  await assertSucceeds(favRef.get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("favorites").get()
  );
  await assertSucceeds(
    favRef.set(
      {
        areaId: "pza_vittorio_nord",
        name: "Piazza Vittorio Nord",
        streetName: "Piazza Vittorio Emanuele II",
        latitude: 41.8948,
        longitude: 12.5046,
        alertThresholdPercent: 65,
        alertsEnabled: true,
        savedAt: createdTs,
        updatedAt: new Date(Date.now() - 1000),
      },
      { merge: true }
    )
  );

  const fcmRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("fcm_tokens")
    .doc("android_primary");
  await assertSucceeds(
    fcmRef.set({
      userId: ALICE_UID,
      token: "dExampleFcmRegistrationTokenValue1234567890",
      platform: "android",
      alertThresholdPercent: 65,
      alertsEnabled: true,
      favoriteAreaIds: ["pza_vittorio_nord"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(fcmRef.get());
  await assertSucceeds(favRef.delete());
});

test("Invalid favorite schema, tampered future timestamps, and invalid fcm threshold are rejected", async () => {
  const aliceDb = getDb(testEnv.authenticatedContext(ALICE_UID));
  const validTs = new Date(Date.now() - 1000);
  const futureTs = new Date(Date.now() + 60000);

  // Mismatched areaId
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("favorites")
      .doc("fav_a")
      .set({
        areaId: "fav_b",
        name: "Via Cavour",
        streetName: "Via Cavour 10",
        latitude: 41.8967,
        longitude: 12.4988,
        savedAt: validTs,
        updatedAt: validTs,
      })
  );

  // Out-of-bounds threshold > 95
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("favorites")
      .doc("fav_a")
      .set({
        areaId: "fav_a",
        name: "Via Cavour",
        streetName: "Via Cavour 10",
        latitude: 41.8967,
        longitude: 12.4988,
        alertThresholdPercent: 120,
        savedAt: validTs,
        updatedAt: validTs,
      })
  );

  // Tampered future timestamp > request.time
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("favorites")
      .doc("fav_a")
      .set({
        areaId: "fav_a",
        name: "Via Cavour",
        streetName: "Via Cavour 10",
        latitude: 41.8967,
        longitude: 12.4988,
        alertThresholdPercent: 50,
        savedAt: futureTs,
        updatedAt: futureTs,
      })
  );

  // Invalid FCM token threshold < 20
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("fcm_tokens")
      .doc("tok_bad")
      .set({
        userId: ALICE_UID,
        token: "dExampleFcmRegistrationTokenValue1234567890",
        platform: "android",
        alertThresholdPercent: 5,
        alertsEnabled: true,
        updatedAt: validTs,
      })
  );
});

test("Authenticated users can read micro_areas telemetry but cannot write", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = getDb(ctx);
    await adminDb.collection("micro_areas").doc("pza_vittorio_nord").set({
      id: "pza_vittorio_nord",
      name: "Piazza Vittorio Nord",
      streetName: "Piazza Vittorio Emanuele II",
      baselineAvailability: 78,
    });
  });

  const aliceDb = getDb(testEnv.authenticatedContext(ALICE_UID));
  await assertSucceeds(
    aliceDb.collection("micro_areas").doc("pza_vittorio_nord").get()
  );
  await assertSucceeds(aliceDb.collection("micro_areas").get());
  await assertFails(
    aliceDb.collection("micro_areas").doc("pza_vittorio_nord").set({
      id: "pza_vittorio_nord",
      name: "Tampered",
      baselineAvailability: 99,
    })
  );
});
