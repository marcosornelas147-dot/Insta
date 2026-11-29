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

test("Unauthenticated user: cannot read or write posts, profiles, or stories", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("posts").where("visibility", "==", "public").get());
  await assertFails(unauthDb.collection("stories").where("visibility", "==", "public").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("posts").doc("post_1").set({
      authorId: ALICE_UID,
      authorUsername: "alice",
      authorDisplayName: "Alice",
      caption: "Hello",
      category: "Geral",
      filterName: "NORMAL",
      visibility: "public",
      likesCount: 0,
      commentsCount: 0,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner-only private profile: owner read/write succeeds, cross-user denied, ghost fields rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_luz",
      displayName: "Alice Luz",
      bio: "Fotografia e café",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bio: "Nova bio",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ bio: "Hacked" }));

  // Ghost field & immutable createdAt mutation rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Posts: valid Kotlin create, partial update, atomic like batch, comments, and negative bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // Create valid post (no @DocumentId id field)
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").set({
      authorId: ALICE_UID,
      authorUsername: "alice_luz",
      authorDisplayName: "Alice Luz",
      caption: "Pôr do sol incrível",
      location: "Rio de Janeiro",
      category: "Viagem",
      presetKey: "sunset_beach",
      filterName: "QUENTE",
      visibility: "public",
      likesCount: 0,
      commentsCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject @DocumentId 'id' inside payload
  await assertFails(
    aliceDb.collection("posts").doc("post_bad_id").set({
      id: "post_bad_id",
      authorId: ALICE_UID,
      authorUsername: "alice_luz",
      authorDisplayName: "Alice Luz",
      caption: "Teste",
      category: "Geral",
      filterName: "NORMAL",
      visibility: "public",
      likesCount: 0,
      commentsCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("posts").doc("post_future").set({
      authorId: ALICE_UID,
      authorUsername: "alice_luz",
      authorDisplayName: "Alice Luz",
      caption: "Futuro",
      category: "Geral",
      filterName: "NORMAL",
      visibility: "public",
      likesCount: 0,
      commentsCount: 0,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Author can update caption
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").update({
      caption: "Legenda editada",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Non-author cannot edit caption or delete
  await assertFails(
    bobDb.collection("posts").doc("post_1").update({
      caption: "Roubado",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDb.collection("posts").doc("post_1").delete());

  // Non-atomic likesCount increment without likes/{uid} fails
  await assertFails(
    bobDb.collection("posts").doc("post_1").update({
      likesCount: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Atomic like batch succeeds for Bob
  const likeBatch = bobDb.batch();
  likeBatch.set(bobDb.collection("posts").doc("post_1").collection("likes").doc(BOB_UID), {
    userId: BOB_UID,
    createdAt: new Date(Date.now() - 500),
  });
  likeBatch.update(bobDb.collection("posts").doc("post_1"), {
    likesCount: 1,
    updatedAt: new Date(Date.now() - 500),
  });
  await assertSucceeds(likeBatch.commit());

  // Atomic unlike batch succeeds for Bob
  const unlikeBatch = bobDb.batch();
  unlikeBatch.delete(bobDb.collection("posts").doc("post_1").collection("likes").doc(BOB_UID));
  unlikeBatch.update(bobDb.collection("posts").doc("post_1"), {
    likesCount: 0,
    updatedAt: new Date(Date.now() - 300),
  });
  await assertSucceeds(unlikeBatch.commit());

  // Comment + increment batch succeeds
  const commentBatch = bobDb.batch();
  commentBatch.set(bobDb.collection("posts").doc("post_1").collection("comments").doc("c_1"), {
    postId: "post_1",
    authorId: BOB_UID,
    authorUsername: "bob_foto",
    text: "Foto linda!",
    visibility: "public",
    createdAt: new Date(Date.now() - 200),
  });
  commentBatch.update(bobDb.collection("posts").doc("post_1"), {
    commentsCount: 1,
    updatedAt: new Date(Date.now() - 200),
  });
  await assertSucceeds(commentBatch.commit());

  // Filtered Kotlin queries succeed; unfiltered list query fails
  await assertSucceeds(bobDb.collection("posts").where("visibility", "==", "public").get());
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").collection("comments").where("visibility", "==", "public").get()
  );
  await assertFails(bobDb.collection("posts").get());

  // Author can delete own post
  await assertSucceeds(aliceDb.collection("posts").doc("post_1").delete());
});

test("User subcollections (liked_posts, saved_posts, following) & stories enforce strict ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_posts").doc("showcase_1").set({
      postId: "showcase_1",
      createdAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("following").doc("marina_luz").set({
      targetUserId: "marina_luz",
      targetUsername: "marina.luz",
      createdAt: now,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("saved_posts").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("following").get());

  await assertSucceeds(
    aliceDb.collection("stories").doc("story_1").set({
      authorId: ALICE_UID,
      authorUsername: "alice_luz",
      caption: "Bom dia!",
      presetKey: "coffee_studio",
      visibility: "public",
      createdAt: now,
    })
  );
  await assertSucceeds(bobDb.collection("stories").where("visibility", "==", "public").get());
  await assertFails(bobDb.collection("stories").doc("story_1").delete());
});
