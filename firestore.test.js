const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "aliceUid123";
const BOB_UID = "bobUid456";
const ADMIN_UID = "adminUid789";
const ADMIN_EMAIL = "faisaljaved.43210@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const pastTs = (offsetMs = 5000) => new Date(Date.now() - offsetMs);

function makePublicProfile(userId, username, overrides = {}) {
  return {
    userId,
    username,
    displayName: username === "alice" ? "Alice Rivera" : "Bob Kim",
    bio: "Creating visual stories",
    visibility: "public",
    followersCount: 0,
    followingCount: 0,
    postsCount: 0,
    createdAt: pastTs(10000),
    updatedAt: pastTs(10000),
    ...overrides,
  };
}

function makePrivateUser(userId, username, email, overrides = {}) {
  return {
    userId,
    email,
    username,
    notificationsEnabled: true,
    accountStatus: "active",
    createdAt: pastTs(10000),
    updatedAt: pastTs(10000),
    ...overrides,
  };
}

function makePost(authorId, authorUsername, overrides = {}) {
  return {
    authorId,
    authorUsername,
    authorDisplayName: "Alice Rivera",
    mediaType: "photo",
    contentKind: "post",
    mediaUrl: "https://example.com/photo.jpg",
    caption: "Golden hour over Kyoto #travel #aura",
    hashtags: ["travel", "aura"],
    category: "Travel",
    visibility: "public",
    likesCount: 0,
    commentsCount: 0,
    sharesCount: 0,
    savesCount: 0,
    createdAt: pastTs(10000),
    updatedAt: pastTs(10000),
    ...overrides,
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("posts").where("visibility", "==", "public").get());
  await assertFails(db.collection("public_profiles").where("visibility", "==", "public").get());
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("posts").doc("p1").set(makePost(ALICE_UID, "alice")));
  await assertFails(db.collection("reports").get());
});

test("Public profiles: owner create/update, unique usernames, discovery query, no cross-user edit", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("usernames").doc("alice").set({
      userId: ALICE_UID,
      createdAt: pastTs(5000),
    })
  );
  // Duplicate claim by Bob fails
  await assertFails(
    bobDb.collection("usernames").doc("alice").set({
      userId: BOB_UID,
      createdAt: pastTs(5000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).set(makePublicProfile(ALICE_UID, "alice"))
  );

  // Reject ghost field / @DocumentId 'id'
  await assertFails(
    bobDb.collection("public_profiles").doc(BOB_UID).set({
      id: BOB_UID,
      ...makePublicProfile(BOB_UID, "bob_k"),
    })
  );

  // Filtered discovery query succeeds; unfiltered fails
  await assertSucceeds(
    bobDb.collection("public_profiles").where("visibility", "==", "public").get()
  );
  await assertFails(bobDb.collection("public_profiles").get());

  // Cross-user bio edit fails
  await assertFails(
    bobDb.collection("public_profiles").doc(ALICE_UID).update({
      bio: "Hacked",
      updatedAt: pastTs(1000),
    })
  );

  // Future timestamp fails
  await assertFails(
    aliceDb.collection("public_profiles").doc(ALICE_UID).update({
      bio: "Future edit",
      updatedAt: new Date(Date.now() + 120000),
    })
  );
});

test("Private users PII strictly isolated to owner or verified admin", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const spoofAdminDb = testEnv.authenticatedContext("spoof", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(
      makePrivateUser(ALICE_UID, "alice", "alice@example.com")
    )
  );

  // Bob and unverified spoofed admin cannot read Alice's PII or list users
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(spoofAdminDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      accountStatus: "suspended",
      updatedAt: pastTs(1000),
    })
  );

  // Verified admin can read, list, and moderate accountStatus
  await assertSucceeds(adminDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(adminDb.collection("users").get());
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      accountStatus: "suspended",
      updatedAt: pastTs(1000),
    })
  );
});

test("Posts, atomic likes, saves, comments, shares, and filtered feed queries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("posts").doc("post1").set(makePost(ALICE_UID, "alice")));
  await assertSucceeds(
    bobDb.collection("posts").where("visibility", "==", "public").get()
  );
  await assertFails(bobDb.collection("posts").get());

  // Bob cannot edit Alice's caption
  await assertFails(
    bobDb.collection("posts").doc("post1").update({
      caption: "Vandalized",
      updatedAt: pastTs(1000),
    })
  );

  // Standalone likesCount spoof without /likes/{bob} doc MUST fail
  await assertFails(
    bobDb.collection("posts").doc("post1").update({
      likesCount: 1,
      updatedAt: pastTs(1000),
    })
  );

  // Atomic like batch succeeds
  const likeBatch = bobDb.batch();
  likeBatch.set(bobDb.collection("posts").doc("post1").collection("likes").doc(BOB_UID), {
    userId: BOB_UID,
    postId: "post1",
    createdAt: pastTs(1000),
  });
  likeBatch.update(bobDb.collection("posts").doc("post1"), {
    likesCount: 1,
    updatedAt: pastTs(1000),
  });
  await assertSucceeds(likeBatch.commit());

  // Atomic save batch succeeds
  const saveBatch = bobDb.batch();
  saveBatch.set(bobDb.collection("users").doc(BOB_UID).collection("saved_posts").doc("post1"), {
    userId: BOB_UID,
    postId: "post1",
    createdAt: pastTs(1000),
  });
  saveBatch.update(bobDb.collection("posts").doc("post1"), {
    savesCount: 1,
    updatedAt: pastTs(1000),
  });
  await assertSucceeds(saveBatch.commit());

  // Comment create & public comment list
  await assertSucceeds(
    bobDb.collection("posts").doc("post1").collection("comments").doc("c1").set({
      postId: "post1",
      authorId: BOB_UID,
      authorUsername: "bob_k",
      text: "Amazing shot!",
      visibility: "public",
      createdAt: pastTs(1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("posts").doc("post1").collection("comments").where("visibility", "==", "public").get()
  );

  // Share increment succeeds
  await assertSucceeds(
    bobDb.collection("posts").doc("post1").update({
      sharesCount: 1,
      updatedAt: pastTs(1000),
    })
  );

  // Bob cannot delete Alice's post
  await assertFails(bobDb.collection("posts").doc("post1").delete());
});

test("Atomic follow / unfollow syncs followersCount and notifies target", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).set(makePublicProfile(ALICE_UID, "alice"))
  );
  await assertSucceeds(
    bobDb.collection("public_profiles").doc(BOB_UID).set(makePublicProfile(BOB_UID, "bob_k"))
  );

  // Spoofed follow count increment fails without follow edge
  await assertFails(
    bobDb.collection("public_profiles").doc(ALICE_UID).update({
      followersCount: 1,
      updatedAt: pastTs(1000),
    })
  );

  // Atomic follow batch succeeds
  const followBatch = bobDb.batch();
  followBatch.set(bobDb.collection("follows").doc(`${BOB_UID}_${ALICE_UID}`), {
    followerId: BOB_UID,
    followingId: ALICE_UID,
    createdAt: pastTs(1000),
  });
  followBatch.update(bobDb.collection("public_profiles").doc(ALICE_UID), {
    followersCount: 1,
    updatedAt: pastTs(1000),
  });
  followBatch.update(bobDb.collection("public_profiles").doc(BOB_UID), {
    followingCount: 1,
    updatedAt: pastTs(1000),
  });
  await assertSucceeds(followBatch.commit());

  // Notification to Alice by Bob succeeds; self-spam fails
  await assertSucceeds(
    bobDb.collection("users").doc(ALICE_UID).collection("notifications").doc("n1").set({
      recipientId: ALICE_UID,
      actorId: BOB_UID,
      actorUsername: "bob_k",
      type: "follow",
      message: "started following you",
      seen: false,
      createdAt: pastTs(1000),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).collection("notifications").doc("n2").set({
      recipientId: BOB_UID,
      actorId: BOB_UID,
      actorUsername: "bob_k",
      type: "follow",
      message: "self spam",
      seen: false,
      createdAt: pastTs(1000),
    })
  );

  // Non-existent follow doc get check for owner does not fail
  await assertSucceeds(aliceDb.collection("follows").doc(`${ALICE_UID}_${BOB_UID}`).get());
});

test("Reports & admin moderation dashboard protection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  await assertSucceeds(aliceDb.collection("posts").doc("post1").set(makePost(ALICE_UID, "alice")));
  await assertSucceeds(
    bobDb.collection("reports").doc("r1").set({
      reporterId: BOB_UID,
      targetType: "post",
      targetId: "post1",
      targetLabel: "Golden hour over Kyoto",
      reason: "Spam or misleading content",
      status: "open",
      createdAt: pastTs(1000),
      updatedAt: pastTs(1000),
    })
  );

  // Regular users cannot read others' reports or list all reports
  await assertFails(aliceDb.collection("reports").doc("r1").get());
  await assertFails(bobDb.collection("reports").get());
  await assertSucceeds(bobDb.collection("reports").where("reporterId", "==", BOB_UID).get());

  // Regular user cannot resolve report or remove another user's post
  await assertFails(
    bobDb.collection("reports").doc("r1").update({
      status: "resolved",
      updatedAt: pastTs(500),
    })
  );
  await assertFails(
    bobDb.collection("posts").doc("post1").update({
      visibility: "removed",
      updatedAt: pastTs(500),
    })
  );

  // Admin can list all reports, resolve report, and remove post
  await assertSucceeds(adminDb.collection("reports").get());
  await assertSucceeds(
    adminDb.collection("reports").doc("r1").update({
      status: "resolved",
      updatedAt: pastTs(500),
    })
  );
  await assertSucceeds(
    adminDb.collection("posts").doc("post1").update({
      visibility: "removed",
      updatedAt: pastTs(500),
    })
  );
});

test("Direct messages: participant-only threads, messages, and filtered queries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext("carolUid999").firestore();
  const convId = [ALICE_UID, BOB_UID].sort().join("_");
  const participants = [ALICE_UID, BOB_UID].sort();

  // Alice creates conversation and sends first message
  await assertSucceeds(
    aliceDb.collection("conversations").doc(convId).set({
      participantIds: participants,
      lastMessageText: "Hey Bob!",
      lastSenderId: ALICE_UID,
      lastMessageAt: pastTs(2000),
      createdAt: pastTs(2000),
      updatedAt: pastTs(2000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("conversations").doc(convId).collection("messages").doc("m1").set({
      conversationId: convId,
      senderId: ALICE_UID,
      participantIds: participants,
      text: "Hey Bob!",
      createdAt: pastTs(2000),
    })
  );

  // Filtered participant queries succeed for Alice & Bob
  await assertSucceeds(
    bobDb.collection("conversations").where("participantIds", "array-contains", BOB_UID).get()
  );
  await assertSucceeds(
    bobDb.collection("conversations").doc(convId).collection("messages")
      .where("participantIds", "array-contains", BOB_UID).get()
  );

  // Bob can reply
  await assertSucceeds(
    bobDb.collection("conversations").doc(convId).collection("messages").doc("m2").set({
      conversationId: convId,
      senderId: BOB_UID,
      participantIds: participants,
      text: "Hey Alice, awesome reel!",
      createdAt: pastTs(1000),
    })
  );

  // Unfiltered or outsider access is strictly denied
  await assertFails(carolDb.collection("conversations").doc(convId).get());
  await assertFails(carolDb.collection("conversations").get());
  await assertFails(carolDb.collection("conversations").doc(convId).collection("messages").doc("m1").get());
  await assertFails(carolDb.collection("conversations").doc(convId).collection("messages").get());
  const carolSnap = await assertSucceeds(
    carolDb.collection("conversations").doc(convId).collection("messages")
      .where("participantIds", "array-contains", "carolUid999").get()
  );
  if (carolSnap.size !== 0) throw new Error(`Expected 0 leaked messages, got ${carolSnap.size}`);
  await assertFails(
    carolDb.collection("conversations").doc(convId).collection("messages").doc("m3").set({
      conversationId: convId,
      senderId: "carolUid999",
      participantIds: participants,
      text: "Intrusion attempt",
      createdAt: pastTs(500),
    })
  );
});

test("Settings preferences, private-account post enforcement, blocked users, and device sessions", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext("carolUid999").firestore();

  // Setup Alice & Bob private user docs + public profiles
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(makePrivateUser(ALICE_UID, "alice", "alice@example.com"))
  );
  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).set(makePublicProfile(ALICE_UID, "alice"))
  );

  // Alice updates notification, privacy, media, theme, and account type preferences
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      dateOfBirth: "1998-05-14",
      accountPrivacy: "private",
      pauseAllNotifications: true,
      notifyLikes: false,
      notifyComments: true,
      notifyFollowers: true,
      notifyDirectMessages: true,
      notifyStoryReplies: false,
      notifyLiveVideos: false,
      savedLoginEnabled: false,
      messageRequestsPolicy: "following",
      tagsPolicy: "following",
      mentionsPolicy: "everyone",
      uploadHighestQuality: true,
      dataSaver: true,
      themeMode: "light",
      accountType: "business",
      businessCategory: "Photography",
      contactInfo: "hello@alice.studio",
      updatedAt: pastTs(1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).update({
      accountPrivacy: "private",
      accountType: "business",
      businessCategory: "Photography",
      contactInfo: "hello@alice.studio",
      updatedAt: pastTs(1000),
    })
  );

  // Invalid enum values are rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      themeMode: "neon_rainbow",
      updatedAt: pastTs(500),
    })
  );

  // Alice creates a private post
  await assertSucceeds(
    aliceDb.collection("posts").doc("priv1").set(
      makePost(ALICE_UID, "alice", { visibility: "private" })
    )
  );
  // Owner can read own private post & list own posts
  await assertSucceeds(aliceDb.collection("posts").doc("priv1").get());
  await assertSucceeds(aliceDb.collection("posts").where("authorId", "==", ALICE_UID).get());

  // Non-follower Bob and Carol CANNOT read Alice's private post
  await assertFails(bobDb.collection("posts").doc("priv1").get());
  await assertFails(carolDb.collection("posts").doc("priv1").get());

  // Once Bob follows Alice, Bob CAN read Alice's private post directly
  await assertSucceeds(
    bobDb.collection("follows").doc(`${BOB_UID}_${ALICE_UID}`).set({
      followerId: BOB_UID,
      followingId: ALICE_UID,
      createdAt: pastTs(1000),
    })
  );
  await assertSucceeds(bobDb.collection("posts").doc("priv1").get());
  // Carol still CANNOT read it
  await assertFails(carolDb.collection("posts").doc("priv1").get());

  // Author cannot restore a post removed by admin
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("posts").doc("mod_removed").set(
      makePost(ALICE_UID, "alice", { visibility: "removed" })
    );
  });
  await assertFails(
    aliceDb.collection("posts").doc("mod_removed").update({
      visibility: "public",
      updatedAt: pastTs(500),
    })
  );

  // Blocked accounts are strictly owner-only
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("blocked_users").doc("carolUid999").set({
      ownerId: ALICE_UID,
      blockedUserId: "carolUid999",
      blockedUsername: "carol",
      blockedDisplayName: "Carol Park",
      createdAt: pastTs(1000),
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("blocked_users").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("blocked_users").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("blocked_users").doc("carolUid999").delete());

  // Device sessions are strictly owner-only
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sessions").doc("sess_1").set({
      userId: ALICE_UID,
      deviceName: "Pixel 8 Pro",
      platform: "Android",
      revoked: false,
      lastActiveAt: pastTs(1000),
      createdAt: pastTs(1000),
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("sessions").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("sessions").get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sessions").doc("sess_1").update({
      revoked: true,
      lastActiveAt: pastTs(500),
    })
  );
});


