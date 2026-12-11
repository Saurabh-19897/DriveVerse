const assert = require("node:assert/strict");
const fs = require("node:fs");
const path = require("node:path");
const { after, beforeEach, test } = require("node:test");
const { initializeTestEnvironment, assertFails, assertSucceeds } = require("@firebase/rules-unit-testing");
const { get, ref, remove, set } = require("firebase/database");

const projectId = "demo-driveverse";
let testEnvironment;

beforeEach(async () => {
  if (!testEnvironment) {
    const rules = fs.readFileSync(path.join(__dirname, "..", "database.rules.json"), "utf8");
    testEnvironment = await initializeTestEnvironment({
      projectId,
      database: { host: "127.0.0.1", port: 9000, rules },
    });
  }
  await testEnvironment.clearDatabase();
});

after(async () => {
  await testEnvironment?.cleanup();
});

function validRegistration() {
  return {
    token: "synthetic-fcm-token-for-rules-tests",
    platform: "android",
    updatedAt: Date.now(),
  };
}

test("denies unauthenticated token reads and writes", async () => {
  const database = testEnvironment.unauthenticatedContext().database();
  const target = ref(database, "deviceTokens/alice/device_1");

  await assertFails(get(target));
  await assertFails(set(target, validRegistration()));
});

test("allows a user to register and remove their own valid token", async () => {
  const database = testEnvironment.authenticatedContext("alice").database();
  const target = ref(database, "deviceTokens/alice/device_1");

  await assertSucceeds(set(target, validRegistration()));
  await assertSucceeds(get(target));
  await assertSucceeds(remove(target));
});

test("denies writes and reads across user ownership", async () => {
  const database = testEnvironment.authenticatedContext("alice").database();
  const target = ref(database, "deviceTokens/bob/device_1");

  await assertFails(set(target, validRegistration()));
  await assertFails(get(target));
});

test("rejects missing, oversized, stale and unexpected token fields", async () => {
  const database = testEnvironment.authenticatedContext("alice").database();
  const target = ref(database, "deviceTokens/alice/device_1");
  const base = validRegistration();

  await assertFails(set(target, { platform: "android", updatedAt: base.updatedAt }));
  await assertFails(set(target, { ...base, token: "" }));
  await assertFails(set(target, { ...base, updatedAt: 1 }));
  await assertFails(set(target, { ...base, privileged: true }));
  await assertFails(set(target, { ...base, platform: "ios" }));
});

test("keeps future business paths locked even for authenticated users", async () => {
  const database = testEnvironment.authenticatedContext("alice").database();
  const trip = ref(database, "trips/trip_1/meta");

  await assertFails(get(trip));
  await assertFails(set(trip, { leaderUid: "alice" }));
});
