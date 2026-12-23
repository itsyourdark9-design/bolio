const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "alice_uid_101";
const BOB = "bob_uid_202";
const CHARLIE = "charlie_uid_303";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function friendshipId(a, b) {
  return a < b ? `${a}_${b}` : `${b}_${a}`;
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

test("Friends workflow, friends-only group invites, owner rename & delete, non-owner delete denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE).firestore();
  const past = new Date(Date.now() - 5000);

  // Alice sends friend request to Bob
  const reqId = `${ALICE}_${BOB}`;
  await assertSucceeds(
    aliceDb.collection("friend_requests").doc(reqId).set({
      fromUid: ALICE,
      fromName: "Alice Lin",
      toUid: BOB,
      toName: "Bob Ray",
      status: "PENDING",
      createdAt: past,
    })
  );

  // Charlie cannot read Alice->Bob friend request
  await assertFails(charlieDb.collection("friend_requests").doc(reqId).get());

  // Bob accepts friend request in batch (creates friendship + deletes request)
  const pairId = friendshipId(ALICE, BOB);
  const acceptBatch = bobDb.batch();
  acceptBatch.set(bobDb.collection("friendships").doc(pairId), {
    userIds: [ALICE, BOB],
    createdBy: BOB,
    createdAt: past,
  });
  acceptBatch.delete(bobDb.collection("friend_requests").doc(reqId));
  await assertSucceeds(acceptBatch.commit());

  // Alice queries her friendships list
  await assertSucceeds(
    aliceDb.collection("friendships").where("userIds", "array-contains", ALICE).get()
  );

  // Alice creates a GROUP room (with only herself initially)
  await assertSucceeds(
    aliceDb.collection("chat_rooms").doc("group_1").set({
      title: "Weekend Crew",
      roomType: "GROUP",
      createdBy: ALICE,
      memberUids: [ALICE],
      memberNames: { [ALICE]: "Alice Lin" },
      messageCount: 0,
      readCounts: { [ALICE]: 0 },
      lastMessageText: "Group created",
      lastMessageSender: "Alice Lin",
      lastMessageSenderId: ALICE,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Alice CANNOT invite Charlie because Charlie is NOT a friend
  await assertFails(
    aliceDb.collection("chat_rooms").doc("group_1").update({
      memberUids: [ALICE, CHARLIE],
      memberNames: { [ALICE]: "Alice Lin", [CHARLIE]: "Charlie" },
      readCounts: { [ALICE]: 0, [CHARLIE]: 0 },
      lastInvitedUid: CHARLIE,
      lastInvitedBy: ALICE,
      updatedAt: past,
    })
  );

  // Alice CAN invite Bob because Alice & Bob are confirmed friends
  await assertSucceeds(
    aliceDb.collection("chat_rooms").doc("group_1").update({
      memberUids: [ALICE, BOB],
      memberNames: { [ALICE]: "Alice Lin", [BOB]: "Bob Ray" },
      readCounts: { [ALICE]: 0, [BOB]: 0 },
      lastInvitedUid: BOB,
      lastInvitedBy: ALICE,
      updatedAt: past,
    })
  );

  // Bob updates readCounts
  await assertSucceeds(
    bobDb.collection("chat_rooms").doc("group_1").update({
      "readCounts.bob_uid_202": 0,
    })
  );

  // Non-owner Bob CANNOT delete the group room
  await assertFails(bobDb.collection("chat_rooms").doc("group_1").delete());

  // Owner Alice CAN rename and delete the group room
  await assertSucceeds(
    aliceDb.collection("chat_rooms").doc("group_1").update({
      title: "Weekend Crew Updated",
      updatedAt: past,
    })
  );
  await assertSucceeds(aliceDb.collection("chat_rooms").doc("group_1").delete());
});

test("Group-only polls, DM poll rejection, WebRTC call signaling, and app_config", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 5000);

  // Create GROUP and DIRECT rooms
  await assertSucceeds(
    aliceDb.collection("chat_rooms").doc("room_group").set({
      title: "Team Chat",
      roomType: "GROUP",
      createdBy: ALICE,
      memberUids: [ALICE],
      memberNames: { [ALICE]: "Alice Lin" },
      messageCount: 0,
      readCounts: { [ALICE]: 0 },
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    aliceDb.collection("chat_rooms").doc("dm_alice_bob").set({
      title: "Bob Ray",
      roomType: "DIRECT",
      createdBy: ALICE,
      memberUids: [ALICE, BOB],
      memberNames: { [ALICE]: "Alice Lin", [BOB]: "Bob Ray" },
      messageCount: 0,
      readCounts: { [ALICE]: 0, [BOB]: 0 },
      createdAt: past,
      updatedAt: past,
    })
  );

  // Poll succeeds in GROUP room
  await assertSucceeds(
    aliceDb.collection("chat_rooms").doc("room_group").collection("messages").doc("poll_1").set({
      roomId: "room_group",
      senderId: ALICE,
      senderName: "Alice Lin",
      text: "Poll: Lunch?",
      pollQuestion: "Lunch?",
      pollOptions: ["Pizza", "Sushi"],
      pollVotes: {},
      createdAt: past,
    })
  );

  // Poll FAILS in DIRECT room
  await assertFails(
    aliceDb.collection("chat_rooms").doc("dm_alice_bob").collection("messages").doc("poll_dm").set({
      roomId: "dm_alice_bob",
      senderId: ALICE,
      senderName: "Alice Lin",
      text: "Poll: Lunch?",
      pollQuestion: "Lunch?",
      pollOptions: ["Pizza", "Sushi"],
      pollVotes: {},
      createdAt: past,
    })
  );

  // Call signaling in DM room
  await assertSucceeds(
    aliceDb.collection("calls").doc("call_1").set({
      roomId: "dm_alice_bob",
      callerId: ALICE,
      callerName: "Alice Lin",
      calleeId: BOB,
      calleeName: "Bob Ray",
      callType: "VIDEO",
      status: "RINGING",
      offerSdp: "v=0...",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    aliceDb.collection("calls").doc("call_1").collection("caller_candidates").doc("c1").set({
      sdp: "candidate:1 1 udp 2122260223 192.168.1.2 50000 typ host",
      sdpMid: "0",
      sdpMLineIndex: 0,
      createdAt: past,
    })
  );
  await assertSucceeds(
    bobDb.collection("calls").doc("call_1").update({
      status: "ACTIVE",
      answerSdp: "v=0...",
      updatedAt: past,
    })
  );

  // room_invites is permanently disabled
  await assertFails(aliceDb.collection("room_invites").doc("ABC123").get());

  // app_config/latest readable by signed-in users only, writable by nobody
  await assertSucceeds(aliceDb.collection("app_config").doc("latest").get());
  await assertFails(unauthDb.collection("app_config").doc("latest").get());
  await assertFails(
    aliceDb.collection("app_config").doc("latest").set({
      versionCode: 99,
      versionName: "9.9.9",
      downloadUrl: "https://example.com/fake.apk",
    })
  );
});
