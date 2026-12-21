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
const CHARLIE_UID = "charlie_789";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validMatchPayload(hostId = ALICE_UID, hostName = "Alice") {
  const now = new Date(Date.now() - 2000);
  return {
    hostId,
    hostName,
    memberUids: [hostId],
    status: "waiting",
    roomCode: "K7M2P9",
    openLobby: true,
    currentTurnUid: hostId,
    roundNumber: 1,
    rollsLeft: 3,
    diceValues: [1, 2, 3, 4, 5],
    heldMask: [false, false, false, false, false],
    rollNonce: 0,
    hostScores: {},
    guestScores: {},
    hostFiveBonus: 0,
    guestFiveBonus: 0,
    hostTotal: 0,
    guestTotal: 0,
    createdAt: now,
    updatedAt: now,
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

test("Unauthenticated users cannot read or write profiles or matches", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("matches").get());
  await assertFails(db.collection("matches").doc("m1").set(validMatchPayload()));
});

test("PlayerProfile is strictly owner-isolated", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      gamesPlayed: 0,
      wins: 0,
      highScore: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      gamesPlayed: 1,
      wins: 1,
      highScore: 245,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot read or modify Alice's profile
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hacked" })
  );

  // Reject impossible future timestamp and extra ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      updatedAt: new Date(Date.now() + 60000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Match lifecycle: create, discover open lobby, join, roll, score, finish, terminal lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  // 1. Alice creates a waiting match room
  await assertSucceeds(
    aliceDb.collection("matches").doc("match_1").set(validMatchPayload(ALICE_UID, "Alice"))
  );

  // Extra @DocumentId `id` field must be rejected
  await assertFails(
    aliceDb.collection("matches").doc("match_bad").set({
      ...validMatchPayload(ALICE_UID, "Alice"),
      id: "match_bad",
    })
  );

  // 2. Bob queries open waiting lobbies (matches Kotlin query 1:1)
  await assertSucceeds(
    bobDb.collection("matches")
      .where("status", "==", "waiting")
      .where("openLobby", "==", true)
      .get()
  );

  // Unfiltered query on matches must be rejected
  await assertFails(bobDb.collection("matches").get());

  // 3. Bob joins the match
  await assertSucceeds(
    bobDb.collection("matches").doc("match_1").update({
      guestId: BOB_UID,
      guestName: "Bob",
      memberUids: [ALICE_UID, BOB_UID],
      status: "active",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Non-member Charlie cannot read or hijack the active match
  await assertFails(charlieDb.collection("matches").doc("match_1").get());
  await assertFails(
    charlieDb.collection("matches").doc("match_1").update({
      rollsLeft: 2,
      rollNonce: 1,
      updatedAt: new Date(Date.now() - 900),
    })
  );

  // 4. Bob cannot roll on Alice's turn
  await assertFails(
    bobDb.collection("matches").doc("match_1").update({
      diceValues: [6, 6, 6, 6, 6],
      rollsLeft: 2,
      rollNonce: 1,
      updatedAt: new Date(Date.now() - 900),
    })
  );

  // 5. Alice rolls on her turn
  await assertSucceeds(
    aliceDb.collection("matches").doc("match_1").update({
      diceValues: [5, 5, 5, 2, 1],
      heldMask: [true, true, true, false, false],
      rollsLeft: 2,
      rollNonce: 1,
      updatedAt: new Date(Date.now() - 800),
    })
  );

  // 6. Alice scores and passes turn to Bob
  await assertSucceeds(
    aliceDb.collection("matches").doc("match_1").update({
      hostScores: { FIVES: 15 },
      guestScores: {},
      hostFiveBonus: 0,
      guestFiveBonus: 0,
      hostTotal: 15,
      guestTotal: 0,
      currentTurnUid: BOB_UID,
      roundNumber: 1,
      rollsLeft: 3,
      diceValues: [1, 2, 3, 4, 5],
      heldMask: [false, false, false, false, false],
      lastScoredCategory: "FIVES",
      lastScoredPoints: 15,
      lastScoredByUid: ALICE_UID,
      status: "active",
      updatedAt: new Date(Date.now() - 700),
    })
  );

  // 7. Bob queries his active matches (matches Kotlin query 1:1)
  await assertSucceeds(
    bobDb.collection("matches")
      .where("memberUids", "array-contains", BOB_UID)
      .get()
  );

  // 8. Jumping directly from round 1 to round 13 must fail
  await assertFails(
    bobDb.collection("matches").doc("match_1").update({
      roundNumber: 13,
      status: "finished",
      winnerId: BOB_UID,
      updatedAt: new Date(Date.now() - 650),
    })
  );

  // 9. Bob finishes legally (round 1 -> 2) -> terminal lock prevents further edits
  await assertSucceeds(
    bobDb.collection("matches").doc("match_1").update({
      hostScores: { FIVES: 15 },
      guestScores: { WOODEN_FIVE: 50 },
      hostFiveBonus: 0,
      guestFiveBonus: 0,
      hostTotal: 15,
      guestTotal: 50,
      currentTurnUid: BOB_UID,
      roundNumber: 2,
      rollsLeft: 3,
      diceValues: [1, 2, 3, 4, 5],
      heldMask: [false, false, false, false, false],
      lastScoredCategory: "WOODEN_FIVE",
      lastScoredPoints: 50,
      lastScoredByUid: BOB_UID,
      status: "finished",
      winnerId: BOB_UID,
      updatedAt: new Date(Date.now() - 600),
    })
  );

  await assertFails(
    aliceDb.collection("matches").doc("match_1").update({
      rollsLeft: 2,
      rollNonce: 2,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Friends directory, bilateral friendships, and private room invites", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // 1. Alice and Bob publish discoverable friend profiles
  await assertSucceeds(
    aliceDb.collection("friendProfiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      displayNameLower: "alice",
      emailLower: "alice@example.com",
      friendCode: "WD-4821",
      presence: "online",
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("friendProfiles").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      displayNameLower: "bob",
      friendCode: "WD-7315",
      presence: "online",
      updatedAt: now,
    })
  );

  // Bob cannot impersonate Alice's friend profile
  await assertFails(
    bobDb.collection("friendProfiles").doc(ALICE_UID).update({
      presence: "offline",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob looks up Alice by Friend Code
  await assertSucceeds(
    bobDb.collection("friendProfiles").where("friendCode", "==", "WD-4821").get()
  );

  // 2. Alice sends a friend request to Bob
  const fsId = `${ALICE_UID}_${BOB_UID}`;
  await assertSucceeds(
    aliceDb.collection("friendships").doc(fsId).set({
      memberUids: [ALICE_UID, BOB_UID],
      requesterUid: ALICE_UID,
      recipientUid: BOB_UID,
      requesterName: "Alice",
      recipientName: "Bob",
      requesterCode: "WD-4821",
      recipientCode: "WD-7315",
      status: "pending",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Charlie cannot read or accept Alice/Bob's friendship
  await assertFails(charlieDb.collection("friendships").doc(fsId).get());
  await assertFails(
    charlieDb.collection("friendships").doc(fsId).update({
      status: "accepted",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Alice cannot self-accept her own outgoing request
  await assertFails(
    aliceDb.collection("friendships").doc(fsId).update({
      status: "accepted",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob accepts
  await assertSucceeds(
    bobDb.collection("friendships").doc(fsId).update({
      status: "accepted",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // 3. Alice creates a PRIVATE room (openLobby: false) and invites Bob
  await assertSucceeds(
    aliceDb.collection("matches").doc("priv_1").set({
      ...validMatchPayload(ALICE_UID, "Alice"),
      roomCode: "PRV420",
      openLobby: false,
    })
  );

  // Bob can find the waiting private room by code
  await assertSucceeds(
    bobDb.collection("matches")
      .where("roomCode", "==", "PRV420")
      .where("status", "==", "waiting")
      .get()
  );

  // Alice sends game invite to Bob
  await assertSucceeds(
    aliceDb.collection("gameInvites").doc("inv_1").set({
      memberUids: [ALICE_UID, BOB_UID],
      fromUid: ALICE_UID,
      fromName: "Alice",
      toUid: BOB_UID,
      toName: "Bob",
      matchId: "priv_1",
      roomCode: "PRV420",
      status: "pending",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Charlie cannot read or respond to Bob's invite
  await assertFails(charlieDb.collection("gameInvites").doc("inv_1").get());
  await assertFails(
    charlieDb.collection("gameInvites").doc("inv_1").update({
      status: "accepted",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Bob accepts invite & joins private room
  await assertSucceeds(
    bobDb.collection("gameInvites").doc("inv_1").update({
      status: "accepted",
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertSucceeds(
    bobDb.collection("matches").doc("priv_1").update({
      guestId: BOB_UID,
      guestName: "Bob",
      memberUids: [ALICE_UID, BOB_UID],
      status: "active",
      updatedAt: new Date(Date.now() - 300),
    })
  );
});

