# Phase 05 Vehicle Management — Approved M0 Design

Phase 05 is **COMPLETE**. M1–M3 passed for VEH-001–VEH-013. M4 is **GO** and VEH-014 is **PASS**. Final Phase 05 decision is **GO**. See [M4 verification](../testing/PHASE_05_M4_VERIFICATION.md) and [final acceptance](../testing/PHASE_05_FINAL_ACCEPTANCE.md).

## Architecture and ownership

- Room is authoritative for vehicle data. Firebase Auth supplies the owner UID; repositories derive it from the active session and do not accept an owner UID from UI input or navigation.
- All vehicle and child-record reads and writes include the current owner UID. Vehicle IDs are opaque, unique IDs; duplicate nicknames are allowed, and there is no product vehicle-count limit.
- Data and documents remain local. Do not add vehicle RTDB paths, Firebase Storage, Supabase vehicle APIs, cloud backup, export/restore, or cross-device synchronization.
- Offline CRUD works with the current authenticated session. Sign-out hides the records but retains them for that UID; signing in as the same UID restores them. Another UID cannot query or display them.
- Use Android app-private files for future document storage, with no custom app-layer encryption. Android sandboxing/device protections do not protect against a rooted or compromised device or access to an unlocked device. File deletion is logical unlinking, not guaranteed physical erasure on flash storage. Keep backup disabled and document these limits.

## Vehicle fields and validation

Only vehicle type and nickname are required. All other vehicle profile fields are optional.

| Field | Rule |
|---|---|
| Vehicle type | Required enum: `CAR`, `MOTORCYCLE`. |
| Nickname | Trimmed, 1–60 characters; reject blank/control characters. Not unique. |
| Manufacturer, model, variant | Optional; if present, trimmed 1–80 characters. |
| Manufacturing year | Optional integer from 1885 through the current local calendar year. |
| Registration number | Optional printable text, maximum 32 characters; no government/legal validation. |
| Registration date and expiry | Optional local dates; if both exist, registration date must not follow expiry. Past expiry is allowed. |
| Insurance provider | Optional, 1–100 characters when present. |
| Insurance policy number | Optional, maximum 64 characters; never included in logs, analytics, crash reports, or notifications. |
| Insurance start/expiry | Optional local dates; start must not follow expiry when both are present. |
| PUC certificate number and dates | Optional. PUC issue date must not follow expiry when both exist. No government/legal verification. |
| Fuel type | Optional. Car: petrol, diesel, LPG, CNG, hybrid, electric, other. Motorcycle: petrol, electric, other. |
| Engine capacity | Optional integer 1–20,000 cm³; hidden/not applicable for electric vehicles. |
| Fuel capacity | Optional positive decimal up to 500 units, displayed in the applicable fuel unit; hidden/not applicable for electric vehicles. |
| Current odometer | Derived from the latest `odometer_readings` row; never duplicated on the vehicle row. Optional initial value 0–9,999,999.9 km, precision 0.1 km. |
| Purchase date | Optional local date; must not be future-dated. |
| Colour | Optional, 1–40 characters when present. |
| Transmission | Optional car-only enum: manual, automatic, CVT, DCT, other. |

Text fields are trimmed and length checked on the domain boundary and constrained in Room where practical. All measurement inputs must be finite and in range. Vehicle-type and fuel-type applicability is validated before persistence. Car transmission remains available for all car fuel types. Electric vehicles do not have fuel logs or fuel-economy calculations. M1 stores the approved vehicle fields and optional initial odometer only; it does not add fuel, maintenance, document, reminder, or expense behavior.

## Requirement analysis (VEH-001–VEH-014)

Each row refines the product decision, user experience, technical dependencies, failure/privacy/offline behavior and principal risk. Detailed measurable criteria are in [FEATURES.md](../business/FEATURES.md); requirement-specific executable scenarios are in [TEST_CASES.md](../testing/TEST_CASES.md). Acceptance-case statuses remain NOT RUN unless the entire case has evidence; M1 verification is recorded in [TEST_STRATEGY.md](../testing/TEST_STRATEGY.md).

| Requirement | Objective, UX and functional scope | Dependencies, edge cases and validation | Security, offline and implementation risk |
|---|---|---|---|
| VEH-001 Multiple vehicle management | Owner can create, see, edit and delete any number of vehicle profiles. Garage shows persisted records; detail/edit use opaque vehicle ID; delete confirms impact. | Room v3, Auth session, domain/repository, account profile row. Empty garage, duplicate nicknames, process restart, invalid/missing route ID, failed transaction. Required type + 1–60 trimmed nickname only. | UID derived from Auth, owner-scoped DAO and UI clearing on sign-out/account switch. CRUD works offline; no sync queue. Biggest risk is data leakage through stale UI or an unscoped ID lookup. |
| VEH-002 Car/motorcycle profiles | Owner chooses CAR or MOTORCYCLE and sees only applicable fields. | Enum validation; car fuels petrol/diesel/LPG/CNG/hybrid/electric/other; motorcycle petrol/electric/other. Unsupported legacy/future enum values fail safely. | Same UID-local model and offline behavior. Risk is type/fuel mismatch hidden by UI; validate in domain/repository too. |
| VEH-003 Vehicle specifications | Owner records optional manufacturer, model, variant, year, registration number, fuel, engine capacity, tank capacity, odometer, purchase date, colour and car transmission. | Year 1885–current local year; text limits in field table; engine 1–20,000 cm³; positive capacity ≤500 applicable units; odometer 0–9,999,999.9 km at 0.1 km precision; purchase date not future; EV engine/tank inapplicable. | Registration identifier treated as sensitive: no logs/analytics/crash/notification. Local offline save. Risks: locale parsing, decimal precision, calendar/time-zone boundary. |
| VEH-004 Registration/insurance | Owner can save/view/edit optional registration number/date/expiry and insurance provider/policy/start/expiry. Past expiry remains visible/saveable; UI makes no validity claim. | Validate max lengths and pair ordering only when both dates exist; empty optional fields map to null. Partial date sets are allowed. No external verification. | Policy/registration data excluded from diagnostics and notification content. Local-only/offline. Risk: dates can be mistaken for verified legal validity; label as user-entered information. |
| VEH-005 Document vault | Later: import, list, open and delete owner vehicle documents. | System picker; PDF/JPEG/PNG; ≤10,000,000 bytes; inspect MIME and actual signature while streaming; interrupted import temp cleanup and orphan detection. | App-private file + UID/vehicle metadata; no broad storage permission/cloud URL/sync. Approved no app-layer encryption; risk remains on rooted/compromised/unlocked devices and flash erase is not guaranteed. Not M1. |
| VEH-006 Fuel logs | Later: CRUD refuelling entries and distinguish full/partial purchases. | Date, optional odometer, positive quantity (0.001 unit precision), cost, ISO currency, unit/type snapshot and optional station(≤100)/notes(≤500). EV has no fuel logs; CNG kg; incompatible units break aggregation; duplicate/historical edits/deletes recompute. | Local owner-only records, no cloud. Currency is not converted/combined. Risk: historical edits change downstream intervals; recompute from source rows. Not M1. |
| VEH-007 Mileage | Later: show full-to-full average and best compatible economy. | Start at one full reading, end next full reading; distance positive; include partial and ending fill quantity, exclude start fill. Partial-only, missing/invalid/decreasing odometer, fuel/unit change or absent baseline yields insufficient data. | Derived locally from owner rows; no EV km/L and no cross-unit aggregate. Risk: misleading results if fuel-type transitions are ignored. Not M1. |
| VEH-008 Odometer | Later: maintain dated history; M1 only persists the optional initial reading. | One canonical source for vehicle/fuel/service/standalone entries. Reject negative/decreasing values. Historical correction must remain between adjacent values; deletion/update recomputes dependent measures and prevents same-event duplicates. | UID/vehicle scope and offline Room. Risk: conflicting same-timestamp readings; define stable event identity and deterministic ordering before M3. Not M1 beyond `INITIAL`. |
| VEH-009 Service records | Later: record approved service date/category/description/centre/odometer/cost/next date/next odometer/notes. | Categories in service section; dates and odometer consistency validated; EV hides engine-oil/filter options. Optional cost uses precise currency amount and one linked expense. | Local records, owner-only; identifier-free generic notifications. Risk: cost duplication and service/odometer cross-write; single transaction in M3. |
| VEH-010 Service reminders | Later: independent date and odometer reminders by category or explicit maintenance schedule. | Upcoming/due/overdue states; date schedule 30/7/1/due at 09:00 local; odometer check on every relevant reading. Changes, time-zone shift, owner change, delete and process restart reschedule idempotently. | Existing preference and OS permission gates; no exact alarm/FCM; no bursts/repeating overdue alerts. Risk: best-effort OS scheduling is not a delivery guarantee. |
| VEH-011 Insurance reminders | Later: show in-app and best-effort alerts for saved insurance expiry. | Same date schedule and permission/preference rules; absent/partial date gives no reminder; expired is overdue and not reset silently. | No policy number/provider in notification. Local owner-scoped schedule. Risk: date/zone change or preference change can leave stale work unless rescheduled. |
| VEH-012 PUC reminders | Later: optional PUC issue/certificate/expiry with reminder only when expiry exists. | PUC absent is valid; issue cannot follow expiry if both supplied. No legal/government verification. | Sensitive identifier excluded from notifications/logs. Local-only. Risk: implying legal validity; label as user-entered. |
| VEH-013 Maintenance expenses | Later: CRUD costs in approved categories with exact minor-unit arithmetic and ISO currency. | No FX conversion or all-currency total. Linked service has one authoritative expense; editing syncs summary; expense delete leaves service without cost; service delete unlinks/preserves standalone with explicit confirmation. | Owner-local; transactional relationship changes. Risk: double counting or orphan link on partial write. |
| VEH-014 History/statistics | Later: summarize distance, odometer, economy, fuel purchased/estimated consumed, fuel/maintenance spend, cost/km, history and reminders. | All-time uses earliest/latest valid odometer; date range requires baseline at/before start plus endpoint through end. Compatible fuel/unit only; currency groups separate; insufficient data is not zero; round after aggregation. | Derived only from owner source records, local/offline. Risk: stale derived cache or misleading metric; prefer query/derived calculations and invalidate on CRUD. |

No approved requirement adds external legal verification, vehicle cloud storage, document sync, EV charging, automatic currency exchange, cross-account sharing or unlisted vehicle behavior.

## Approved later-milestone behavior

### Fuel logs and mileage — VEH-006/007

Fuel log fields: refuelling timestamp, fuel type/unit snapshot, quantity, total cost, ISO currency, full/partial indicator, optional odometer, station name (maximum 100), and notes (maximum 500). Quantity is positive, precision 0.001; amount uses exact integer minor units and valid ISO-4217 currency precision. INR is default; no exchange-rate conversion and no combined totals across currencies.

For compatible unit/type intervals, use full-to-full calculation. Start at a full fill with odometer `O0`; end at the next full fill with `O1 > O0`. Denominator includes all fuel added after the start fill through and including the ending fill, including intermediate partial fills. The start fill itself is excluded. Display km/L for petrol, diesel, LPG when measured in litres, and the liquid-fuel portion of hybrid vehicles; display km/kg for CNG. Electric vehicles have no fuel logs/economy. Other fuel types may have logs only with an explicitly valid unit; no calculation is shown until supported.

Never combine incompatible types or units in an interval or aggregate. A fuel-type/unit change breaks the interval; show insufficient data until a compatible full-to-full baseline exists. Missing or invalid readings, non-increasing endpoints, inconsistent intermediate readings, zero quantity, or insufficient data produce no result. A partial fill alone produces no mileage result. The example 10,000 km, 10 L partial, then 10,600 km and 20 L full yields 20 km/L.

For each compatible type and unit, the average uses total valid distance divided by total valid fuel. The best value is the highest valid interval ratio. Compare ratios before rounding and display values to one decimal place.

### Odometer — VEH-008

`odometer_readings` is the canonical dated history. Reject negative or decreasing readings. Historical corrections are accepted only when they remain consistent with adjacent readings. Fuel/service entries later reference or create a canonical reading rather than storing a competing current value. Updates/deletes recalculate derived values; avoid duplicate same-event readings.

### Service and independent reminders — VEH-009/010/011/012

Service categories: general servicing, engine oil replacement, oil filter replacement, air filter replacement, brake maintenance, tyre replacement, wheel alignment and balancing, battery replacement, coolant replacement, repair, inspection, other maintenance. Fields: service date, category, optional description/centre/odometer/cost/next date/next odometer/notes. Hide engine-oil and oil-filter options for electric vehicles; keep other relevant categories available.

Reminders are independently keyed by service category or explicit schedule. Completing one maintenance activity must not cancel another category’s reminder. Date reminders use 30, 7, and 1 day offsets and the due date, targeted for 09:00 in the current device time zone. Reschedule future work after time-zone changes; use unique owner/reminder/revision/offset work IDs; no exact-alarm permission; do not replay missed offsets as bursts or repeat overdue notices daily. Odometer reminders reevaluate after each relevant reading. Keep in-app upcoming/due/overdue states when notification preference or Android permission is off. Notifications are best-effort and generic.

Insurance and optional PUC expiry use the same date schedule. PUC is optional. Respect the existing per-account vehicle-maintenance preference, Android notification permission, owner session, account switching, sign-out, vehicle deletion, and reminder edits/deletes. No remote FCM scheduling.

### Documents — VEH-005

Categories: RC, insurance policy, PUC certificate, service invoice, purchase invoice, warranty, other vehicle document. Use Android’s system picker; accept PDF, JPEG/JPG, PNG up to 10,000,000 bytes per file. Validate declared MIME, file signature/content, and size while streaming. Copy to a safe owner/vehicle/document-scoped app-private path using a temporary file followed by atomic rename. Never persist a public URL or source URI. Restrict temporary content URI access to the viewer. Recover interrupted imports and delete unreferenced files; never expose another UID’s file. No broad storage permission or cloud upload.

### Maintenance expenses — VEH-013

Categories: general servicing, spare parts, repairs, tyres, battery, labour charges, other maintenance. Expense date/category/positive amount/currency are required; use exact minor-unit arithmetic. If a service has a cost, one linked expense row is authoritative. Editing the expense updates its service summary. Deleting the expense leaves the service without a cost. Deleting a service unlinks but preserves its expense as a standalone expense, with a confirmation that explains the result.

### Statistics — VEH-014

All statistics are derived from source rows. All-time is default; offer calendar-year and custom inclusive local-date ranges. Total recorded distance uses the earliest applicable valid odometer baseline at/before the range start and latest valid reading through the range end; all-time uses the earliest and latest valid readings. If the baseline or endpoint is absent, show insufficient data, not zero. Latest odometer is the latest dated valid reading.

Average fuel economy is distance-weighted across valid compatible full-to-full intervals; best is the maximum valid interval. Total fuel purchased is all logged fuel quantities in the selected range. Estimated fuel consumed is only quantity attributed to valid full-to-full intervals; label it separately. Total fuel expenditure and total maintenance expenditure are grouped by ISO currency and never added across currencies. Fuel cost/km is shown only where valid interval cost and distance share a compatible unit and currency. Rounding occurs after aggregation: economy to one decimal, odometer to 0.1 km, and currency to that ISO currency’s minor-unit precision. Missing/invalid data yields “insufficient data.”

## M1 database design

Current database version is 3. M1 registers non-destructive v1→v2 and v2→v3 migrations in order. No destructive fallback.

- `vehicles`: opaque `vehicle_id`, `owner_uid`, required `vehicle_type`/`nickname`, optional approved profile/compliance fields, created/updated timestamps. Owner is a foreign key to `user_profiles.owner_uid` with cascade deletion. Nickname is deliberately not unique.
- `odometer_readings`: opaque reading ID, owner UID, vehicle ID, reading in tenths of kilometres, timestamp, source=`INITIAL` in M1. It is a child of the matching owner/vehicle and is cascade deleted. Do not store a second current-odometer value.
- Add an owner/vehicle composite unique key/index so child foreign keys enforce ownership, and indexes needed for owner-scoped garage/detail/latest-reading queries.
- Vehicle insertion and optional initial odometer insertion are one Room transaction. Any constraint/storage failure rolls both back. Profile edits do not change odometer; the latest reading shown on details is derived.
- Existing `UserAccountDao.deleteAccountData(uid)` deletes the profile transactionally. Foreign-key cascade removes only that UID’s vehicles and odometer rows; preserve the existing Phase 04 deletion job/receipt/recovery sequence.

## M1 verification cases

Requirement-specific steps and expected results for TST-013–TST-026 and TST-190–TST-203 are recorded in the testing catalogue. None is marked PASS on partial evidence; current execution results are recorded in [TEST_STRATEGY.md](../testing/TEST_STRATEGY.md). M1 adds the following cross-cutting scenarios, while later feature execution stays outside M1:

- Create car and motorcycle; create several vehicles including duplicate nicknames; edit each approved field; delete the selected vehicle only.
- Validate required type/nickname, blank/length boundaries, years, registration and insurance date ordering, supported values, field applicability, numeric limits, and initial odometer bounds/precision.
- Verify initial odometer is one canonical history row and no vehicle odometer duplicate exists; transaction rollback leaves neither partial vehicle nor reading.
- Migrate a populated v2 database; retain profile, contacts, privacy and notification preferences; verify constraints, indexes and foreign-key cascades.
- Isolate two fake UIDs and edited vehicle routes; reject signed-out operations; sign out, preserve rows, sign back into the same UID, then switch UID without stale UI state.
- Exercise Room-backed CRUD with connectivity absent, close/reopen the app/database, and verify data after connectivity returns.
- Confirm vehicle/account deletion leaves another UID intact and existing Phase 04 recovery tests remain unchanged/passing.

## M1 milestones and verification gates

1. **M0 documents:** Complete (2026-12-14). Approved cross-document updates preserve dated Phase 04 evidence.
2. **Domain and schema:** Implemented and verified: validation, Room v3 entities, non-destructive v2→v3 migration and schema export.
3. **Repository/lifecycle:** Implemented and verified: Auth-derived UID, owner-filtered reads/writes, transactional initial reading, selective deletion and profile cascade.
4. **Compose/navigation:** Implemented and verified: garage, add/edit/detail, delete confirmation, typed routes, Home garage and signed-out/error states.
5. **Regression/report:** M1 GO on 2026-12-15. 39 JVM tests, 27 selected device tests and 6 Firebase Emulator assertions passed; build and lint passed. See [verification](../testing/PHASE_05_M1_VERIFICATION.md). M2 was subsequently authorized separately. M3–M4 remain unauthorized.

## M0 documentation updates completed

- `FEATURES.md`, `USER_STORIES.md`, `TEST_CASES.md`, and `REQUIREMENTS_TRACEABILITY_MATRIX.md`: detailed criteria/test mappings for all VEH IDs; M1 evidence is recorded in [M1 verification](../testing/PHASE_05_M1_VERIFICATION.md).
- `DATABASE_SCHEMA.md`, `ANDROID_ARCHITECTURE.md`, `SRS.md`, `API_SPECIFICATION.md`, `FIREBASE_INTEGRATION.md`: approved local data model, v3 migration, interfaces, no vehicle cloud API/path, and M1/M2-M4 boundaries.
- `SCREEN_INVENTORY.md`, `NAVIGATION_STRUCTURE.md`, `WIREFRAMES.md`: approved M1 flows and later vehicle screens.
- `NOTIFICATION_SYSTEM.md`, `OFFLINE_SYNC.md`, `DATA_RETENTION.md`, `SECURITY.md`, `ACCESS_CONTROL.md`: local-only records/files, reminder policy, deletion, and encryption limits.
- Canonical roadmap/progress, docs index, README, changelog, AGENTS, and legacy roadmap: M1 authorization and current status, no-export Phase 05 wording, and clarification that vehicle cloud buckets are unused.

VEH-001–VEH-004 passed the M1 gates recorded in [M1 verification](../testing/PHASE_05_M1_VERIFICATION.md). M2 covered VEH-005–VEH-008. M3 passed for VEH-009–VEH-013 on 2026-12-15. M4 remains unauthorized.

## M2 local implementation

Room v4 preserves the existing INITIAL readings and adds document and fuel tables. Odometer readings have a unique owner/vehicle/timestamp and an owner/vehicle/reading key. A fuel log may reference one canonical reading through an immediate composite foreign key. An identical timestamp and value reuses the reading. A fuel-only reading is removed when its fuel log is deleted or its reading changes. Standalone and INITIAL readings survive fuel deletion. Linked readings are edited through their source; INITIAL readings cannot be deleted. Changes are validated against surrounding readings in a Room transaction.

Documents are copied from the system picker to a temporary file under the app-private, hashed owner directory and opaque vehicle/document IDs. The app checks MIME, signature, size and readability before an atomic rename and metadata insertion. Files have no public URL or persisted source URI. The in-app viewer reads the private file after an ownership check. Deletion marks metadata pending before unlinking. Opening the vehicle management screen reconciles pending deletions, temporary files and unreferenced files for the active owner. Vehicle deletion removes that vehicle's files before its database cascade. Confirmed account deletion removes the target owner's files before local cascade, retaining the Phase 04 retry journal on failure.

Fuel quantities use integer thousandths and costs use integer ISO currency minor units. New entries match the configured vehicle fuel when present. Historical entries retain their type and unit. CNG uses kilograms, liquid fuels use litres, and Other requires an explicit supported unit and has no mileage calculation. Electric vehicles cannot have fuel logs. Timestamp uniqueness prevents duplicate submissions. Mileage is derived from compatible full-to-full intervals, including partial fills and the ending fill. Averages sum distance and fuel within each compatible type/unit group. Best values compare interval ratios before rounding to one decimal. Invalid or insufficient intervals produce no result.

The Vehicle Details screen links to Documents, Fuel log and mileage, and Odometer history. Each section uses the active account's local records and remains available offline with an authenticated session. Service records, reminders and expenses are implemented under the separate M3 authorization. The statistics dashboard remains outside the authorized scope.


## M3 local implementation

VEH-009 through VEH-013 use Room v5. Service records reference canonical odometer readings and derive cost from one linked maintenance expense. Editing either cost updates the same expense. Deleting a service preserves its expense as standalone. Deleting an expense leaves the service without a cost. Request IDs prevent duplicate creation on retry.

Service schedules use one independent identity per vehicle and category. The latest service in each category supplies its next thresholds. Manual changes detach the schedule from the source service. A completed or cancelled schedule stops notifying. Changing a vehicle to electric cancels active engine-oil and oil-filter schedules while preserving historical records. PUC is optional and neither PUC nor insurance information is externally verified.

Date and odometer thresholds use either condition to reach due status. The date schedule targets local 09:00 at 30, 7 and 1 calendar days before the due date and on the due date. An odometer crossing can trigger one notification for the revision. Missed days are skipped. Room delivery keys prevent repeat notifications for the same revision and offset. Android JobScheduler provides best-effort local delivery. See [notification policy](NOTIFICATION_SYSTEM.md) and [M3 verification](../testing/PHASE_05_M3_VERIFICATION.md).

VEH-014 remains outside this milestone. No vehicle cloud integration or new paid dependency is introduced.

## M4 implementation

Room v5 remains authoritative. The history repository reads one owner-scoped transaction and observes relevant table invalidations. The dashboard derives statistics and current record history without stored aggregates. See [M4 verification](../testing/PHASE_05_M4_VERIFICATION.md) for date and interval policies.
