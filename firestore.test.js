const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_hbpoint";
const ADMIN_EMAIL = "hbpoint9@gmail.com";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

function spoofedAdminContext() {
  return testEnv.authenticatedContext("spoof_999", {
    email: ADMIN_EMAIL,
    email_verified: false,
  });
}

function aliceContext() {
  return testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  });
}

function bobContext() {
  return testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  });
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

test("Unauthenticated users are denied everywhere", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("content").get());
  await assertFails(db.collection("users").get());
  await assertFails(db.collection("settings").doc("social").get());
});

test("User profile creation enforces non-blocked role=user and owner updates only", async () => {
  const aliceDb = aliceContext().firestore();
  const bobDb = bobContext().firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      fullName: "Alice Cinema",
      username: "Alice_01",
      usernameLower: "alice_01",
      profilePic: "",
      bio: "Movie lover",
      instagramLink: "https://instagram.com/alice",
      telegramLink: "https://t.me/alice",
      blocked: false,
      role: "user",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Self role escalation rejected
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      uid: BOB_UID,
      fullName: "Bob",
      username: "bob_hack",
      usernameLower: "bob_hack",
      blocked: false,
      role: "admin",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Shadow update adding ghost field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bio: "Updated bio",
      isVerified: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Owner cannot unblock/block self or edit role
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      blocked: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid owner partial update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bio: "Anime & sci-fi fan",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user update rejected
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      bio: "Hacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Username claims prevent duplicates case-insensitively", async () => {
  const aliceDb = aliceContext().firestore();
  const bobDb = bobContext().firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("usernames").doc("ansh_flix").set({
      uid: ALICE_UID,
      usernameLower: "ansh_flix",
      createdAt: now,
    })
  );

  // Bob cannot delete Alice's claim
  await assertFails(bobDb.collection("usernames").doc("ansh_flix").delete());

  // Bob cannot claim an invalid uppercase usernameLower
  await assertFails(
    bobDb.collection("usernames").doc("Ansh_Flix").set({
      uid: BOB_UID,
      usernameLower: "Ansh_Flix",
      createdAt: now,
    })
  );
});

test("Admin can block members; blocked members lose update access", async () => {
  const aliceDb = aliceContext().firestore();
  const adminDb = adminContext().firestore();
  const spoofDb = spoofedAdminContext().firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      fullName: "Alice",
      username: "alice99",
      usernameLower: "alice99",
      blocked: false,
      role: "user",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Spoofed unverified admin email CANNOT block Alice
  await assertFails(
    spoofDb.collection("users").doc(ALICE_UID).update({
      blocked: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Real verified Admin CAN block Alice
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      blocked: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Blocked Alice can NO LONGER update profile or watchProgress
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bio: "Trying to bypass block",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Only verified Admin can manage content, seasons, episodes, and social links", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = aliceContext().firestore();
  const spoofDb = spoofedAdminContext().firestore();
  const now = new Date(Date.now() - 2000);

  const moviePayload = {
    title: "Stellar Echoes",
    type: "movie",
    posterUrl: "https://example.com/poster.jpg",
    description: "Authorized sci-fi feature film.",
    releaseYear: 2025,
    genre: "Sci-Fi, Action",
    duration: "2h 10m",
    category: "Hollywood",
    streamUrl: "https://example.com/stream.m3u8",
    downloadUrl: "https://example.com/download/stellar-echoes.mp4",
    featured: true,
    trending: true,
    popular: true,
    createdBy: ADMIN_UID,
    createdAt: now,
    updatedAt: now,
  };

  // Normal user and spoofed admin rejected
  await assertFails(aliceDb.collection("content").doc("movie_1").set(moviePayload));
  await assertFails(
    spoofDb.collection("content").doc("movie_1").set({ ...moviePayload, createdBy: "spoof_999" })
  );

  // Real verified Admin succeeds
  await assertSucceeds(adminDb.collection("content").doc("movie_1").set(moviePayload));

  // Signed-in users can read catalog
  await assertSucceeds(aliceDb.collection("content").get());

  // Admin creates anime, season, and episode with independent links
  await assertSucceeds(
    adminDb.collection("content").doc("anime_1").set({
      ...moviePayload,
      title: "Neo Blade Chronicle",
      type: "anime",
      category: "Anime",
      duration: "Series",
      streamUrl: "",
      downloadUrl: "",
    })
  );

  await assertSucceeds(
    adminDb.collection("seasons").doc("season_1").set({
      contentId: "anime_1",
      seasonNumber: 1,
      seasonTitle: "Season 1",
      createdAt: now,
    })
  );

  const epPayload = {
    contentId: "anime_1",
    seasonId: "season_1",
    seasonNumber: 1,
    episodeNumber: 1,
    episodeTitle: "Pilot Ignition",
    streamUrl: "https://example.com/anime1/ep1.m3u8",
    downloadUrl: "https://example.com/anime1/ep1.mp4",
    duration: "24m",
    createdAt: now,
    updatedAt: now,
  };

  await assertFails(aliceDb.collection("episodes").doc("ep_1").set(epPayload));
  await assertSucceeds(adminDb.collection("episodes").doc("ep_1").set(epPayload));

  // Reject javascript: XSS scheme URL
  await assertFails(
    adminDb.collection("episodes").doc("ep_bad").set({
      ...epPayload,
      streamUrl: "javascript:alert(1)",
    })
  );

  // Social settings: only Admin writes; users read
  const socialPayload = {
    instagramLink: "https://instagram.com/flixora",
    telegramLink: "https://t.me/flixora",
    updatedAt: now,
  };
  await assertFails(aliceDb.collection("settings").doc("social").set(socialPayload));
  await assertSucceeds(adminDb.collection("settings").doc("social").set(socialPayload));
  await assertSucceeds(aliceDb.collection("settings").doc("social").get());
});

test("Watch progress subcollection is strictly isolated per user", async () => {
  const aliceDb = aliceContext().firestore();
  const bobDb = bobContext().firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchProgress").doc("movie_1").set({
      userId: ALICE_UID,
      title: "Stellar Echoes",
      posterUrl: "https://example.com/poster.jpg",
      type: "movie",
      positionMs: 120000,
      durationMs: 7800000,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchProgress").get()
  );

  // Bob cannot read or write Alice's watchProgress
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("watchProgress").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("watchProgress").doc("movie_1").set({
      userId: ALICE_UID,
      title: "Hijack",
      posterUrl: "",
      type: "movie",
      positionMs: 0,
      durationMs: 100,
      updatedAt: now,
    })
  );
});
