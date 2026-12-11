# Master Progress Tracker

Phase 03 is **COMPLETE as of 2026-12-11**, per the project owner's status. The approved local Firebase/Supabase and Android integration foundations and their recorded local verification are complete. This status does not claim live cloud deployment or end-to-end live verification: Firebase/Supabase plan status was last confirmed read-only on 2026-12-09, and outbound DNS prevented refreshing those checks. No live project resources were deployed or modified. Business-feature statuses remain controlled by the stable Feature IDs below.

## Phase tracking

| Phase | Status | Evidence / remaining work |
|---|---|---|
| 01 — Documentation and repository foundation | Documentation baseline present locally | Canonical documentation and traceability exist. GitHub owner/URL and remote setup remain unresolved in the legacy progress record. |
| 02 — Android foundation and design system | IMPLEMENTED | Android foundation and five-tab Compose design system are in `android/`. `assembleDebug`, `testDebugUnitTest`, `lintDebug`, and `compileDebugAndroidTestKotlin` passed. Instrumentation tests were not run because no emulator or device was available. No Firebase/Supabase resources are configured. |
| 03 — Hybrid cloud integration and infrastructure foundation | COMPLETE (2026-12-11) | Project-owner completion status for the approved local integration foundation. The current Deno suite passes 30/30 and all four Edge Function entrypoints type-check; dated local test evidence and limitations are recorded below. Live Firebase identity/IAM, current hosted plan checks, real-token validation and device FCM delivery remain unverified. No remote deployment or cloud mutation occurred; live use remains subject to the deployment gate. |

Phase 02 screens use identifiable preview data and Phase 03 adds integration seams only. Feature IDs below retain their existing statuses unless separately evidenced and explicitly in scope; Phase 04 business flows remain NOT STARTED.

### Phase 03 verification record — 2026-12-09

- `deno check` passed for all four Edge Function entrypoints. Fixed two strict TypeScript errors: the route limiter dependency now uses the actual scope union, and private-storage copies upload bytes into an `ArrayBuffer` accepted by `fetch` without changing the payload.
- Supabase Edge Function suite: `deno task test` passed 26/26. In addition to JWT, request bounds, private-file and allowlist coverage, handler-level tests verify per-user and aggregate daily/per-minute caps, fail-closed quota configuration, route-cache reuse/expiry, and sanitized upstream HTTP 429 handling.
- Docker CLI and engine were available as version 29.10.1 when the installed Docker Desktop `resources\bin` directory was added to the process PATH. Supabase CLI 3.5.0 started the local stack; all ten Supabase containers reported `Up`. The local stack was not reset and no volume was deleted.
- `supabase test db` exited successfully against the local database; `supabase/tests/security.sql` declares and passes 13 pgTAP assertions. A zero-row local PostgREST request to `api_rate_limit_events` returned HTTP 200. Local platform status supplied `SUPABASE_URL`, `SUPABASE_SERVICE_ROLE_KEY`, and `SUPABASE_ANON_KEY` to the local stack; values were not added to files.
- `supabase functions serve --env-file supabase/functions/.env` served all four existing Edge Functions locally. Unauthenticated requests to all four returned HTTP 401. The local env file has the ORS key, bounded daily caps, project/database identifiers and one development UID, but `FIREBASE_SERVICE_ACCOUNT_JSON` is an empty JSON object and is not a usable credential.
- Firebase Auth/RTDB emulator rules passed 5/5 against `demo-driveverse`, covering unauthenticated denial, own-token CRUD, cross-user denial, malformed/stale/extra fields, and locked trip paths. Firebase Emulator Suite isolation was explicit in CLI output.
- Android Firebase project ID, project number and RTDB URL matched the target in local properties/root environment; Google Services JSON matched the Firebase project and registered `com.driveverse.app`. Supabase URL/ref/publishable key and map-style URL matched the local Android configuration. Values were not printed. Android debug assembly, 12/12 unit tests, and lint passed from a writable staged checkout using Gradle 9.4.1 and JDK 21. OneDrive denied build-output writes in the repository itself. The staged debug APK scan found no ORS key, service-account field/private-key marker, or Supabase service-role credential; generated BuildConfig had no server-secret fields and used `demo-driveverse`. No device/AVD was available for instrumentation or FCM delivery.
- `FIREBASE_DEV_UIDS` contains one syntactically valid development UID locally. Deno tests verify allowlist/self-only behavior, and the local notification endpoint denies unauthenticated calls. No FCM message was sent because no valid service-account credential or intended development device/token was available.
- IAM identity, the three required effective permissions, and direct/inherited grants remain unverified: the configured service-account JSON lacks `type`, target project ID, client email and private key. No IAM binding was changed. The Edge env file was loaded for local serving, but Firebase service-account operations cannot succeed until the valid dedicated credential is installed there.
- Outbound DNS failed for current Firebase Auth/RTDB and hosted Supabase PostgREST probes; Firebase CLI reauthentication also could not refresh its expired local user session. Firebase Spark and Supabase Free were confirmed read-only in the earlier same-day check, but plan status could not be refreshed in this run. No remote rules, SQL, bucket, function, secret, or notification was deployed or changed.
- Git ignore checks passed for `.env`, `supabase/functions/.env`, `android/local.properties`, `android/app/google-services.json`, build outputs and service-account paths; no sensitive-name file is tracked. Android source contains no server-only secret references, and ORS key access is confined to the Edge route provider. A raw local Supabase CLI status response can include generated localhost credentials; do not capture or paste that output.
- One CLI diagnostic response displayed generated local-only Supabase credentials in the tool transcript. They point to the local `127.0.0.1` stack; no hosted project credential was queried, written to repository files, included in Git or packaged in Android. No remote plan, billing, deployment or role change occurred.

### FCM verification attempt — 2026-12-09

- Google Services JSON identifies Firebase project `driveverse-2bc26` and contains the `com.driveverse.app` registration. The debug configuration currently enables the Firebase emulator and disables live Firebase; `.firebaserc` selects `demo-driveverse` for emulator use.
- ADB is installed, but `adb devices -l` could not enumerate devices because its server failed to start on port 5037 and alternate port 5039. Device connection/authorization and Android notification permissions are therefore unknown.
- A prior debug APK is present, but a fresh `:app:assembleDebug :app:testDebugUnitTest` could not start: the Gradle 9.4.1 distribution was not cached in the writable Gradle home and `services.gradle.org` failed DNS resolution. No fresh APK was installed.
- `FIREBASE_SERVICE_ACCOUNT_JSON` in the Edge Function environment is not a usable service-account credential. Its principal identity, required effective permissions (`firebaseauth.users.get`, `firebaseauth.users.update`, `cloudmessaging.messages.create`) and direct/inherited IAM grants remain unverified; no IAM was changed.
- Root `.env` and `supabase/functions/.env` each contain one syntactically valid development UID, but the two allowlists do not match. There is no authenticated device user to compare with the function's allowlist.
- FCM token registration and foreground/background delivery are implemented in source but were not device-verified. No device token was retrieved or printed. The local test sender currently sends category `MILESTONE`; Android renders “Trip milestone” and a generic body, not the requested test title/body.
- `deno task test` passed 26/26, including Firebase token validation, allowlist/self-scope checks and rule-checked lookup of only the caller's Android device tokens. This run did not make an unauthenticated HTTP request to a running Edge Function: Supabase CLI is unavailable and Docker API access was denied. The source handler authenticates before checking the UID allowlist; live runtime denial was not re-verified.
- No FCM HTTP v1 `validate_only` request or notification send occurred. The local Supabase stack did not start, the debug app was not installed, and the intended authenticated UID, token, notification permission and foreground/background receipt were not verified. Notification delivery is **NOT VERIFIED**.
- Firebase Spark and Supabase Free were not refreshed during this attempt. No billing, remote deployment, IAM change or Phase 04 work occurred.

### FCM validation-only contract fix — 2026-12-11

- Source review found that the old `test-notification` handler returned HTTP 400 for every non-empty JSON object after authentication. It did not expose a validation-only mode. FCM upstream failures were swallowed and returned as HTTP 503, so a 400 from that handler was a request-contract rejection, not an FCM invalid-token result. The exact live device request body was not captured, so this source-level diagnosis is consistent with the reported symptom but is not a reproduced live request.
- Added an exact `{"validate_only":true}` request mode while preserving `{}` for the existing test send. The server still reads the target token(s) only from the authenticated UID's RTDB path. Client token, UID, device-key, message, and recipient fields remain rejected. Validation sends the FCM HTTP v1 `validate_only: true` flag and returns no message to the device; see the [Firebase send method](https://firebase.google.com/docs/reference/fcm/rest/v1/projects.messages.send).
- Added sanitized FCM diagnostics containing the HTTP/API code, status, safe message, recognized detail type, FCM-specific code, and field paths. Registration tokens, bearer values, PEM blocks, and long token-like strings are redacted. Android's Edge Function adapter now constructs only `{"validate_only":true}` for registration validation.
- `deno task test` passed 30/30; `deno check` passed for all four Edge Function entrypoints; `deno fmt --check` passed for the changed Edge Function files. The added Android unit test and app build could not run: Gradle 9.4.1 is not cached, and `services.gradle.org` failed DNS resolution from a workspace-local Gradle home.
- Initial local Docker inspection showed the Supabase Edge runtime and local stack containers running. Its six inspected log lines included one test-notification mention, no HTTP 400/`invalid_request` line, and no FCM diagnostic; the reported failure was not reproduced in local logs. After the requested runtime restart, the Edge runtime no longer appeared in `docker ps -a`; the other local Supabase containers remained up and the function endpoint was unreachable. Supabase CLI is unavailable, so the function runtime could not be recreated through the project's normal local workflow.
- `adb devices -l` failed because the ADB daemon could not start on port 5037. The device's authenticated UID, current SDK token, notification permission, and receipt state could not be checked. In this checkout, `firebase.useEmulators` and `firebase.useLive` are unset; the debug build therefore defaults to `demo-driveverse` and keeps live Firebase off. No FCM verification UI/harness is present in the checked-in Android source; the client adapter exposes the new validation request only. No OAuth token exchange, FCM validation request, foreground/background notification, remote deployment, RTDB rule change, IAM change, billing change, or cloud data mutation occurred. FCM validation and delivery remain **NOT VERIFIED**; Android device access, local Edge runtime, and a working Gradle distribution are the remaining verification blockers.

### Phase 02 verification record — 2026-12-06

- Debug APK: `android/app/build/outputs/apk/debug/app-debug.apk` (`com.driveverse.app`).
- Five Android unit tests passed; lint passed with seven advisory warnings (newer tool/dependency versions and target SDK 36); instrumentation test sources compiled.
- No Android emulator or physical device was available, so instrumentation tests and on-device visual review remain outstanding.
- Cloud projects, credentials, Firebase rules, Supabase schema/functions/storage, and business features remain unconfigured and unimplemented.
- Local toolchain: Gradle 9.4.1, Android Gradle Plugin 9.2.0, compile SDK 37, target SDK 36, min SDK 26.

Allowed statuses: NOT STARTED, IN PROGRESS, IMPLEMENTED, TESTED, VERIFIED, BLOCKED, COMPLETE. Evidence is required before moving beyond NOT STARTED; phase-level COMPLETE status is recorded by the project owner.

| Feature ID | Module | Feature | Phase | Status |
|---|---|---|---:|---|
| USR-001 | User Management | Splash screen and onboarding | 4 | NOT STARTED |
| USR-002 | User Management | User registration and login | 4 | NOT STARTED |
| USR-003 | User Management | Email/password authentication | 4 | NOT STARTED |
| USR-004 | User Management | Google Sign-In | 4 | NOT STARTED |
| USR-005 | User Management | Password reset | 4 | NOT STARTED |
| USR-006 | User Management | User profile management | 4 | NOT STARTED |
| USR-007 | User Management | Profile photo | 4 | NOT STARTED |
| USR-008 | User Management | Emergency contacts | 4 | NOT STARTED |
| USR-009 | User Management | Notification preferences | 4 | NOT STARTED |
| USR-010 | User Management | Privacy settings | 4 | NOT STARTED |
| USR-011 | User Management | Account deletion | 4 | NOT STARTED |
| USR-012 | User Management | Logout | 4 | NOT STARTED |
| VEH-001 | Vehicle Management | Add and manage multiple vehicles | 5 | NOT STARTED |
| VEH-002 | Vehicle Management | Car and motorcycle profiles | 5 | NOT STARTED |
| VEH-003 | Vehicle Management | Vehicle specifications | 5 | NOT STARTED |
| VEH-004 | Vehicle Management | Registration and insurance details | 5 | NOT STARTED |
| VEH-005 | Vehicle Management | Vehicle document vault | 5 | NOT STARTED |
| VEH-006 | Vehicle Management | Fuel logs | 5 | NOT STARTED |
| VEH-007 | Vehicle Management | Mileage calculations | 5 | NOT STARTED |
| VEH-008 | Vehicle Management | Odometer tracking | 5 | NOT STARTED |
| VEH-009 | Vehicle Management | Service and maintenance records | 5 | NOT STARTED |
| VEH-010 | Vehicle Management | Service reminders | 5 | NOT STARTED |
| VEH-011 | Vehicle Management | Insurance renewal reminders | 5 | NOT STARTED |
| VEH-012 | Vehicle Management | PUC expiry reminders | 5 | NOT STARTED |
| VEH-013 | Vehicle Management | Maintenance expenses | 5 | NOT STARTED |
| VEH-014 | Vehicle Management | Vehicle history and statistics | 5 | NOT STARTED |
| TRP-001 | Trip Planning | Solo and group trips | 6 | NOT STARTED |
| TRP-002 | Trip Planning | Source and destination | 6 | NOT STARTED |
| TRP-003 | Trip Planning | Multiple waypoints | 6 | NOT STARTED |
| TRP-004 | Trip Planning | Route planning | 6 | NOT STARTED |
| TRP-005 | Trip Planning | Distance and estimated arrival time | 6 | NOT STARTED |
| TRP-006 | Trip Planning | Trip itinerary | 6 | NOT STARTED |
| TRP-007 | Trip Planning | Planned departure time | 6 | NOT STARTED |
| TRP-008 | Trip Planning | Estimated fuel consumption | 6 | NOT STARTED |
| TRP-009 | Trip Planning | Estimated fuel cost | 6 | NOT STARTED |
| TRP-010 | Trip Planning | Trip budget | 6 | NOT STARTED |
| TRP-011 | Trip Planning | Trip checklist | 6 | NOT STARTED |
| TRP-012 | Trip Planning | Saved trips | 6 | NOT STARTED |
| TRP-013 | Trip Planning | Trip history | 6 | NOT STARTED |
| TRP-014 | Trip Planning | Trip duplication | 6 | NOT STARTED |
| CNV-001 | Convoy Management | Create private convoys | 7 | NOT STARTED |
| CNV-002 | Convoy Management | Join using invitation codes | 7 | NOT STARTED |
| CNV-003 | Convoy Management | Join using QR codes | 7 | NOT STARTED |
| CNV-004 | Convoy Management | Trip leader assignment | 7 | NOT STARTED |
| CNV-005 | Convoy Management | Leader transfer | 7 | NOT STARTED |
| CNV-006 | Convoy Management | Member management | 7 | NOT STARTED |
| CNV-007 | Convoy Management | Vehicle assignment | 7 | NOT STARTED |
| CNV-008 | Convoy Management | Convoy member readiness | 7 | NOT STARTED |
| CNV-009 | Convoy Management | Start, pause, resume and complete trip | 7 | NOT STARTED |
| CNV-010 | Convoy Management | Remove or leave convoy | 7 | NOT STARTED |
| CNV-011 | Convoy Management | Convoy status dashboard | 7 | NOT STARTED |
| CNV-012 | Convoy Management | Arrival confirmation | 7 | NOT STARTED |
| CNV-013 | Convoy Management | Convoy activity history | 7 | NOT STARTED |
| GPS-001 | Live GPS Tracking | Real-time vehicle map | 8 | NOT STARTED |
| GPS-002 | Live GPS Tracking | Current vehicle location | 8 | NOT STARTED |
| GPS-003 | Live GPS Tracking | Vehicle speed | 8 | NOT STARTED |
| GPS-004 | Live GPS Tracking | Travel direction | 8 | NOT STARTED |
| GPS-005 | Live GPS Tracking | Distance between vehicles | 8 | NOT STARTED |
| GPS-006 | Live GPS Tracking | Distance travelled | 8 | NOT STARTED |
| GPS-007 | Live GPS Tracking | Distance remaining | 8 | NOT STARTED |
| GPS-008 | Live GPS Tracking | Individual vehicle ETA | 8 | NOT STARTED |
| GPS-009 | Live GPS Tracking | Last known location | 8 | NOT STARTED |
| GPS-010 | Live GPS Tracking | Location timestamps | 8 | NOT STARTED |
| GPS-011 | Live GPS Tracking | Vehicle online/offline status | 8 | NOT STARTED |
| GPS-012 | Live GPS Tracking | Route deviation alerts | 8 | NOT STARTED |
| GPS-013 | Live GPS Tracking | Vehicle separation alerts | 8 | NOT STARTED |
| GPS-014 | Live GPS Tracking | Configurable separation thresholds | 8 | NOT STARTED |
| GPS-015 | Live GPS Tracking | Automatic reconnection | 8 | NOT STARTED |
| GPS-016 | Live GPS Tracking | Adaptive location update frequency | 8 | NOT STARTED |
| GPS-017 | Live GPS Tracking | Location sharing controls | 8 | NOT STARTED |
| GPS-018 | Live GPS Tracking | Background tracking during active trips | 8 | NOT STARTED |
| GPS-019 | Live GPS Tracking | Battery optimization | 8 | NOT STARTED |
| MLS-001 | Milestone Management | Leader-configured milestones | 9 | NOT STARTED |
| MLS-002 | Milestone Management | Distance-based milestones | 9 | NOT STARTED |
| MLS-003 | Milestone Management | Location-based milestones | 9 | NOT STARTED |
| MLS-004 | Milestone Management | Custom milestones | 9 | NOT STARTED |
| MLS-005 | Milestone Management | Automatic completion detection | 9 | NOT STARTED |
| MLS-006 | Milestone Management | Individual vehicle progress | 9 | NOT STARTED |
| MLS-007 | Milestone Management | Group milestone progress | 9 | NOT STARTED |
| MLS-008 | Milestone Management | Milestone completion notifications | 9 | NOT STARTED |
| MLS-009 | Milestone Management | Milestone celebration animations | 9 | NOT STARTED |
| MLS-010 | Milestone Management | Achievement badges | 9 | NOT STARTED |
| MLS-011 | Milestone Management | Milestone history | 9 | NOT STARTED |
| PIT-001 | Smart Pit Stop Management | Leader-configured pit stop intervals | 9 | NOT STARTED |
| PIT-002 | Smart Pit Stop Management | Distance-based break reminders | 9 | NOT STARTED |
| PIT-003 | Smart Pit Stop Management | Time-based break reminders | 9 | NOT STARTED |
| PIT-004 | Smart Pit Stop Management | Nearby petrol pumps | 9 | NOT STARTED |
| PIT-005 | Smart Pit Stop Management | EV charging stations | 9 | NOT STARTED |
| PIT-006 | Smart Pit Stop Management | Restaurants and cafés | 9 | NOT STARTED |
| PIT-007 | Smart Pit Stop Management | Restrooms | 9 | NOT STARTED |
| PIT-008 | Smart Pit Stop Management | Hotels | 9 | NOT STARTED |
| PIT-009 | Smart Pit Stop Management | Nearby mechanics | 9 | NOT STARTED |
| PIT-010 | Smart Pit Stop Management | Nearby hospitals | 9 | NOT STARTED |
| PIT-011 | Smart Pit Stop Management | Pit stop suggestions along the route | 9 | NOT STARTED |
| PIT-012 | Smart Pit Stop Management | Manual pit stop selection | 9 | NOT STARTED |
| PIT-013 | Smart Pit Stop Management | Leader-approved pit stops | 9 | NOT STARTED |
| PIT-014 | Smart Pit Stop Management | Pit stop notifications | 9 | NOT STARTED |
| PIT-015 | Smart Pit Stop Management | Arrival and departure confirmation | 9 | NOT STARTED |
| PIT-016 | Smart Pit Stop Management | Pit stop history | 9 | NOT STARTED |
| COM-001 | Convoy Communication | Real-time group chat | 10 | NOT STARTED |
| COM-002 | Convoy Communication | Live push-to-talk walkie-talkie | 10 | NOT STARTED |
| COM-003 | Convoy Communication | Single-speaker control | 10 | NOT STARTED |
| COM-004 | Convoy Communication | Push-to-talk session management | 10 | NOT STARTED |
| COM-005 | Convoy Communication | Speaker identification | 10 | NOT STARTED |
| COM-006 | Convoy Communication | Connection status | 10 | NOT STARTED |
| COM-007 | Convoy Communication | Recorded voice messages | 10 | NOT STARTED |
| COM-008 | Convoy Communication | Leader broadcasts | 10 | NOT STARTED |
| COM-009 | Convoy Communication | Quick predefined messages | 10 | NOT STARTED |
| COM-010 | Convoy Communication | Stop and wait requests | 10 | NOT STARTED |
| COM-011 | Convoy Communication | Ready-to-depart messages | 10 | NOT STARTED |
| COM-012 | Convoy Communication | Message timestamps | 10 | NOT STARTED |
| COM-013 | Convoy Communication | Message delivery acknowledgement | 10 | NOT STARTED |
| COM-014 | Convoy Communication | Unread message indicators | 10 | NOT STARTED |
| COM-015 | Convoy Communication | Notification preferences | 10 | NOT STARTED |
| SOS-001 | Safety and Emergency Assistance | SOS button | 11 | NOT STARTED |
| SOS-002 | Safety and Emergency Assistance | Emergency location sharing | 11 | NOT STARTED |
| SOS-003 | Safety and Emergency Assistance | Emergency contact calling | 11 | NOT STARTED |
| SOS-004 | Safety and Emergency Assistance | Vehicle breakdown alerts | 11 | NOT STARTED |
| SOS-005 | Safety and Emergency Assistance | Lost convoy alerts | 11 | NOT STARTED |
| SOS-006 | Safety and Emergency Assistance | Nearby hospital discovery | 11 | NOT STARTED |
| SOS-007 | Safety and Emergency Assistance | Nearby mechanic discovery | 11 | NOT STARTED |
| SOS-008 | Safety and Emergency Assistance | Emergency event notifications | 11 | NOT STARTED |
| SOS-009 | Safety and Emergency Assistance | Emergency acknowledgement | 11 | NOT STARTED |
| SOS-010 | Safety and Emergency Assistance | Emergency event resolution | 11 | NOT STARTED |
| SOS-011 | Safety and Emergency Assistance | Emergency history | 11 | NOT STARTED |
| SOS-012 | Safety and Emergency Assistance | Notification delivery status | 11 | NOT STARTED |
| SOS-013 | Safety and Emergency Assistance | Driver distraction prevention | 11 | NOT STARTED |
| EXP-001 | Expense Management | Individual expenses | 12 | NOT STARTED |
| EXP-002 | Expense Management | Shared group expenses | 12 | NOT STARTED |
| EXP-003 | Expense Management | Fuel costs | 12 | NOT STARTED |
| EXP-004 | Expense Management | Toll costs | 12 | NOT STARTED |
| EXP-005 | Expense Management | Food expenses | 12 | NOT STARTED |
| EXP-006 | Expense Management | Accommodation expenses | 12 | NOT STARTED |
| EXP-007 | Expense Management | Parking expenses | 12 | NOT STARTED |
| EXP-008 | Expense Management | Custom expense categories | 12 | NOT STARTED |
| EXP-009 | Expense Management | Equal expense splitting | 12 | NOT STARTED |
| EXP-010 | Expense Management | Custom expense splitting | 12 | NOT STARTED |
| EXP-011 | Expense Management | Outstanding balances | 12 | NOT STARTED |
| EXP-012 | Expense Management | Member settlements | 12 | NOT STARTED |
| EXP-013 | Expense Management | Trip budget monitoring | 12 | NOT STARTED |
| EXP-014 | Expense Management | Expense statistics | 12 | NOT STARTED |
| EXP-015 | Expense Management | Exportable expense reports | 12 | NOT STARTED |
| MEM-001 | Trip Memories | Trip photo gallery | 13 | NOT STARTED |
| MEM-002 | Trip Memories | Location-tagged photographs | 13 | NOT STARTED |
| MEM-003 | Trip Memories | Travel journal | 13 | NOT STARTED |
| MEM-004 | Trip Memories | Visited locations | 13 | NOT STARTED |
| MEM-005 | Trip Memories | Trip timeline | 13 | NOT STARTED |
| MEM-006 | Trip Memories | Trip statistics | 13 | NOT STARTED |
| MEM-007 | Trip Memories | Trip completion summary | 13 | NOT STARTED |
| MEM-008 | Trip Memories | Shareable trip reports | 13 | NOT STARTED |
| MEM-009 | Trip Memories | Local photo storage | 13 | NOT STARTED |
| MEM-010 | Trip Memories | Limited cloud photo backups | 13 | NOT STARTED |
| MEM-011 | Trip Memories | Cloud document backups | 13 | NOT STARTED |
| MEM-012 | Trip Memories | Backup restoration | 13 | NOT STARTED |
| GAM-001 | Gamification | Distance achievement badges | 14 | NOT STARTED |
| GAM-002 | Gamification | Milestone badges | 14 | NOT STARTED |
| GAM-003 | Gamification | Completed trip badges | 14 | NOT STARTED |
| GAM-004 | Gamification | Convoy completion rewards | 14 | NOT STARTED |
| GAM-005 | Gamification | Travel achievement collection | 14 | NOT STARTED |
| GAM-006 | Gamification | Personal travel statistics | 14 | NOT STARTED |
| GAM-007 | Gamification | Total distance travelled | 14 | NOT STARTED |
| GAM-008 | Gamification | Total completed trips | 14 | NOT STARTED |
| GAM-009 | Gamification | Achievement history | 14 | NOT STARTED |
| GAM-010 | Gamification | Celebration animations | 14 | NOT STARTED |
| OFF-001 | Offline Support and Synchronization | Offline trip information | 15 | NOT STARTED |
| OFF-002 | Offline Support and Synchronization | Last known vehicle locations | 15 | NOT STARTED |
| OFF-003 | Offline Support and Synchronization | Offline expense management | 15 | NOT STARTED |
| OFF-004 | Offline Support and Synchronization | Offline vehicle management | 15 | NOT STARTED |
| OFF-005 | Offline Support and Synchronization | Offline travel journal | 15 | NOT STARTED |
| OFF-006 | Offline Support and Synchronization | Local data persistence | 15 | NOT STARTED |
| OFF-007 | Offline Support and Synchronization | Pending synchronization queue | 15 | NOT STARTED |
| OFF-008 | Offline Support and Synchronization | Automatic background synchronization where supported | 15 | NOT STARTED |
| OFF-009 | Offline Support and Synchronization | Retry mechanisms | 15 | NOT STARTED |
| OFF-010 | Offline Support and Synchronization | Conflict resolution | 15 | NOT STARTED |
| OFF-011 | Offline Support and Synchronization | Duplicate prevention | 15 | NOT STARTED |
| OFF-012 | Offline Support and Synchronization | Network connectivity indicators | 15 | NOT STARTED |
| OFF-013 | Offline Support and Synchronization | Graceful degradation when cloud services are unavailable | 15 | NOT STARTED |
