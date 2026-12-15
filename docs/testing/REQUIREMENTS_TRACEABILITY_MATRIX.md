# Requirements Traceability Matrix

Phase 05 closure passed on 2026-12-15. Integrated authenticated ownership, offline persistence and deletion recovery passed on the Samsung. The ten hosted exclusions remain NOT APPLICABLE.

Current Phase 05 acceptance is GO. VEH-014 is PASS. The ten hosted procedures are individually NOT APPLICABLE for Phase 05 with owner approval. See [M4 verification](PHASE_05_M4_VERIFICATION.md) for procedure mappings and [final acceptance](PHASE_05_FINAL_ACCEPTANCE.md).

## Phase 05 integrated closure

| Cases | Requirements | Result |
|---|---|---|
| P05-CLOSE-01 | Authenticated UID and Phase 04 email verification | PASS on the Auth Emulator |
| P05-CLOSE-02 | VEH-001–VEH-014, owner isolation and reminder lifecycle | PASS on Samsung |
| P05-CLOSE-03 | Local persistence, documents and statistics | PASS offline on Samsung |
| P05-CLOSE-04–05 | Account deletion, durable recovery and owner preservation | PASS on Samsung after application restart |

The [test cases](TEST_CASES.md) identify the executable methods. The [final report](PHASE_05_FINAL_ACCEPTANCE.md) records the fresh regression counts.

**Document coverage: 177/177 features** map to a BR, story, technical requirement key, two test cases, phase and acceptance criteria. TECH keys are planning placeholders. Coverage is documentation coverage, not evidence of implementation or test execution.

Phase 03 infrastructure verification is tracked separately from the 177 business features:

| Infrastructure test case | Area | Evidence/status |
|---|---|---|
| P3-ANDROID-001 | Android build, unit tests, lint and debug APK | Staged build, 12 unit tests, lint, APK assembly and APK secret scan passed. See [TEST_STRATEGY.md](TEST_STRATEGY.md). |
| P3-FIREBASE-001 | Firebase emulator RTDB rules | 5/5 passed against `demo-driveverse`. |
| P3-SUPABASE-001 | Edge Function unit/type tests | Phase 04 regression suite passes 45/45; both Phase 04 function entrypoints pass `deno check`. |
| P3-SUPABASE-002 | SQL RLS, storage, rate-limit and `ensure_rls` tests | Local Supabase CLI 3.5.0 revised pgTAP passed 25/25. On 2026-12-12 exactly four reviewed Phase 04 migrations were applied remotely; hosted ACL, RLS, bucket and function grants were read-only verified afterward. The two `rls_auto_enable()` Advisor warnings cleared. |
| P3-DEVICE-001 / P3-LIVE-001 | Device and live-service verification | PARTIAL — Firebase OAuth and effective IAM were verified without grants. On 2026-12-14, authenticated role provisioning returned HTTP 200 and private-photo upload returned HTTP 201 after the authorized function correction. No-auth/malformed-token probes still return 401. Photo lifecycle beyond initial upload and FCM delivery remain unverified. Earlier connected navigation/Room tests passed 2/2; the owner-authorized installed APK remains in use on `SM-S918B`. |

## Phase 05 M3 acceptance status — 2026-12-15

Historical M3 **GO** for VEH-009–VEH-013. Phase 05 remains IN PROGRESS and M4 is unauthorized. See [M3 verification](PHASE_05_M3_VERIFICATION.md) for executed evidence and limits.

| Requirement | Acceptance status | Evidence |
|---|---|---|
| VEH-009 | PASS | Service CRUD, car/motorcycle screens and canonical readings. |
| VEH-010 | PASS | Independent schedules, actual delivery, revision and cancellation checks. |
| VEH-011 | PASS | Insurance expiry changes, removal and actual delivery. |
| VEH-012 | PASS | Optional PUC validation, expiry changes and actual delivery. |
| VEH-013 | PASS | Linked and standalone expense CRUD, transaction and currency checks. |

## Phase 05 M2 implementation status

| Requirement | Acceptance status | Evidence |
|---|---|---|
| VEH-005 | PASS | Document import, validation, private preview, deletion and reconciliation. See [M2 verification](PHASE_05_M2_VERIFICATION.md). |
| VEH-006 | PASS | Owner-scoped fuel CRUD, exact quantity/cost and linked readings. See [M2 verification](PHASE_05_M2_VERIFICATION.md). |
| VEH-007 | PASS | Derived compatible full-to-full intervals, weighted averages and best intervals. See [M2 verification](PHASE_05_M2_VERIFICATION.md). |
| VEH-008 | PASS | Canonical history, neighboring validation and fuel relationships. See [M2 verification](PHASE_05_M2_VERIFICATION.md). |

## Phase 05 M1 implementation status — 2026-12-15

M1 and M2 **GO** on 2026-12-15: VEH-001–VEH-008 **PASS**. Phase 05 remains IN PROGRESS. VEH-009–VEH-013 PASS under M3 authorization. At that earlier gate, VEH-014 was NOT STARTED and unauthorized. [M1 verification](PHASE_05_M1_VERIFICATION.md) and [M2 verification](PHASE_05_M2_VERIFICATION.md) record execution evidence and limitations.

| Requirement | Acceptance status | Evidence |
|---|---|---|
| VEH-001 | PASS | Room CRUD, rollback, UID isolation, offline and disposable account deletion |
| VEH-002 | PASS | Device car/motorcycle flows; validator type/fuel matrix and repository rejection |
| VEH-003 | PASS | Optional and boundary round trips, applicability and validation tests |
| VEH-004 | PASS | Registration/insurance round trip, date and length validation, privacy review |

## Phase 04 acceptance status — refreshed 2026-12-14

This is the current acceptance matrix; historical results remain below for audit. Phase 04 is **COMPLETE as of 2026-12-14**: all mandatory USR-001–USR-012 acceptance criteria have evidence recorded below. Phase 05 M0 is approved. M1 and M2 for VEH-001–VEH-008 passed on 2026-12-15. VEH-009–VEH-013 passed M3 on 2026-12-15. VEH-014 remains unauthorized.

| Requirement | Acceptance scenario / expected result | Actual result and evidence | Status / remaining limitation |
|---|---|---|---|
| USR-001 | Complete onboarding or use the completed-onboarding route; signed-out Home remains available after relaunch. | Earlier connected Compose Skip/navigation test passed 2/2. On SM-S918B, signed-out Home opened without auth and returned after a Recents swipe/relaunch. | **PASS** — live Skip replay was not attempted because completion is persisted; app data was not cleared. |
| USR-002 | Valid registration verifies email and creates a usable Firebase identity; invalid form data is rejected locally. | Disposable email/password registration and verification succeeded; blank/malformed input was blocked locally; hosted role provisioning returned HTTP 200 on subsequent sign-in. | **PASS** — no credentials or verification link were shared. |
| USR-003 | Email sign-in succeeds; bad credentials and malformed email fail safely; local Home/Profile work offline. | Wrong password produced a safe error and stayed signed out; malformed email was rejected locally; Home/Profile worked in Airplane mode; Account A signed in on cellular data. | **PASS** — hosted sign-in/provisioning also succeeded over mobile data. |
| USR-004 | Google sign-in, account selection, cancellation, and missing/invalid client-ID recovery are safe. | Disposable Google sign-in and subsequent account selection succeeded; chooser cancellation left DriveVerse signed out. Google failure harness passed 3/3 unit tests and 3/3 SM-S918B instrumentation tests for missing ID, malformed nonempty ID, and a synthetically simulated provider configuration exception. It verified generic error mapping, unchanged Firebase session, and email/password availability. | **PASS** — failure handling is proven in an isolated provider harness; no real Google provider interaction was attempted with the synthetic invalid ID. |
| USR-005 | Reset email arrives, link sets a new password, new sign-in works, and old password is rejected. | Disposable-account reset email arrived; owner privately opened the link, set a new password, signed in with it, and confirmed the previous password is rejected. | **PASS** — no address, link, or password was shared. |
| USR-006 | Profile edits persist locally and remain isolated by Firebase UID. | Synthetic name persisted after restart; the separate Google UID did not show the email account's synthetic profile/contact data. Home/Profile remained usable offline; Room migration/ownership instrumentation passed. | **PASS** — Room-based profile architecture retained. |
| USR-007 | Each user can use their own private photo; another UID and unauthenticated callers cannot read, overwrite, or delete it. | Hosted A/B test: A upload/own read passed; B GET/DELETE of A's path returned not-found denial; B POST could not choose A's key and created its own path; B read its own object. Missing/malformed auth returned 401. Cellular upload returned 201; fresh-session retrieval returned 200; removal persisted and hosted bucket object count returned to 0. | **PASS** — bucket stayed private; no path, signed URL, or token was exposed. |
| USR-008 | Add/list/remove up to five synthetic contacts; reject a sixth; delete only current-owner rows. | Controlled fresh add/list/remove succeeded; sixth contact was blocked at the five-row cap; all synthetic rows were removed. Review found a Room transaction, UID-scoped observable query, and success shown only after repository success. The earlier discrepancy did not reproduce. | **PASS** — no speculative implementation change was made. |
| USR-009 | Defaults are off and per UID; preference persistence works; device token belongs only to the current UID and sign-out removes only this device. | The email test identity and Google identity each showed all categories off when inspected; one category persisted across restart and was restored. Prior RTDB checks verified owner scope and unrelated-registration preservation. The owner manually verified in live Firebase RTDB that Account A's original registration existed before sign-out, was absent afterward, and a new registration existed after sign-in under a different key; the old registration remained absent. | **PASS** — owner-reported manual live verification confirms removal and key rotation. No raw key, UID, or token was recorded. The separate instrumentation harness was not executed and is not counted as evidence. |
| USR-010 | Privacy defaults are private; saved preferences persist offline and do not start location tracking or request permission. | Both controls started off. “Use sharing as a future trip default” persisted through offline process restart, was restored off, and caused no location prompt. | **PASS** — no location permission or tracking was enabled. |
| USR-011 | Reauthentication is required; staged deletion retries safely after photo/token/Auth/network/local failures and restart. | Disposable email identity was deleted after explicit owner confirmation. Ten local recovery tests cover photo/token/Auth/network/local cleanup and a deterministic Firebase-success/Room-marker-failure boundary. Restart used the durable UID-keyed confirmation receipt, cleaned only the target UID, and did not repeat Firebase deletion. | **PASS** — uncertain Firebase network outcome did not create a success receipt. If both local confirmation writes fail after remote success, the saga remains pending; it does not report completion. |
| USR-012 | Sign-out removes the active Firebase session, current device registration/token, and Google credential state; account data remains UID-scoped. | Prior owner-observed sign-outs returned to the signed-out state; Google chooser cancellation recovered safely, and RTDB ownership tests denied cross-user reads. For Account A, the owner manually verified the exact original live registration was absent after sign-out, then signed in again successfully and observed a new registration under a different key while the old one remained absent. | **PASS** — owner-reported manual live verification satisfies current-device cleanup; instrumentation was not executed and is not reported as passed. |

Cross-cutting evidence: the targeted account-deletion unit suite passed **10/10** and Google client-ID unit tests passed **3/3**; Google failure instrumentation passed **3/3** with a simulated provider configuration error. The owner separately completed and reported the live RTDB FCM key-removal and rotation check. `FirebaseSignOutRegistrationAcceptanceTest` compiled but was not executed; the manual results above, not that test, close USR-009/USR-012. Hosted provision-firebase-role logs in the test window showed six HTTP 200 responses, private-storage showed one HTTP 201 and two HTTP 200 responses, and the private-photo bucket count is zero. Deno remains 45/45 and both Phase 04 function entrypoints type-check. Earlier Android unit tests 24/24, local pgTAP 25/25, Firebase emulator assertions 6/6, lint/build/APK scans and Compose/Room instrumentation remain as dated evidence in TEST_STRATEGY.md; unaffected suites were not rerun.
| Feature ID | Business req. | User story | Technical req. | Test cases | Phase | Acceptance criteria |
|---|---|---|---|---|---:|---|
| USR-001 | BR-01 | USR-001 | TECH-USR-001 | TST-001, TST-178, P04-001 | 4 | Yes — FEATURES.md |
| USR-002 | BR-01 | USR-002 | TECH-USR-002 | TST-002, TST-179, P04-002 | 4 | Yes — FEATURES.md |
| USR-003 | BR-01 | USR-003 | TECH-USR-003 | TST-003, TST-180, P04-003 | 4 | Yes — FEATURES.md |
| USR-004 | BR-01 | USR-004 | TECH-USR-004 | TST-004, TST-181, P04-004 | 4 | Yes — FEATURES.md |
| USR-005 | BR-01 | USR-005 | TECH-USR-005 | TST-005, TST-182, P04-005 | 4 | Yes — FEATURES.md |
| USR-006 | BR-01 | USR-006 | TECH-USR-006 | TST-006, TST-183, P04-006/P04-013 | 4 | Yes — FEATURES.md |
| USR-007 | BR-01 | USR-007 | TECH-USR-007 | TST-007, TST-184, P04-007 | 4 | Yes — FEATURES.md |
| USR-008 | BR-01 | USR-008 | TECH-USR-008 | TST-008, TST-185, P04-008/P04-013 | 4 | Yes — FEATURES.md |
| USR-009 | BR-01 | USR-009 | TECH-USR-009 | TST-009, TST-186, P04-009/P04-014/P04-015/P04-016 | 4 | Yes — FEATURES.md |
| USR-010 | BR-01 | USR-010 | TECH-USR-010 | TST-010, TST-187, P04-010/P04-013 | 4 | Yes — FEATURES.md |
| USR-011 | BR-01 | USR-011 | TECH-USR-011 | TST-011, TST-188, P04-011/P04-013 | 4 | Yes — FEATURES.md |
| USR-012 | BR-01 | USR-012 | TECH-USR-012 | TST-012, TST-189, P04-012/P04-014 | 4 | Yes — FEATURES.md |
| VEH-001 | BR-02 | VEH-001 | TECH-VEH-001 | TST-013, TST-190, P05-MIG-001, P05-LIFE-001, P05-DELETE-001 | 5 | Yes — FEATURES.md / PHASE_05_VEHICLE_MANAGEMENT.md |
| VEH-002 | BR-02 | VEH-002 | TECH-VEH-002 | TST-014, TST-191 | 5 | Yes — FEATURES.md / PHASE_05_VEHICLE_MANAGEMENT.md |
| VEH-003 | BR-02 | VEH-003 | TECH-VEH-003 | TST-015, TST-192, P05-MIG-001 | 5 | Yes — FEATURES.md / PHASE_05_VEHICLE_MANAGEMENT.md |
| VEH-004 | BR-02 | VEH-004 | TECH-VEH-004 | TST-016, TST-193 | 5 | Yes — FEATURES.md / PHASE_05_VEHICLE_MANAGEMENT.md |
| VEH-005 | BR-02 | VEH-005 | TECH-VEH-005 | TST-017, TST-194, P05-DOC-001 | 5 | Yes — FEATURES.md / PHASE_05_VEHICLE_MANAGEMENT.md |
| VEH-006 | BR-02 | VEH-006 | TECH-VEH-006 | TST-018, TST-195 | 5 | Yes — FEATURES.md / PHASE_05_VEHICLE_MANAGEMENT.md |
| VEH-007 | BR-02 | VEH-007 | TECH-VEH-007 | TST-019, TST-196 | 5 | Yes — FEATURES.md / PHASE_05_VEHICLE_MANAGEMENT.md |
| VEH-008 | BR-02 | VEH-008 | TECH-VEH-008 | TST-020, TST-197, P05-MIG-001 | 5 | Yes — FEATURES.md / PHASE_05_VEHICLE_MANAGEMENT.md |
| VEH-009 | BR-02 | VEH-009 | TECH-VEH-009 | TST-021, TST-198 | 5 | Yes — FEATURES.md / PHASE_05_VEHICLE_MANAGEMENT.md |
| VEH-010 | BR-02 | VEH-010 | TECH-VEH-010 | TST-022, TST-199 | 5 | Yes — FEATURES.md / PHASE_05_VEHICLE_MANAGEMENT.md |
| VEH-011 | BR-02 | VEH-011 | TECH-VEH-011 | TST-023, TST-200 | 5 | Yes — FEATURES.md / PHASE_05_VEHICLE_MANAGEMENT.md |
| VEH-012 | BR-02 | VEH-012 | TECH-VEH-012 | TST-024, TST-201 | 5 | Yes — FEATURES.md / PHASE_05_VEHICLE_MANAGEMENT.md |
| VEH-013 | BR-02 | VEH-013 | TECH-VEH-013 | TST-025, TST-202 | 5 | Yes — FEATURES.md / PHASE_05_VEHICLE_MANAGEMENT.md |
| VEH-014 | BR-02 | VEH-014 | TECH-VEH-014 | TST-026, TST-203 | 5 | Yes — FEATURES.md / PHASE_05_VEHICLE_MANAGEMENT.md |
| TRP-001 | BR-03 | TRP-001 | TECH-TRP-001 | TST-027, TST-204 | 6 | Yes — FEATURES.md |
| TRP-002 | BR-03 | TRP-002 | TECH-TRP-002 | TST-028, TST-205 | 6 | Yes — FEATURES.md |
| TRP-003 | BR-03 | TRP-003 | TECH-TRP-003 | TST-029, TST-206 | 6 | Yes — FEATURES.md |
| TRP-004 | BR-03 | TRP-004 | TECH-TRP-004 | TST-030, TST-207 | 6 | Yes — FEATURES.md |
| TRP-005 | BR-03 | TRP-005 | TECH-TRP-005 | TST-031, TST-208 | 6 | Yes — FEATURES.md |
| TRP-006 | BR-03 | TRP-006 | TECH-TRP-006 | TST-032, TST-209 | 6 | Yes — FEATURES.md |
| TRP-007 | BR-03 | TRP-007 | TECH-TRP-007 | TST-033, TST-210 | 6 | Yes — FEATURES.md |
| TRP-008 | BR-03 | TRP-008 | TECH-TRP-008 | TST-034, TST-211 | 6 | Yes — FEATURES.md |
| TRP-009 | BR-03 | TRP-009 | TECH-TRP-009 | TST-035, TST-212 | 6 | Yes — FEATURES.md |
| TRP-010 | BR-03 | TRP-010 | TECH-TRP-010 | TST-036, TST-213 | 6 | Yes — FEATURES.md |
| TRP-011 | BR-03 | TRP-011 | TECH-TRP-011 | TST-037, TST-214 | 6 | Yes — FEATURES.md |
| TRP-012 | BR-03 | TRP-012 | TECH-TRP-012 | TST-038, TST-215 | 6 | Yes — FEATURES.md |
| TRP-013 | BR-03 | TRP-013 | TECH-TRP-013 | TST-039, TST-216 | 6 | Yes — FEATURES.md |
| TRP-014 | BR-03 | TRP-014 | TECH-TRP-014 | TST-040, TST-217 | 6 | Yes — FEATURES.md |
| CNV-001 | BR-04 | CNV-001 | TECH-CNV-001 | TST-041, TST-218 | 7 | Yes — FEATURES.md |
| CNV-002 | BR-04 | CNV-002 | TECH-CNV-002 | TST-042, TST-219 | 7 | Yes — FEATURES.md |
| CNV-003 | BR-04 | CNV-003 | TECH-CNV-003 | TST-043, TST-220 | 7 | Yes — FEATURES.md |
| CNV-004 | BR-04 | CNV-004 | TECH-CNV-004 | TST-044, TST-221 | 7 | Yes — FEATURES.md |
| CNV-005 | BR-04 | CNV-005 | TECH-CNV-005 | TST-045, TST-222 | 7 | Yes — FEATURES.md |
| CNV-006 | BR-04 | CNV-006 | TECH-CNV-006 | TST-046, TST-223 | 7 | Yes — FEATURES.md |
| CNV-007 | BR-04 | CNV-007 | TECH-CNV-007 | TST-047, TST-224 | 7 | Yes — FEATURES.md |
| CNV-008 | BR-04 | CNV-008 | TECH-CNV-008 | TST-048, TST-225 | 7 | Yes — FEATURES.md |
| CNV-009 | BR-04 | CNV-009 | TECH-CNV-009 | TST-049, TST-226 | 7 | Yes — FEATURES.md |
| CNV-010 | BR-04 | CNV-010 | TECH-CNV-010 | TST-050, TST-227 | 7 | Yes — FEATURES.md |
| CNV-011 | BR-04 | CNV-011 | TECH-CNV-011 | TST-051, TST-228 | 7 | Yes — FEATURES.md |
| CNV-012 | BR-04 | CNV-012 | TECH-CNV-012 | TST-052, TST-229 | 7 | Yes — FEATURES.md |
| CNV-013 | BR-04 | CNV-013 | TECH-CNV-013 | TST-053, TST-230 | 7 | Yes — FEATURES.md |
| GPS-001 | BR-05 | GPS-001 | TECH-GPS-001 | TST-054, TST-231 | 8 | Yes — FEATURES.md |
| GPS-002 | BR-05 | GPS-002 | TECH-GPS-002 | TST-055, TST-232 | 8 | Yes — FEATURES.md |
| GPS-003 | BR-05 | GPS-003 | TECH-GPS-003 | TST-056, TST-233 | 8 | Yes — FEATURES.md |
| GPS-004 | BR-05 | GPS-004 | TECH-GPS-004 | TST-057, TST-234 | 8 | Yes — FEATURES.md |
| GPS-005 | BR-05 | GPS-005 | TECH-GPS-005 | TST-058, TST-235 | 8 | Yes — FEATURES.md |
| GPS-006 | BR-05 | GPS-006 | TECH-GPS-006 | TST-059, TST-236 | 8 | Yes — FEATURES.md |
| GPS-007 | BR-05 | GPS-007 | TECH-GPS-007 | TST-060, TST-237 | 8 | Yes — FEATURES.md |
| GPS-008 | BR-05 | GPS-008 | TECH-GPS-008 | TST-061, TST-238 | 8 | Yes — FEATURES.md |
| GPS-009 | BR-05 | GPS-009 | TECH-GPS-009 | TST-062, TST-239 | 8 | Yes — FEATURES.md |
| GPS-010 | BR-05 | GPS-010 | TECH-GPS-010 | TST-063, TST-240 | 8 | Yes — FEATURES.md |
| GPS-011 | BR-05 | GPS-011 | TECH-GPS-011 | TST-064, TST-241 | 8 | Yes — FEATURES.md |
| GPS-012 | BR-05 | GPS-012 | TECH-GPS-012 | TST-065, TST-242 | 8 | Yes — FEATURES.md |
| GPS-013 | BR-05 | GPS-013 | TECH-GPS-013 | TST-066, TST-243 | 8 | Yes — FEATURES.md |
| GPS-014 | BR-05 | GPS-014 | TECH-GPS-014 | TST-067, TST-244 | 8 | Yes — FEATURES.md |
| GPS-015 | BR-05 | GPS-015 | TECH-GPS-015 | TST-068, TST-245 | 8 | Yes — FEATURES.md |
| GPS-016 | BR-05 | GPS-016 | TECH-GPS-016 | TST-069, TST-246 | 8 | Yes — FEATURES.md |
| GPS-017 | BR-05 | GPS-017 | TECH-GPS-017 | TST-070, TST-247 | 8 | Yes — FEATURES.md |
| GPS-018 | BR-05 | GPS-018 | TECH-GPS-018 | TST-071, TST-248 | 8 | Yes — FEATURES.md |
| GPS-019 | BR-05 | GPS-019 | TECH-GPS-019 | TST-072, TST-249 | 8 | Yes — FEATURES.md |
| MLS-001 | BR-06 | MLS-001 | TECH-MLS-001 | TST-073, TST-250 | 9 | Yes — FEATURES.md |
| MLS-002 | BR-06 | MLS-002 | TECH-MLS-002 | TST-074, TST-251 | 9 | Yes — FEATURES.md |
| MLS-003 | BR-06 | MLS-003 | TECH-MLS-003 | TST-075, TST-252 | 9 | Yes — FEATURES.md |
| MLS-004 | BR-06 | MLS-004 | TECH-MLS-004 | TST-076, TST-253 | 9 | Yes — FEATURES.md |
| MLS-005 | BR-06 | MLS-005 | TECH-MLS-005 | TST-077, TST-254 | 9 | Yes — FEATURES.md |
| MLS-006 | BR-06 | MLS-006 | TECH-MLS-006 | TST-078, TST-255 | 9 | Yes — FEATURES.md |
| MLS-007 | BR-06 | MLS-007 | TECH-MLS-007 | TST-079, TST-256 | 9 | Yes — FEATURES.md |
| MLS-008 | BR-06 | MLS-008 | TECH-MLS-008 | TST-080, TST-257 | 9 | Yes — FEATURES.md |
| MLS-009 | BR-06 | MLS-009 | TECH-MLS-009 | TST-081, TST-258 | 9 | Yes — FEATURES.md |
| MLS-010 | BR-06 | MLS-010 | TECH-MLS-010 | TST-082, TST-259 | 9 | Yes — FEATURES.md |
| MLS-011 | BR-06 | MLS-011 | TECH-MLS-011 | TST-083, TST-260 | 9 | Yes — FEATURES.md |
| PIT-001 | BR-07 | PIT-001 | TECH-PIT-001 | TST-084, TST-261 | 9 | Yes — FEATURES.md |
| PIT-002 | BR-07 | PIT-002 | TECH-PIT-002 | TST-085, TST-262 | 9 | Yes — FEATURES.md |
| PIT-003 | BR-07 | PIT-003 | TECH-PIT-003 | TST-086, TST-263 | 9 | Yes — FEATURES.md |
| PIT-004 | BR-07 | PIT-004 | TECH-PIT-004 | TST-087, TST-264 | 9 | Yes — FEATURES.md |
| PIT-005 | BR-07 | PIT-005 | TECH-PIT-005 | TST-088, TST-265 | 9 | Yes — FEATURES.md |
| PIT-006 | BR-07 | PIT-006 | TECH-PIT-006 | TST-089, TST-266 | 9 | Yes — FEATURES.md |
| PIT-007 | BR-07 | PIT-007 | TECH-PIT-007 | TST-090, TST-267 | 9 | Yes — FEATURES.md |
| PIT-008 | BR-07 | PIT-008 | TECH-PIT-008 | TST-091, TST-268 | 9 | Yes — FEATURES.md |
| PIT-009 | BR-07 | PIT-009 | TECH-PIT-009 | TST-092, TST-269 | 9 | Yes — FEATURES.md |
| PIT-010 | BR-07 | PIT-010 | TECH-PIT-010 | TST-093, TST-270 | 9 | Yes — FEATURES.md |
| PIT-011 | BR-07 | PIT-011 | TECH-PIT-011 | TST-094, TST-271 | 9 | Yes — FEATURES.md |
| PIT-012 | BR-07 | PIT-012 | TECH-PIT-012 | TST-095, TST-272 | 9 | Yes — FEATURES.md |
| PIT-013 | BR-07 | PIT-013 | TECH-PIT-013 | TST-096, TST-273 | 9 | Yes — FEATURES.md |
| PIT-014 | BR-07 | PIT-014 | TECH-PIT-014 | TST-097, TST-274 | 9 | Yes — FEATURES.md |
| PIT-015 | BR-07 | PIT-015 | TECH-PIT-015 | TST-098, TST-275 | 9 | Yes — FEATURES.md |
| PIT-016 | BR-07 | PIT-016 | TECH-PIT-016 | TST-099, TST-276 | 9 | Yes — FEATURES.md |
| COM-001 | BR-08 | COM-001 | TECH-COM-001 | TST-100, TST-277 | 10 | Yes — FEATURES.md |
| COM-002 | BR-08 | COM-002 | TECH-COM-002 | TST-101, TST-278 | 10 | Yes — FEATURES.md |
| COM-003 | BR-08 | COM-003 | TECH-COM-003 | TST-102, TST-279 | 10 | Yes — FEATURES.md |
| COM-004 | BR-08 | COM-004 | TECH-COM-004 | TST-103, TST-280 | 10 | Yes — FEATURES.md |
| COM-005 | BR-08 | COM-005 | TECH-COM-005 | TST-104, TST-281 | 10 | Yes — FEATURES.md |
| COM-006 | BR-08 | COM-006 | TECH-COM-006 | TST-105, TST-282 | 10 | Yes — FEATURES.md |
| COM-007 | BR-08 | COM-007 | TECH-COM-007 | TST-106, TST-283 | 10 | Yes — FEATURES.md |
| COM-008 | BR-08 | COM-008 | TECH-COM-008 | TST-107, TST-284 | 10 | Yes — FEATURES.md |
| COM-009 | BR-08 | COM-009 | TECH-COM-009 | TST-108, TST-285 | 10 | Yes — FEATURES.md |
| COM-010 | BR-08 | COM-010 | TECH-COM-010 | TST-109, TST-286 | 10 | Yes — FEATURES.md |
| COM-011 | BR-08 | COM-011 | TECH-COM-011 | TST-110, TST-287 | 10 | Yes — FEATURES.md |
| COM-012 | BR-08 | COM-012 | TECH-COM-012 | TST-111, TST-288 | 10 | Yes — FEATURES.md |
| COM-013 | BR-08 | COM-013 | TECH-COM-013 | TST-112, TST-289 | 10 | Yes — FEATURES.md |
| COM-014 | BR-08 | COM-014 | TECH-COM-014 | TST-113, TST-290 | 10 | Yes — FEATURES.md |
| COM-015 | BR-08 | COM-015 | TECH-COM-015 | TST-114, TST-291 | 10 | Yes — FEATURES.md |
| SOS-001 | BR-09 | SOS-001 | TECH-SOS-001 | TST-115, TST-292 | 11 | Yes — FEATURES.md |
| SOS-002 | BR-09 | SOS-002 | TECH-SOS-002 | TST-116, TST-293 | 11 | Yes — FEATURES.md |
| SOS-003 | BR-09 | SOS-003 | TECH-SOS-003 | TST-117, TST-294 | 11 | Yes — FEATURES.md |
| SOS-004 | BR-09 | SOS-004 | TECH-SOS-004 | TST-118, TST-295 | 11 | Yes — FEATURES.md |
| SOS-005 | BR-09 | SOS-005 | TECH-SOS-005 | TST-119, TST-296 | 11 | Yes — FEATURES.md |
| SOS-006 | BR-09 | SOS-006 | TECH-SOS-006 | TST-120, TST-297 | 11 | Yes — FEATURES.md |
| SOS-007 | BR-09 | SOS-007 | TECH-SOS-007 | TST-121, TST-298 | 11 | Yes — FEATURES.md |
| SOS-008 | BR-09 | SOS-008 | TECH-SOS-008 | TST-122, TST-299 | 11 | Yes — FEATURES.md |
| SOS-009 | BR-09 | SOS-009 | TECH-SOS-009 | TST-123, TST-300 | 11 | Yes — FEATURES.md |
| SOS-010 | BR-09 | SOS-010 | TECH-SOS-010 | TST-124, TST-301 | 11 | Yes — FEATURES.md |
| SOS-011 | BR-09 | SOS-011 | TECH-SOS-011 | TST-125, TST-302 | 11 | Yes — FEATURES.md |
| SOS-012 | BR-09 | SOS-012 | TECH-SOS-012 | TST-126, TST-303 | 11 | Yes — FEATURES.md |
| SOS-013 | BR-09 | SOS-013 | TECH-SOS-013 | TST-127, TST-304 | 11 | Yes — FEATURES.md |
| EXP-001 | BR-10 | EXP-001 | TECH-EXP-001 | TST-128, TST-305 | 12 | Yes — FEATURES.md |
| EXP-002 | BR-10 | EXP-002 | TECH-EXP-002 | TST-129, TST-306 | 12 | Yes — FEATURES.md |
| EXP-003 | BR-10 | EXP-003 | TECH-EXP-003 | TST-130, TST-307 | 12 | Yes — FEATURES.md |
| EXP-004 | BR-10 | EXP-004 | TECH-EXP-004 | TST-131, TST-308 | 12 | Yes — FEATURES.md |
| EXP-005 | BR-10 | EXP-005 | TECH-EXP-005 | TST-132, TST-309 | 12 | Yes — FEATURES.md |
| EXP-006 | BR-10 | EXP-006 | TECH-EXP-006 | TST-133, TST-310 | 12 | Yes — FEATURES.md |
| EXP-007 | BR-10 | EXP-007 | TECH-EXP-007 | TST-134, TST-311 | 12 | Yes — FEATURES.md |
| EXP-008 | BR-10 | EXP-008 | TECH-EXP-008 | TST-135, TST-312 | 12 | Yes — FEATURES.md |
| EXP-009 | BR-10 | EXP-009 | TECH-EXP-009 | TST-136, TST-313 | 12 | Yes — FEATURES.md |
| EXP-010 | BR-10 | EXP-010 | TECH-EXP-010 | TST-137, TST-314 | 12 | Yes — FEATURES.md |
| EXP-011 | BR-10 | EXP-011 | TECH-EXP-011 | TST-138, TST-315 | 12 | Yes — FEATURES.md |
| EXP-012 | BR-10 | EXP-012 | TECH-EXP-012 | TST-139, TST-316 | 12 | Yes — FEATURES.md |
| EXP-013 | BR-10 | EXP-013 | TECH-EXP-013 | TST-140, TST-317 | 12 | Yes — FEATURES.md |
| EXP-014 | BR-10 | EXP-014 | TECH-EXP-014 | TST-141, TST-318 | 12 | Yes — FEATURES.md |
| EXP-015 | BR-10 | EXP-015 | TECH-EXP-015 | TST-142, TST-319 | 12 | Yes — FEATURES.md |
| MEM-001 | BR-11 | MEM-001 | TECH-MEM-001 | TST-143, TST-320 | 13 | Yes — FEATURES.md |
| MEM-002 | BR-11 | MEM-002 | TECH-MEM-002 | TST-144, TST-321 | 13 | Yes — FEATURES.md |
| MEM-003 | BR-11 | MEM-003 | TECH-MEM-003 | TST-145, TST-322 | 13 | Yes — FEATURES.md |
| MEM-004 | BR-11 | MEM-004 | TECH-MEM-004 | TST-146, TST-323 | 13 | Yes — FEATURES.md |
| MEM-005 | BR-11 | MEM-005 | TECH-MEM-005 | TST-147, TST-324 | 13 | Yes — FEATURES.md |
| MEM-006 | BR-11 | MEM-006 | TECH-MEM-006 | TST-148, TST-325 | 13 | Yes — FEATURES.md |
| MEM-007 | BR-11 | MEM-007 | TECH-MEM-007 | TST-149, TST-326 | 13 | Yes — FEATURES.md |
| MEM-008 | BR-11 | MEM-008 | TECH-MEM-008 | TST-150, TST-327 | 13 | Yes — FEATURES.md |
| MEM-009 | BR-11 | MEM-009 | TECH-MEM-009 | TST-151, TST-328 | 13 | Yes — FEATURES.md |
| MEM-010 | BR-11 | MEM-010 | TECH-MEM-010 | TST-152, TST-329 | 13 | Yes — FEATURES.md |
| MEM-011 | BR-11 | MEM-011 | TECH-MEM-011 | TST-153, TST-330 | 13 | Yes — FEATURES.md |
| MEM-012 | BR-11 | MEM-012 | TECH-MEM-012 | TST-154, TST-331 | 13 | Yes — FEATURES.md |
| GAM-001 | BR-12 | GAM-001 | TECH-GAM-001 | TST-155, TST-332 | 14 | Yes — FEATURES.md |
| GAM-002 | BR-12 | GAM-002 | TECH-GAM-002 | TST-156, TST-333 | 14 | Yes — FEATURES.md |
| GAM-003 | BR-12 | GAM-003 | TECH-GAM-003 | TST-157, TST-334 | 14 | Yes — FEATURES.md |
| GAM-004 | BR-12 | GAM-004 | TECH-GAM-004 | TST-158, TST-335 | 14 | Yes — FEATURES.md |
| GAM-005 | BR-12 | GAM-005 | TECH-GAM-005 | TST-159, TST-336 | 14 | Yes — FEATURES.md |
| GAM-006 | BR-12 | GAM-006 | TECH-GAM-006 | TST-160, TST-337 | 14 | Yes — FEATURES.md |
| GAM-007 | BR-12 | GAM-007 | TECH-GAM-007 | TST-161, TST-338 | 14 | Yes — FEATURES.md |
| GAM-008 | BR-12 | GAM-008 | TECH-GAM-008 | TST-162, TST-339 | 14 | Yes — FEATURES.md |
| GAM-009 | BR-12 | GAM-009 | TECH-GAM-009 | TST-163, TST-340 | 14 | Yes — FEATURES.md |
| GAM-010 | BR-12 | GAM-010 | TECH-GAM-010 | TST-164, TST-341 | 14 | Yes — FEATURES.md |
| OFF-001 | BR-13 | OFF-001 | TECH-OFF-001 | TST-165, TST-342 | 15 | Yes — FEATURES.md |
| OFF-002 | BR-13 | OFF-002 | TECH-OFF-002 | TST-166, TST-343 | 15 | Yes — FEATURES.md |
| OFF-003 | BR-13 | OFF-003 | TECH-OFF-003 | TST-167, TST-344 | 15 | Yes — FEATURES.md |
| OFF-004 | BR-13 | OFF-004 | TECH-OFF-004 | TST-168, TST-345 | 15 | Yes — FEATURES.md |
| OFF-005 | BR-13 | OFF-005 | TECH-OFF-005 | TST-169, TST-346 | 15 | Yes — FEATURES.md |
| OFF-006 | BR-13 | OFF-006 | TECH-OFF-006 | TST-170, TST-347 | 15 | Yes — FEATURES.md |
| OFF-007 | BR-13 | OFF-007 | TECH-OFF-007 | TST-171, TST-348 | 15 | Yes — FEATURES.md |
| OFF-008 | BR-13 | OFF-008 | TECH-OFF-008 | TST-172, TST-349 | 15 | Yes — FEATURES.md |
| OFF-009 | BR-13 | OFF-009 | TECH-OFF-009 | TST-173, TST-350 | 15 | Yes — FEATURES.md |
| OFF-010 | BR-13 | OFF-010 | TECH-OFF-010 | TST-174, TST-351 | 15 | Yes — FEATURES.md |
| OFF-011 | BR-13 | OFF-011 | TECH-OFF-011 | TST-175, TST-352 | 15 | Yes — FEATURES.md |
| OFF-012 | BR-13 | OFF-012 | TECH-OFF-012 | TST-176, TST-353 | 15 | Yes — FEATURES.md |
| OFF-013 | BR-13 | OFF-013 | TECH-OFF-013 | TST-177, TST-354 | 15 | Yes — FEATURES.md |
