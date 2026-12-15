# Phase 05 M4 verification

Phase 05 final acceptance is **GO**. The integrated emulator-backed Samsung workflow passed all five phases, including application-startup deletion recovery and preservation of Account B. See [final acceptance](PHASE_05_FINAL_ACCEPTANCE.md). The M4 results below remain historical evidence.

## Scope

The owner authorized M4 and final Phase 05 acceptance on 2026-12-15. M4 implements VEH-014 using a transactional, owner-scoped Room v5 snapshot. No database migration, cloud path, stored aggregate or new dependency is introduced.

## Calculation policy

- All-time distance uses the first and last canonical readings. A custom range uses the latest reading at or before local midnight at its start and the latest reading through its inclusive end date. A missing baseline or endpoint, identical timestamp, or decreasing history yields insufficient data. Distinct readings with equal values yield zero distance.
- Full-to-full intervals use the existing mileage calculator. An interval belongs to the local date of its ending fill, with earlier records retained for validation. The full starting fill is excluded from attributed fuel and cost. Purchased fuel uses the actual purchase date. These measures can differ across a boundary.
- Economy is total valid distance divided by compatible fuel quantity. Best is the greatest unrounded interval ratio. Fuel types and units remain separate. Electric vehicles show no economy. Cost per km uses only intervals whose attributed purchases share one currency, grouped by fuel type, unit and currency. Rates display four decimal places.
- Expenditure sums exact source minor units by currency. A service's linked expense is counted once through the expense table. Reminder status uses today's local date and the latest overall reading, independently of the history period.
- History represents current saved records, profile creation and last update, document import times and reminder due dates or undated states. Editing a record replaces its displayed values. This is not an audit log.

## Verification results

**M4 GO.** VEH-014 passed the scoped implementation checks. Final Phase 05 closure remains subject to the separate [acceptance assessment](PHASE_05_FINAL_ACCEPTANCE.md).

| Check | Evidence |
|---|---|
| Android JVM | 66 PASS, 0 FAIL, 0 skipped. The final source rerun passed after the currency validation adjustment. |
| Firebase Auth and RTDB emulator | 7 PASS, 0 FAIL. Synthetic registration removal preserves the sibling registration, and unauthorized business paths remain denied. |
| Android builds and lint | Debug and instrumentation APKs built. Lint reported 0 errors and 10 warnings. |
| Samsung SM-S918B | Initial regression 57 PASS and 4 FAIL out of 61. All four corrected checks passed on the isolated package. |
| Active document interruption | 1 PASS on restart verification after force-stopping the isolated process during a controlled copy at or beyond 32 KiB. Existing documents and the other owner’s file survived, temporary files were removed, and a subsequent import succeeded. |
| Offline workflow | 1 PASS on corrected rerun with no active default network. Wi-Fi, mobile data and airplane mode were restored. The workflow used a synthetic authentication adapter and production Room repositories. |

The first Android run failed to compile a test fixture because its vehicle profile lacked an insurance expiry argument. The corrected JVM suite passed. The first interruption attempt failed at JUnit initialization before any import. The corrected procedure passed.

The four initial device failures covered invalid currency input, identical canonical readings, a historical edit and notification cancellation observation. Currency validation now checks available ISO currency codes. The reading test now expects reuse of an identical canonical reading. The workflow edit stays within adjacent readings, and the notification test waits for asynchronous cancellation. The corrected four checks passed together. The first offline workflow failed on the historical edit and passed after correction.

The Firebase lifecycle check exercises local RTDB registration removal and replacement with synthetic keys. Hosted FCM delivery was not tested.

## Hosted procedure dispositions

The owner approved the following individual Phase 05 exclusions on 2026-12-15. Each procedure remains available for a future phase that uses its hosted capability. Historical NOT RUN results remain in the [M2 report](PHASE_05_M2_VERIFICATION.md). These ten entries are not passed tests. No VEH acceptance criterion is excluded.

| Procedure | Requirement mapping | Phase 05 applicability and scope justification | Previous evidence | Remaining gap and action | Final disposition |
|---|---|---|---|---|---|
| FirebaseDeviceTokenLifecycleTest#currentAccountOwnsItsRegistrationAndOtherUidReadsAreDenied | USR-009/012, Phase 03 RTDB | Hosted FCM token and live RTDB ownership; vehicle reminders use local jobs | M2 NOT RUN, Phase 04 live ownership evidence | Retain for hosted FCM acceptance; run local rules regression | NOT APPLICABLE |
| FirebaseDeviceTokenLifecycleTest#nextSignInRestoresCurrentRegistrationAndPreservesOtherRegistrations | USR-009/012 | Hosted FCM registration restoration after sign-in; no vehicle token registration | M2 NOT RUN, Phase 04 live lifecycle evidence | Retain for hosted FCM acceptance; run local Auth regression | NOT APPLICABLE |
| FirebaseDeviceTokenLifecycleTest#cleanupSyntheticSiblingForCurrentAccount | USR-009/012 | Cleanup of a synthetic hosted token used by the preceding live procedure | M2 NOT RUN | Retain with hosted lifecycle procedure | NOT APPLICABLE |
| FirebaseSignOutRegistrationAcceptanceTest#productionSignOutRemovesTheExactCurrentRegistrationAndClearsFirebaseSession | USR-009/012 | Exact hosted RTDB token deletion requires live FCM and RTDB; vehicle sign-out cancels local work | M2 NOT RUN, Phase 04 owner-reported live check | Retain for hosted FCM acceptance; verify local sign-out and rules | NOT APPLICABLE |
| FirebaseSignOutRegistrationAcceptanceTest#signInRestoresCurrentOwnedRegistrationAndClassifiesKeyReuseOrRotation | USR-009/012 | Live FCM key rotation and registration restoration are outside local vehicle storage | M2 NOT RUN, Phase 04 owner-reported live check | Retain for hosted FCM acceptance | NOT APPLICABLE |
| HostedPrivateStorageAcceptanceTest#installedTargetUsesApprovedHostedProjects | Phase 03/04 private storage | Checks live project configuration for hosted private storage; vehicle documents stay in app-private files | M2 NOT RUN, Phase 04 hosted evidence | Retain for hosted storage acceptance | NOT APPLICABLE |
| HostedPrivateStorageAcceptanceTest#ownerUploadAndRead | Phase 04 profile photo | Uploads and downloads a hosted private asset; vehicle import has no upload | M2 NOT RUN, Phase 04 hosted evidence | Retain for hosted storage acceptance; verify local import | NOT APPLICABLE |
| HostedPrivateStorageAcceptanceTest#otherAccountCannotReadOrDeleteAndCannotOverwriteOwnerObject | Phase 04 profile photo | Tests cross-account hosted object authorization; vehicle files have local owner checks | M2 NOT RUN, Phase 04 hosted evidence | Retain for hosted storage acceptance; verify local file isolation | NOT APPLICABLE |
| HostedPrivateStorageAcceptanceTest#ownerCanStillReadAndThenRemoveTestObject | Phase 04 profile photo | Removes a hosted private object through its owner endpoint; no vehicle cloud object exists | M2 NOT RUN, Phase 04 hosted evidence | Retain for hosted storage acceptance; verify local deletion | NOT APPLICABLE |
| HostedPrivateStorageAcceptanceTest#cleanupSyntheticObjectProvidedByOwnerOnly | Phase 04 profile photo | Hosted test-object cleanup requires the private-storage endpoint | M2 NOT RUN | Retain for hosted storage acceptance | NOT APPLICABLE |

## Standalone catalogue procedures

The catalogue procedures below retain their historical NOT RUN entries. Component evidence is described in [M2](PHASE_05_M2_VERIFICATION.md) and [M3](PHASE_05_M3_VERIFICATION.md). The executable methods are in `VehicleCatalogueAcceptanceTest` and the separate physical interruption procedure is in `VehicleImportInterruptionTest`.

| Procedure | Requirement | Applicable | Previous evidence | Remaining gap | Required action | Final status |
|---|---|---|---|---|---|---|
| TST-017 | VEH-005 | Yes | M2 document CRUD | Standalone lifecycle | tst017DocumentLifecycle passed on Samsung | PASS |
| TST-018 | VEH-006 | Yes | M2 fuel CRUD | Standalone lifecycle | tst018FuelLifecycle passed on Samsung | PASS |
| TST-019 | VEH-007 | Yes | M2 full-to-full tests | Standalone recomputation | tst019FullToFullAndRecompute passed on Samsung | PASS |
| TST-020 | VEH-008 | Yes | M2 reading tests | Standalone lifecycle | tst020CanonicalOdometerLifecycle passed on Samsung | PASS |
| TST-194 | VEH-005 | Yes | M2 validation and isolation | Active copy interruption | tst194DocumentRejectionAndOwnership and process interruption/restart passed | PASS |
| TST-195 | VEH-006 | Yes | M2 validation tests | Standalone invalid input | Currency validation corrected; Samsung rerun passed | PASS (initial FAIL) |
| TST-196 | VEH-007 | Yes | M2 interval tests | Standalone edits and currencies | tst196FuelChangesAndCurrencySeparation passed on Samsung | PASS |
| TST-197 | VEH-008 | Yes | M2 neighbor validation | Standalone deletion | Identical-reading reuse expectation corrected; Samsung rerun passed | PASS (initial FAIL) |
| P05-DOC-001 | VEH-005 | Yes | M2 picker and file checks | Standalone content and isolation | p05Doc001PickerContentAndIsolation and interruption passed. Actual system picker was verified in M2 | PASS |

## Migration and security

Room remains at version 5. The supported migrations and historical v4→v5 foreign-key repair are covered by the existing migration tests. The new repository checks the active UID, reads all tables in a single transaction and observes Room invalidations. Vehicle deletion jobs hide records. No Firebase rules changed.
