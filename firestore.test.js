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

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user cannot access workspaces", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("workspaces").doc("primary").get()
  );
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("workspaces").doc("primary").set({
      userId: ALICE_UID,
      schemaVersion: 1,
      payloadJson: "{}",
      pipelineCount: 0,
      shortlistCount: 0,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create, read, list, update, and delete workspace snapshot", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ref = alice.collection("users").doc(ALICE_UID).collection("workspaces").doc("primary");
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    ref.set({
      userId: ALICE_UID,
      schemaVersion: 1,
      payloadJson: '{"version":1}',
      pipelineCount: 3,
      shortlistCount: 2,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(ref.get());
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("workspaces").get());

  await assertSucceeds(
    ref.update({
      payloadJson: '{"version":1,"updated":true}',
      pipelineCount: 4,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    ref.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject shadow ghost field
  await assertFails(
    ref.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(ref.delete());
});

test("Cross-user access is strictly denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(BOB_UID).collection("workspaces").doc("primary").set({
      userId: BOB_UID,
      schemaVersion: 1,
      payloadJson: '{"secret":true}',
      pipelineCount: 1,
      shortlistCount: 0,
      createdAt: new Date(Date.now() - 5000),
      updatedAt: new Date(Date.now() - 5000),
    });
  });

  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    alice.collection("users").doc(BOB_UID).collection("workspaces").doc("primary").get()
  );
  await assertFails(
    alice.collection("users").doc(BOB_UID).collection("workspaces").get()
  );
  await assertFails(
    alice.collection("users").doc(BOB_UID).collection("workspaces").doc("primary").update({
      payloadJson: '{"hacked":true}',
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
