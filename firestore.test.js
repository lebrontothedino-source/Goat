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
const ADMIN_UID = "admin_owner";
const ADMIN_EMAIL = "lebrontothedino@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validUserPayload(uid, created, updated) {
  return {
    userId: uid,
    displayName: "RK Fighter",
    coins: 500,
    xp: 0,
    level: 1,
    rankPoints: 1000,
    totalWins: 0,
    totalKos: 0,
    arcadeClears: 0,
    storyChapter: 0,
    battlePassXp: 0,
    battlePassPremium: false,
    claimedPassTiers: [],
    ownedFighterIds: ["show_rk", "show_kj"],
    ownedAccessories: ["NONE"],
    ownedMutations: ["NONE"],
    equippedAccessory: "NONE",
    equippedMutation: "NONE",
    healingPotions: 1,
    moneyBoostMatches: 0,
    strengthBoostMatches: 0,
    claimedDailyDay: 0,
    lastDailyClaimEpochDay: 0,
    completedQuests: [],
    claimedEasterEggs: [],
    selectedFighterId: "show_rk",
    selectedStage: "CYBER_DOJO",
    highGraphics: true,
    createdAt: created,
    updatedAt: updated,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID, now, now)));
  await assertFails(unauthDb.collection("ranked_profiles").where("rankPoints", ">=", 0).get());
  await assertFails(unauthDb.collection("trade_listings").where("status", "==", "OPEN").get());
  await assertFails(unauthDb.collection("live_stock").where("active", "==", true).get());
});

test("User profile enforces owner-only access, createdAt immutability, and no @DocumentId id key", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID, created, created)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).update({ coins: 750, updatedAt: updated }));

  // Cross-user denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ coins: 9999, updatedAt: updated }));

  // Immutable createdAt cannot be overwritten
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).update({ createdAt: updated, updatedAt: updated }));

  // Ghost field & extra @DocumentId field rejected
  await assertFails(aliceDb.collection("users").doc(BOB_UID).set({ ...validUserPayload(BOB_UID, created, created), id: BOB_UID }));
});

test("Ranked profiles & Duel matches enforce query alignment and terminal status lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(aliceDb.collection("ranked_profiles").doc(ALICE_UID).set({
    userId: ALICE_UID,
    fighterName: "RK Hero",
    selectedFighterId: "show_rk",
    equippedAccessory: "NONE",
    equippedMutation: "NONE",
    level: 2,
    rankPoints: 1050,
    wins: 1,
    createdAt: created,
    updatedAt: created,
  }));

  // Filtered list query succeeds; unfiltered query fails
  await assertSucceeds(bobDb.collection("ranked_profiles").where("rankPoints", ">=", 0).get());
  await assertFails(bobDb.collection("ranked_profiles").get());

  // Open Duel challenge & completion lock
  await assertSucceeds(aliceDb.collection("duel_matches").doc("duel_1").set({
    userId: ALICE_UID,
    challengerName: "RK Hero",
    challengerFighterId: "show_rk",
    opponentUid: "",
    opponentName: "",
    opponentFighterId: "",
    status: "OPEN",
    winnerUid: "",
    pointsDelta: 0,
    createdAt: created,
    updatedAt: created,
  }));

  await assertSucceeds(bobDb.collection("duel_matches").where("status", "==", "OPEN").get());
  await assertFails(bobDb.collection("duel_matches").get());

  await assertSucceeds(bobDb.collection("duel_matches").doc("duel_1").update({
    opponentUid: BOB_UID,
    opponentName: "KJ Ace",
    opponentFighterId: "show_kj",
    status: "COMPLETED",
    winnerUid: BOB_UID,
    pointsDelta: 25,
    updatedAt: updated,
  }));

  // Terminal COMPLETED state locks further non-admin edits
  await assertFails(aliceDb.collection("duel_matches").doc("duel_1").update({
    winnerUid: ALICE_UID,
    updatedAt: new Date(Date.now() - 500),
  }));
});

test("Trading server enforces seller/buyer transitions and query filters", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(aliceDb.collection("trade_listings").doc("trade_1").set({
    sellerUid: ALICE_UID,
    sellerName: "RK Hero",
    offeredFighterId: "show_sye",
    offeredItemLabel: "Sye (Cyan Speedster)",
    askingCoins: 300,
    wantedFighterId: "show_lilly",
    status: "OPEN",
    buyerUid: "",
    createdAt: created,
    updatedAt: created,
  }));

  await assertSucceeds(bobDb.collection("trade_listings").where("status", "==", "OPEN").get());
  await assertFails(bobDb.collection("trade_listings").get());

  // Seller cannot mark their own listing as SOLD to themselves
  await assertFails(aliceDb.collection("trade_listings").doc("trade_1").update({
    status: "SOLD",
    buyerUid: ALICE_UID,
    updatedAt: updated,
  }));

  // Bob buys Alice's OPEN listing cleanly
  await assertSucceeds(bobDb.collection("trade_listings").doc("trade_1").update({
    status: "SOLD",
    buyerUid: BOB_UID,
    updatedAt: updated,
  }));
});

test("Live events and live stock allow admin drops, reject unverified/non-admin drops, and allow atomic stock decrement", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const spoofedAdminDb = testEnv.authenticatedContext("spoof", { email: ADMIN_EMAIL, email_verified: false }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  // Unverified email spoofing & regular player cannot drop stock or live event
  await assertFails(spoofedAdminDb.collection("live_stock").doc("drop_zavalon").set({
    fighterId: "show_zavalon",
    fighterName: "Zavalon",
    rarity: "MYTHIC",
    priceCoins: 900,
    remainingStock: 5,
    maxStock: 5,
    updateNote: "Update v4.0 Rollout Drop!",
    active: true,
    droppedByUid: "spoof",
    createdAt: created,
    updatedAt: created,
  }));

  await assertSucceeds(adminDb.collection("live_events").doc("evt_v4").set({
    title: "Rise of Zavalon",
    subtitle: "Admin Drop Live Now!",
    versionTag: "v4.0",
    holidayTheme: "Winter Eclipse",
    featuredFighterId: "show_zavalon",
    bonusCoinsMult: 2.0,
    active: true,
    createdByUid: ADMIN_UID,
    createdAt: created,
    updatedAt: created,
  }));

  await assertSucceeds(adminDb.collection("live_stock").doc("drop_zavalon").set({
    fighterId: "show_zavalon",
    fighterName: "Zavalon",
    rarity: "MYTHIC",
    priceCoins: 900,
    remainingStock: 5,
    maxStock: 5,
    updateNote: "Update v4.0 Rollout Drop!",
    active: true,
    droppedByUid: ADMIN_UID,
    createdAt: created,
    updatedAt: created,
  }));

  await assertSucceeds(aliceDb.collection("live_stock").where("active", "==", true).get());
  await assertFails(aliceDb.collection("live_stock").get());

  // Player claims 1 unit cleanly; cannot steal 2 or alter price
  await assertSucceeds(aliceDb.collection("live_stock").doc("drop_zavalon").update({
    remainingStock: 4,
    updatedAt: updated,
  }));
  await assertFails(aliceDb.collection("live_stock").doc("drop_zavalon").update({
    remainingStock: 1,
    updatedAt: updated,
  }));
  await assertFails(aliceDb.collection("live_stock").doc("drop_zavalon").update({
    priceCoins: 10,
    updatedAt: updated,
  }));
});
