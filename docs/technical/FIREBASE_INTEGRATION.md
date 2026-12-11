# Firebase Phase 03 Integration

Status: local Android/emulator integration and rules exist. Local project ID, project number, RTDB hostname and the `com.driveverse.app` registration match the target configuration. Firebase Console last confirmed Spark earlier on 2026-12-09; outbound DNS failure prevented refreshing console/API access in the current review. Firebase Emulator Suite rules pass 5/5. The current `FIREBASE_SERVICE_ACCOUNT_JSON` value is an empty JSON object, so service-account identity, OAuth and effective IAM permissions cannot be verified. No live Firebase resource was changed.

## Android SDKs and build variants

The Version Catalog uses Firebase BoM `35.2.0`, Google Services plugin `4.6.0` and Crashlytics plugin `3.0.8`. Auth, Realtime Database, Messaging and Crashlytics versions are managed by the BoM; standalone deprecated KTX modules are not added.

`android/app/google-services.json` is a local ignored file. The Gradle script validates that a matching Android registration exists for `com.driveverse.app` before applying Firebase plugins. Debug builds default to Firebase Auth and RTDB emulators at `10.0.2.2:9099` and `10.0.2.2:9000`, with the safe `demo-driveverse` project ID. Release Firebase stays disabled unless `firebase.useLive=true`, emulator mode is false, and `firebase.projectId` matches the registration. Crashlytics remains off unless explicitly opted in for a non-emulator build. The Google services file is public client configuration, never authorization.

Copy `android/local.properties.example` to `android/local.properties`; set `sdk.dir` and local emulator host/ports. Do not overwrite an existing file. Keep `firebase.useEmulators=true` for local development. Root `.env` is not read by Gradle; add only the public values listed in `deployment/CLOUD_CONFIGURATION.md` to local properties when needed. No client secret is needed.

## Authentication foundation

`AuthRepository` exposes Firebase auth state, current user, ID token/refresh, email/password sign-in, Google ID-token sign-in through Credential Manager, password reset and sign-out. `FirebaseAuthRepository` maps Firebase error codes and treats optional Supabase role provisioning failure as a nonfatal Firebase session. It does not implement Phase 04 screens, account creation/profile flows or account deletion.

The local Google sign-in adapter requires a matching web OAuth client ID in the Firebase client config. Configure email/password and Google providers only when the confirmed project is available; SMS is prohibited. Firebase auth network and provider state have not been tested against a live project.

## RTDB foundation and security

`firebase.json` configures Auth emulator port 9099 and RTDB emulator port 9000; `.firebaserc` points only at `demo-driveverse`. `firebase/database.rules.json` denies all paths at the root. The only writable/readable path is `/deviceTokens/{uid}/{deviceKey}`, where the authenticated UID must match the path. Rules validate token length, platform, timestamp and exact fields. The client also checks its current Firebase UID. Every future trip/business path remains locked; no trip membership or leader rule is claimed implemented.

The Android RTDB adapter provides connection state, server timestamps, own-token CRUD, own-token listener lifecycle, snapshot parsing and offline persistence. Rules tests cover unauthenticated access, valid own-token CRUD, cross-user access, malformed/stale/extra fields and locked trip paths.

Run from `firebase/` after installing its dependencies:

```powershell
npm install
npm test
```

The script executes Auth and RTDB emulator tests under the `demo-driveverse` alias; it cannot target a live project.

## FCM and Crashlytics

FCM token registration requires an authenticated user, Android notifications enabled, and at least one app notification category explicitly enabled. Tokens are stored only at the signed-in user's RTDB path and removed on sign-out. The service uses generic lock-screen text, validates category/event ID, deduplicates events, creates category channels and maps only to whitelisted internal destinations. Permission requests are explicit; no prompt is automatically shown. FCM is best-effort, not an emergency transport.

The development test sender is a Supabase Edge Function. It requires an allowlisted Firebase UID and reads/sends only that UID's Android device tokens; request fields cannot choose a recipient. The read uses the verified caller's Firebase ID token and RTDB UID rules, not a service-account RTDB token. The local allowlist contains one UID, Deno tests verify allowlist/self-only behavior, and the local endpoint returned 401 without Firebase authentication. Local Function serving with the explicit env file passed. No real test notification was sent because the service-account JSON is empty and no intended development device/token was available.

Crashlytics collection is disabled by default and cannot be enabled in emulator builds. The reporter drops exception messages/causes and records only an opt-in sanitized stack trace. No production crash was induced.

## Free-tier and deployment limits

Firebase Spark RTDB documents 1 GB storage, 10 GB/month downloads and 100 concurrent connections; usage caps can interrupt shared features. Firebase Auth availability/limits and Firebase product eligibility should be rechecked before release. FCM is best-effort and Crashlytics/App Distribution terms can change. No billing account, Blaze upgrade, Firebase Cloud Function or Firebase Cloud Storage is allowed.

Before live deployment, confirm the exact project ID, ownership and Spark plan; inspect the existing rules/database; verify applicable emulator tests; and check FCM/Auth provider settings. Those prerequisites are currently unresolved, so no cloud deployment has been performed.
