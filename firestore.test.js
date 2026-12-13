const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";
const EVE_UID = "eve_uid_003";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 2000) {
  return new Date(Date.now() - msAgo);
}

function validUserProfile(uid, ts = pastDate()) {
  return {
    userId: uid,
    username: `player_${uid.slice(0, 6)}`,
    displayName: "Grandmaster Alice",
    email: "alice@example.com",
    country: "IN",
    bulletRating: 1200,
    blitzRating: 1200,
    rapidRating: 1200,
    totalMatches: 0,
    wins: 0,
    losses: 0,
    draws: 0,
    currentStreak: 0,
    bestStreak: 0,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validPublicProfile(uid, ts = pastDate()) {
  return {
    userId: uid,
    publicProfile: true,
    username: `player_${uid.slice(0, 6)}`,
    displayName: "Grandmaster Alice",
    country: "IN",
    bulletRating: 1200,
    blitzRating: 1200,
    rapidRating: 1200,
    wins: 0,
    losses: 0,
    draws: 0,
    totalMatches: 0,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validWaitingGame(whiteUid, ts = pastDate()) {
  return {
    roomCode: "AB12CD",
    openQueue: true,
    rated: true,
    status: "WAITING",
    whitePlayerId: whiteUid,
    whiteName: "Alice",
    whiteRating: 1200,
    blackPlayerId: "",
    blackName: "",
    blackRating: 1200,
    participantUids: [whiteUid],
    fen: "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1",
    pgn: "",
    turn: "WHITE",
    timeControlKey: "BLITZ_5_0",
    initialTimeMs: 300000,
    incrementMs: 0,
    whiteTimeMs: 300000,
    blackTimeMs: 300000,
    moveCount: 0,
    lastMoveUci: "",
    winner: "",
    termination: "",
    drawOfferBy: "",
    version: 0,
    createdAt: ts,
    updatedAt: ts,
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

test("Unauthenticated users are denied across all collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("publicProfiles").where("publicProfile", "==", true).get());
  await assertFails(db.collection("onlineGames").where("status", "==", "WAITING").get());
  await assertFails(db.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID)));
});

test("Private user profile: owner create/update/read succeeds, PII isolated from others, shadow fields rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID, ts)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Partial update succeeds while preserving createdAt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "GM Alice Updated",
      blitzRating: 1235,
      updatedAt: pastDate(1000),
    })
  );

  // Cross-user PII read/write rejected
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hacked" }));

  // Listing users collection is forbidden
  await assertFails(aliceDb.collection("users").get());

  // Shadow field injection rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );

  // Immutable createdAt tampering rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(100),
      updatedAt: pastDate(100),
    })
  );

  // Future timestamp rejected
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set(validUserProfile(BOB_UID, new Date(Date.now() + 60000)))
  );
});

test("Public profiles: filtered leaderboard query succeeds, unfiltered query fails, email rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("publicProfiles").doc(ALICE_UID).set(validPublicProfile(ALICE_UID))
  );

  // Filtered query matching rule succeeds for any signed-in player
  await assertSucceeds(
    bobDb.collection("publicProfiles").where("publicProfile", "==", true).get()
  );

  // Unfiltered query rejected
  await assertFails(bobDb.collection("publicProfiles").get());

  // Injecting PII email into publicProfile rejected
  await assertFails(
    bobDb.collection("publicProfiles").doc(BOB_UID).set({
      ...validPublicProfile(BOB_UID),
      email: "bob@secret.com",
    })
  );

  // Cross-user update rejected
  await assertFails(
    bobDb.collection("publicProfiles").doc(ALICE_UID).update({
      blitzRating: 3000,
      updatedAt: pastDate(500),
    })
  );
});

test("User subcollections: gameHistory, puzzleProgress, achievements enforce strict ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(3000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("gameHistory").doc("game_1").set({
      userId: ALICE_UID,
      opponentName: "Stockfish Local",
      result: "WIN",
      playerColor: "WHITE",
      mode: "COMPUTER",
      timeControl: "5+0 Blitz",
      difficulty: "Intermediate",
      durationSec: 240,
      moveCount: 34,
      pgn: "1. e4 e5 2. Qh5 Nc6 3. Bc4 Nf6 4. Qxf7#",
      finalFen: "r1bqkb1r/pppp1Qpp/2n2n2/4p3/2B1P3/8/PPPP1PPP/RNB1K1NR b KQkq - 0 4",
      createdAt: ts,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("gameHistory").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("gameHistory").get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("puzzleProgress").doc("puz_01").set({
      userId: ALICE_UID,
      puzzleId: "puz_01",
      solved: true,
      attempts: 1,
      updatedAt: ts,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("puzzleProgress").get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("achievements").doc("first_victory").set({
      userId: ALICE_UID,
      achievementId: "first_victory",
      unlockedAt: ts,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("achievements").get());
});

test("Online games: create, join, turn-enforced move, resign, terminal state locking, and non-participant denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const eveDb = testEnv.authenticatedContext(EVE_UID).firestore();
  const gameRef = (db) => db.collection("onlineGames").doc("match_001");

  // 1. Alice creates waiting room
  await assertSucceeds(gameRef(aliceDb).set(validWaitingGame(ALICE_UID, pastDate(5000))));

  // Bob discovers waiting room via filtered query
  await assertSucceeds(
    bobDb.collection("onlineGames").where("status", "==", "WAITING").where("openQueue", "==", true).get()
  );

  // Unfiltered query rejected
  await assertFails(eveDb.collection("onlineGames").get());

  // 2. Bob joins game (Action 1)
  await assertSucceeds(
    gameRef(bobDb).update({
      blackPlayerId: BOB_UID,
      blackName: "Bob",
      blackRating: 1210,
      participantUids: [ALICE_UID, BOB_UID],
      status: "ACTIVE",
      updatedAt: pastDate(4000),
    })
  );

  // Eve cannot read active private game
  await assertFails(gameRef(eveDb).get());

  // 3. Bob cannot move on White's turn
  await assertFails(
    gameRef(bobDb).update({
      fen: "rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq e3 0 1",
      pgn: "1. e4",
      turn: "BLACK",
      whiteTimeMs: 298000,
      blackTimeMs: 300000,
      moveCount: 1,
      lastMoveUci: "e2e4",
      version: 1,
      status: "ACTIVE",
      winner: "",
      termination: "",
      drawOfferBy: "",
      updatedAt: pastDate(3000),
    })
  );

  // 4. Alice submits valid move on White's turn (Action 2)
  await assertSucceeds(
    gameRef(aliceDb).update({
      fen: "rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq e3 0 1",
      pgn: "1. e4",
      turn: "BLACK",
      whiteTimeMs: 298000,
      blackTimeMs: 300000,
      moveCount: 1,
      lastMoveUci: "e2e4",
      version: 1,
      status: "ACTIVE",
      winner: "",
      termination: "",
      drawOfferBy: "",
      updatedAt: pastDate(3000),
    })
  );

  // Alice writes move subcollection doc
  await assertSucceeds(
    gameRef(aliceDb).collection("moves").doc("move_1").set({
      gameId: "match_001",
      playerId: ALICE_UID,
      participantUids: [ALICE_UID, BOB_UID],
      moveNumber: 1,
      uci: "e2e4",
      san: "e4",
      fenAfter: "rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq e3 0 1",
      createdAt: pastDate(2900),
    })
  );

  // Eve cannot write move to someone else's game
  await assertFails(
    gameRef(eveDb).collection("moves").doc("move_2").set({
      gameId: "match_001",
      playerId: EVE_UID,
      participantUids: [ALICE_UID, EVE_UID],
      moveNumber: 2,
      uci: "e7e5",
      san: "e5",
      fenAfter: "rnbqkbnr/pppp1ppp/8/4p3/4P3/8/PPPP1PPP/RNBQKBNR w KQkq e6 0 2",
      createdAt: pastDate(2800),
    })
  );

  // 5. Bob resigns (Action 3) -> COMPLETED
  await assertSucceeds(
    gameRef(bobDb).update({
      drawOfferBy: "",
      status: "COMPLETED",
      winner: "WHITE",
      termination: "RESIGNATION",
      updatedAt: pastDate(2000),
    })
  );

  // 6. Terminal state locking: no further updates allowed after COMPLETED
  await assertFails(
    gameRef(aliceDb).update({
      drawOfferBy: "",
      status: "ACTIVE",
      winner: "",
      termination: "",
      updatedAt: pastDate(1000),
    })
  );
});

test("Online games anti-cheat: prevents forced resign, unilateral draw, forged draw offers, and unauthorized cancel", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const gameRef = (db) => db.collection("onlineGames").doc("match_anticheat");

  // Setup: Alice creates, Bob cannot cancel Alice's waiting room
  await assertSucceeds(gameRef(aliceDb).set(validWaitingGame(ALICE_UID, pastDate(6000))));
  await assertFails(
    gameRef(bobDb).update({
      status: "ABANDONED",
      termination: "CANCELLED",
      updatedAt: pastDate(5500),
    })
  );

  // Bob joins -> ACTIVE
  await assertSucceeds(
    gameRef(bobDb).update({
      blackPlayerId: BOB_UID,
      blackName: "Bob",
      blackRating: 1205,
      participantUids: [ALICE_UID, BOB_UID],
      status: "ACTIVE",
      updatedAt: pastDate(5000),
    })
  );

  // Alice (White) CANNOT force Bob (Black) to resign (claiming WHITE victory)
  await assertFails(
    gameRef(aliceDb).update({
      drawOfferBy: "",
      status: "COMPLETED",
      winner: "WHITE",
      termination: "RESIGNATION",
      updatedAt: pastDate(4500),
    })
  );

  // Alice CANNOT declare DRAW_AGREEMENT unilaterally when no draw was offered
  await assertFails(
    gameRef(aliceDb).update({
      drawOfferBy: "",
      status: "COMPLETED",
      winner: "DRAW",
      termination: "DRAW_AGREEMENT",
      updatedAt: pastDate(4400),
    })
  );

  // Alice CANNOT forge a draw offer as Bob
  await assertFails(
    gameRef(aliceDb).update({
      drawOfferBy: BOB_UID,
      status: "ACTIVE",
      winner: "",
      termination: "",
      updatedAt: pastDate(4300),
    })
  );

  // Alice CAN legitimately offer a draw
  await assertSucceeds(
    gameRef(aliceDb).update({
      drawOfferBy: ALICE_UID,
      status: "ACTIVE",
      winner: "",
      termination: "",
      updatedAt: pastDate(4200),
    })
  );

  // Alice CANNOT accept her own draw offer
  await assertFails(
    gameRef(aliceDb).update({
      drawOfferBy: "",
      status: "COMPLETED",
      winner: "DRAW",
      termination: "DRAW_AGREEMENT",
      updatedAt: pastDate(4100),
    })
  );

  // Bob CAN accept Alice's draw offer
  await assertSucceeds(
    gameRef(bobDb).update({
      drawOfferBy: "",
      status: "COMPLETED",
      winner: "DRAW",
      termination: "DRAW_AGREEMENT",
      updatedAt: pastDate(4000),
    })
  );

  // Host Alice CAN cancel her own WAITING room (Action 4)
  const cancelRef = (db) => db.collection("onlineGames").doc("match_cancel");
  await assertSucceeds(cancelRef(aliceDb).set(validWaitingGame(ALICE_UID, pastDate(3000))));
  await assertSucceeds(
    cancelRef(aliceDb).update({
      status: "ABANDONED",
      termination: "CANCELLED",
      updatedAt: pastDate(2000),
    })
  );

  // Action 3a decline draw + Action 3d clock timeout succeed cleanly
  const timeoutRef = (db) => db.collection("onlineGames").doc("match_timeout");
  await assertSucceeds(timeoutRef(aliceDb).set(validWaitingGame(ALICE_UID, pastDate(5000))));
  await assertSucceeds(
    timeoutRef(bobDb).update({
      blackPlayerId: BOB_UID,
      blackName: "Bob",
      blackRating: 1200,
      participantUids: [ALICE_UID, BOB_UID],
      status: "ACTIVE",
      updatedAt: pastDate(4500),
    })
  );
  await assertSucceeds(
    timeoutRef(aliceDb).update({
      drawOfferBy: ALICE_UID,
      status: "ACTIVE",
      winner: "",
      termination: "",
      updatedAt: pastDate(4200),
    })
  );
  await assertSucceeds(
    timeoutRef(bobDb).update({
      drawOfferBy: "",
      status: "ACTIVE",
      winner: "",
      termination: "",
      updatedAt: pastDate(4000),
    })
  );
  await assertSucceeds(
    timeoutRef(aliceDb).update({
      drawOfferBy: "",
      status: "COMPLETED",
      winner: "WHITE",
      termination: "TIMEOUT",
      updatedAt: pastDate(3000),
    })
  );
});

