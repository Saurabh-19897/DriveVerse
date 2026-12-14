const assert = require("node:assert/strict");
const { after, test } = require("node:test");
const { deleteApp, initializeApp } = require("firebase/app");
const {
  connectAuthEmulator,
  createUserWithEmailAndPassword,
  deleteUser,
  EmailAuthProvider,
  getAuth,
  reauthenticateWithCredential,
  sendEmailVerification,
  sendPasswordResetEmail,
  signInWithEmailAndPassword,
  signOut,
  updateProfile,
} = require("firebase/auth");

const projectId = "demo-driveverse";
const app = initializeApp({
  apiKey: "demo-api-key",
  authDomain: "localhost",
  projectId,
  appId: "1:1234567890:web:phase04test",
}, `phase04-auth-${process.pid}`);
const auth = getAuth(app);
connectAuthEmulator(auth, "http://127.0.0.1:9099", { disableWarnings: true });

after(async () => {
  if (auth.currentUser) await deleteUser(auth.currentUser).catch(() => {});
  await deleteApp(app);
});

test("Auth Emulator supports registration, verification, reset, reauthentication and deletion", async () => {
  const email = `phase04-${process.pid}-${Date.now()}@example.test`;
  const password = "Test-only-Password-482!";
  const created = await createUserWithEmailAndPassword(auth, email, password);
  const uid = created.user.uid;
  assert.ok(uid.length > 0);

  await updateProfile(created.user, { displayName: "Synthetic Driver" });
  await sendEmailVerification(created.user);
  assert.equal(auth.currentUser.emailVerified, false);
  assert.equal(auth.currentUser.displayName, "Synthetic Driver");

  await sendPasswordResetEmail(auth, email);
  await signOut(auth);

  await assert.rejects(
    signInWithEmailAndPassword(auth, email, "incorrect-test-password"),
    (error) => ["auth/invalid-credential", "auth/wrong-password"].includes(error.code),
  );

  const signedIn = await signInWithEmailAndPassword(auth, email, password);
  assert.equal(signedIn.user.uid, uid);
  await reauthenticateWithCredential(signedIn.user, EmailAuthProvider.credential(email, password));
  await deleteUser(signedIn.user);
  assert.equal(auth.currentUser, null);
});
