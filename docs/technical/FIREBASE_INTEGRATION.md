# Firebase Phase 03 Integration

Status refreshed 2026-12-12: Firebase project `driveverse-2bc26` is on Spark with Email/Password and Google providers enabled. The Android package registration, debug certificate fingerprint, Android OAuth client and web OAuth client match. The current hosted debug APK selects live Firebase (`FIREBASE_USE_EMULATORS=false`) and was installed and launched on a connected `SM-S918B`. The owner confirmed completing sign-in on the device before the notification accordion smoke test; the provider and account identifier were not recorded. Firebase emulator rules passed 6/6. The ignored local service-account JSON is project-matched; a non-disclosing OAuth exchange succeeded and effective `firebaseauth.users.get`, `firebaseauth.users.update`, and `cloudmessaging.messages.create` permissions were confirmed without grants. The approved Firebase project ID and service-account credential are configured for the hosted Supabase functions; valid-token function runtime remains unverified. No Firebase resource or IAM grant was changed.

## Android SDKs and build variants

The Version Catalog uses Firebase BoM `35.2.0`, Google Services plugin `4.6.0` and Crashlytics plugin `3.0.8`. Auth, Realtime Database, Messaging and Crashlytics versions are managed by the BoM; standalone deprecated KTX modules are not added.

`android/app/google-services.json` is a local ignored file. The Gradle script validates that a matching Android registration exists for `com.driveverse.app` before applying Firebase plugins. Debug builds default to Firebase Auth and RTDB emulators at `10.0.2.2:9099` and `10.0.2.2:9000`, with the safe `demo-driveverse` project ID. Release Firebase stays disabled unless `firebase.useLive=true`, emulator mode is false, and `firebase.projectId` matches the registration. Crashlytics remains off unless explicitly opted in for a non-emulator build. The Google services file is public client configuration, never authorization.

Copy `android/local.properties.example` to `android/local.properties`; set `sdk.dir` and local emulator host/ports. Do not overwrite an existing file. Keep `firebase.useEmulators=true` for local development. Root `.env` is not read by Gradle; add only the public values listed in `deployment/CLOUD_CONFIGURATION.md` to local properties when needed. No client secret is needed.

## Authentication foundation

`AuthRepository` exposes Firebase auth state, current user, ID token/refresh, email/password registration/sign-in, Google ID-token sign-in through Credential Manager, email verification/reload, password reset, reauthentication, account deletion and sign-out. `FirebaseAuthRepository` maps Firebase error codes and treats optional Supabase role provisioning failure as a nonfatal Firebase session. The Phase 04 Profile destination uses these operations; profile/settings/contact rows remain in UID-scoped Room. Auth emulator registration, password reset, reauthentication and deletion test source is in `firebase/tests/auth.emulator.test.cjs`.

### Login steps for the inspected debug APK

The current artifact `android/app/build/outputs/apk/debug/app-debug.apk` has `FIREBASE_USE_EMULATORS=false` and targets live Firebase project `driveverse-2bc26`. It is installed and launches on `SM-S918B` (package `com.driveverse.app`). The owner completed sign-in on the device; the provider and account identifier were not captured.

1. Open DriveVerse. Complete onboarding if prompted, then tap the **Profile** tab.
2. In **Your DriveVerse account**, enter the existing Phase 03 development account's email and password, then tap **Sign in**. This account is usable when it was created in the live `driveverse-2bc26` project.
3. If that account was created only in the local `demo-driveverse` emulator, it does not exist in the live project; use **Create a new account** to create a separate live development account instead.
4. For Google, tap **Continue with Google** and select the Google account you want to use. For password recovery, tap **Forgot password?** and enter the account email.

The checked APK does not require a separate emulator account. No password, access token or authentication credential is included in this document.

For server-side session checks, Firebase requires an Auth backend lookup to detect revoked ID tokens; Identity Platform `accounts.lookup` requires `firebaseauth.users.get` and documents `disabled` and `validSince` response fields. Firebase Admin treats omitted `disabled` as enabled and omitted `validSince` as no available revocation boundary. When present, `validSince` is seconds since the Unix epoch, as is token `auth_time`; a session is revoked only when `auth_time` is strictly before the boundary. The implementation fails closed for malformed present fields. See [Firebase session management](https://firebase.google.com/docs/auth/admin/manage-sessions), [accounts.lookup](https://docs.cloud.google.com/identity-platform/docs/reference/rest/v1/accounts/lookup), [Firebase Admin UserRecord](https://github.com/firebase/firebase-admin-node/blob/main/src/auth/user-record.ts), and the [Admin SDK check-revoked tests](https://github.com/firebase/firebase-admin-node/blob/main/test/unit/auth/auth.spec.ts).

The local Google sign-in adapter obtains `default_web_client_id` from the Google Services resources and requests a Google ID token through Credential Manager. The web and Android OAuth clients match the registered package/debug certificate, and the Google provider is enabled in the live project. Configuration is present; the provider used during the owner-confirmed device sign-in was not recorded, so Google-specific sign-in remains unverified. Email/Password is enabled in Firebase for the same project. SMS is prohibited.

## RTDB foundation and security

`firebase.json` configures Auth emulator port 9099 and RTDB emulator port 9000; `.firebaserc` points only at `demo-driveverse`. `firebase/database.rules.json` denies all paths at the root. The only writable/readable path is `/deviceTokens/{uid}/{deviceKey}`, where the authenticated UID must match the path. Rules validate token length, platform, timestamp and exact fields. The client also checks its current Firebase UID. Every future trip/business path remains locked; no trip membership or leader rule is claimed implemented.

The Android RTDB adapter provides connection state, server timestamps, own-token CRUD, own-token listener lifecycle, snapshot parsing and offline persistence. Rules tests cover unauthenticated access, valid own-token CRUD, cross-user access, malformed/stale/extra fields and locked trip paths.

### Phase 05 vehicle configuration

M1 vehicle data is stored only in Room. Firebase Auth supplies the signed-in UID; there is no Phase 05 RTDB path, Firebase Storage bucket, rule change, Firebase Console action or cloud sync requirement. Existing RTDB business-path denial must stay unchanged. Firebase is not a vehicle record authority.

Run from `firebase/` after installing its dependencies:

```powershell
npm install
npm test
```

The script executes Auth and RTDB emulator tests under the `demo-driveverse` alias; it cannot target a live project.

## FCM and Crashlytics

FCM token registration requires an authenticated user, Android notifications enabled, and at least one app notification category explicitly enabled. Tokens are stored only at the signed-in user's RTDB path and removed on sign-out. The service uses generic lock-screen text, validates category/event ID, deduplicates events, creates category channels and maps only to whitelisted internal destinations. Permission requests are explicit; no prompt is automatically shown. FCM is best-effort, not an emergency transport.

The development test sender is a Supabase Edge Function. It requires an allowlisted Firebase UID and reads/sends only that UID's Android device tokens; request fields cannot choose a recipient. The read uses the verified caller's Firebase ID token and RTDB UID rules, not a service-account RTDB token. The local allowlist contains one UID, Deno tests verify allowlist/self-only behavior, and the local endpoint returned 401 without Firebase authentication. The ignored local service-account JSON passed a non-disclosing OAuth exchange and its required effective permissions were verified without grants. The current device smoke test did not enable a notification category, grant notification permission, register/remove a token, or send a notification. No real test notification was sent.

Crashlytics collection is disabled by default and cannot be enabled in emulator builds. The reporter drops exception messages/causes and records only an opt-in sanitized stack trace. No production crash was induced.

## Free-tier and deployment limits

Firebase Spark RTDB documents 1 GB storage, 10 GB/month downloads and 100 concurrent connections; usage caps can interrupt shared features. Firebase Auth availability/limits and Firebase product eligibility should be rechecked before release. FCM is best-effort and Crashlytics/App Distribution terms can change. No billing account, Blaze upgrade, Firebase Cloud Function or Firebase Cloud Storage is allowed.

Before any future Firebase deployment, reconfirm the exact project ID and Spark plan, inspect existing rules/database, verify applicable emulator tests, and check required IAM permissions. The Phase 04 Supabase deployment is recorded in `docs/deployment/CLOUD_CONFIGURATION.md`; this work changed no Firebase project resources. The owner confirmed completing an interactive sign-in during the current device session, but the provider was not recorded. Password recovery, reauthentication, deletion, authenticated function requests and notification delivery remain unverified.
