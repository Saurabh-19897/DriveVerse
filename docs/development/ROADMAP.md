# Dependency-Aware Development Roadmap

Implementation is authorized one phase at a time by this roadmap and explicit project-owner instructions. Phase 03 local integration and Phase 04 USR-001–USR-012 are complete. Phase 05 M0 is approved and M1 and M2 passed. M3 passed for VEH-009–VEH-013 on 2026-12-15. VEH-014 and later business functionality remain unauthorized. Security, privacy, offline support and tests are gates throughout.

## Phase 01 — Documentation and repository foundation

- **Objectives:** Baseline docs, IDs, architecture and traceability.
- **Dependencies:** None
- **Deliverables:** Reviewed documentation baseline.
- **Testing:** Links, IDs, criteria, official sources and contradiction scan.
- **Entry criteria:** Scope approved.
- **Exit criteria:** Docs reviewed; no business code/cloud resources.

## Phase 02 — Android foundation and design system

- **Objectives:** Android app skeleton, build conventions, accessible design system and primary navigation shell.
- **Dependencies:** 01
- **Deliverables:** Android source/build configuration, theme and reusable UI foundation, onboarding and primary shell screens, typed navigation, local preference foundation, and automated tests. No business-service or cloud implementation.
- **Testing:** Debug build, unit tests, lint, and instrumentation tests when a device/emulator is available. Record actual command and result.
- **Entry criteria:** Phase 01 approved.
- **Exit criteria:** Repeatable documented build, accessible foundation UI, tested preference/navigation foundation, and synchronized progress/docs. No cloud services or business feature is marked complete.

## Phase 03 — Hybrid cloud integration and infrastructure foundation

- **Objectives:** Implement local Android adapters and secure Firebase Spark/Supabase Free integration foundations without assuming live projects or paid services.
- **Dependencies:** 02
- **Deliverables:** Firebase Auth/RTDB/FCM/Crashlytics adapters, deny-by-default RTDB rules and emulator coverage; Supabase Edge Functions with manual Firebase-token verification, private-storage/rate-limit migration and function tests; MapLibre and server-side routing/provider boundaries; synchronized security, setup and test documentation.
- **Testing:** Android build/unit/lint, Firebase Auth/RTDB emulator rules, Deno function tests, and Supabase pgTAP security tests when a local runtime is available. Record actual results. Live checks require confirmed project IDs, verified free plans, secure credentials and project-owner deployment authorization.
- **Entry criteria:** Explicit Phase 03 authorization, Spark/Free only, no billing; Supabase architecture approved; free-tier quotas and provider server-side keys reviewed.
- **Exit criteria:** Local code and tests pass; no secrets are committed; rules and SQL security tests are validated; live deployment remains separately gated by confirmed project prerequisites. Business features remain outside this phase.
- **Status (2026-12-11): COMPLETE.** The project owner marked the approved local integration foundation complete. Recorded local evidence includes Deno tests, all four Function entrypoint type-checks, Firebase emulator rules, pgTAP, and staged Android build/unit/lint checks. Live Firebase service-account/IAM verification, refreshed hosted plan checks, remote connectivity and intended-device FCM delivery remain unverified; no remote deployment was performed. These remain live-use/deployment gates, not Phase 03 implementation work.

## Phase 04 — Authentication and user management

- **Objectives:** Identity, profiles, consent and account lifecycle.
- **Dependencies:** 02–03
- **Deliverables:** Firebase email/password and Google sign-in, verification and reset flows; UID-scoped Room profile/preferences/contacts; profile photo through the existing private-storage function; notification token lifecycle; safe logout and recoverable account deletion; synchronized docs and tests.
- **Testing:** Auth and RTDB emulator tests, Room migration/ownership tests, form and ViewModel tests, Edge Function security reuse, and Android builds/UI checks where local tooling and a device are available.
- **Entry criteria:** Phase 03 exit criteria met and Phase 04 explicitly authorized by the project owner. **MET 2026-12-11** for USR-001 through USR-012 only.
- **Status (2026-12-12): IN PROGRESS.** The project owner authorized the narrowly scoped hosted Phase 04 deployment. Four reviewed migrations and only `private-storage` plus `provision-firebase-role` are deployed to Supabase `ncxjwirolzxdegvbywxv`; required Firebase secrets were uploaded securely. Firebase project configuration and providers were not changed. Hosted valid-token flows and most Android feature flows remain unverified. The connected Compose navigation and Room migration instrumentation tests passed 2/2, but the test runner left the physical device without the app installed; device actions are paused pending owner direction. Phase 05 remains unauthorized.
- **Current status (2026-12-14): COMPLETE.** All mandatory USR-001–USR-012 acceptance criteria are evidenced. The owner manually verified in live Firebase RTDB that Account A's original registration existed before sign-out, was absent after sign-out, and remained absent after successful sign-in created a registration with a different key. This owner-reported manual check closes USR-009/USR-012. The separately built exact-key instrumentation harness was not executed and is not counted as passed. Google failure handling passed 3/3 unit and 3/3 instrumentation tests with a simulated provider configuration error; account-deletion recovery passed 10/10. No cloud resource, plan or security configuration changed during this acceptance closure.
- **Exit criteria:** MET 2026-12-14. Auth/session recovery works; profiles/preferences/contacts are isolated by Firebase UID; deletion and token cleanup have verified failure recovery; local security/build checks and acceptance results are recorded.

## Phase 05 — Vehicle management

- **Objectives:** Local-only vehicle profiles, UID isolation, initial odometer persistence and account cleanup.
- **Dependencies:** Completed Phases 02–04; Room v2 account/profile schema; active Firebase Auth session.
- **Milestones:** M0 approved requirements/design (complete); M1 VEH-001–VEH-004 only; M2 VEH-005–VEH-008 documents, fuel logs, mileage and odometer; M3 VEH-009–VEH-013 service, reminders and maintenance expenses; M4 VEH-014 history/statistics. M4 requires separate authorization.
- **M1 deliverables:** Non-destructive Room v2→v3 migration; owner-scoped vehicle and minimum odometer entities; domain validation; repository/Hilt; garage/add/edit/detail/delete and Home garage integration; offline local CRUD; profile-cascade account cleanup preserving Phase 04 recovery; tests.
- **Not in scope:** Vehicle cloud paths, Firebase Storage, Supabase vehicle uploads, cross-device synchronization, cloud backup/export, service/reminder/expense/statistics behavior, or any VEH-009–VEH-014 implementation.
- **Entry criteria:** M0 decisions approved; Phase 04 complete; no unresolved product decision blocking VEH-001–VEH-004; preserve existing user/device test data.
- **Exit criteria:** VEH-001–VEH-004 evidence; populated v2→v3 migration preserves Phase 04 data; transactional initial odometer; owner-scoped CRUD; sign-out/account-switch isolation; target-account deletion cascade and existing deletion recovery; tests/build/lint results recorded. No PASS without evidence.
- **Status (2026-12-15): IN PROGRESS; M1, M2 and M3 GO.** VEH-001–VEH-008 passed their scoped verification gates. M2 passed 46 JVM tests, 33 selected device tests, 5 temporary device checks and 6 Firebase Emulator assertions. Build and lint passed. See [M1 verification](../testing/PHASE_05_M1_VERIFICATION.md) and [M2 verification](../testing/PHASE_05_M2_VERIFICATION.md). VEH-009–VEH-013 PASS under M3 authorization. VEH-014 remains NOT STARTED and unauthorized.

### M3 verification closure — 2026-12-15

M3 **GO** for VEH-009–VEH-013. The final scoped automated checks passed 113/113, with device notification, lifecycle, offline and account-isolation evidence. Build and lint passed. See [M3 verification](../testing/PHASE_05_M3_VERIFICATION.md) for limitations and historical exclusions. M4 remains unauthorized.

## Phase 06 — Trip planning and maps

- **Objectives:** Planner, map adapter and manual fallback.
- **Dependencies:** 02–05
- **Deliverables:** Trip planner/map boundary.
- **Testing:** Attribution, quota, offline.
- **Entry criteria:** Provider/key/privacy verified.
- **Exit criteria:** No paid maps; fallback works.

## Phase 07 — Convoy management

- **Objectives:** Membership, leader and invitations.
- **Dependencies:** 03,04,06
- **Deliverables:** Trip-scoped operations.
- **Testing:** Adversarial membership/replay.
- **Entry criteria:** Rules-only security proven or defer.
- **Exit criteria:** No self-promotion/cross-trip access.

## Phase 08 — Real-time GPS tracking

- **Objectives:** Consent and bounded location exchange.
- **Dependencies:** 03,06–07
- **Deliverables:** Foreground location/freshness.
- **Testing:** Permission, battery, lifecycle, quota.
- **Entry criteria:** Background limits reviewed.
- **Exit criteria:** Revocation stops updates; stale data labeled.

## Phase 09 — Milestones and smart pit stops

- **Objectives:** Progress and free-data suggestions.
- **Dependencies:** 06–08
- **Deliverables:** Milestone/place adapters.
- **Testing:** Duplicate/accuracy/provider failure.
- **Entry criteria:** Source verified.
- **Exit criteria:** Manual stop available.

## Phase 10 — Communication and push notifications

- **Objectives:** Chat, FCM and voice feasibility.
- **Dependencies:** 03,06,08–09
- **Deliverables:** Text and best-effort notices.
- **Testing:** Delivery, abuse, NAT.
- **Entry criteria:** No client secrets; fallback.
- **Exit criteria:** FCM not emergency channel.

## Phase 11 — Emergency assistance

- **Objectives:** SOS UX and contact/help actions.
- **Dependencies:** 03,07,10
- **Deliverables:** Best-effort assistance.
- **Testing:** Misfire, permission, delivery failure.
- **Entry criteria:** Safety/legal review.
- **Exit criteria:** Disclaimer clear.

## Phase 12 — Expense management

- **Objectives:** Local/shared ledger and splits.
- **Dependencies:** 03,06,12
- **Deliverables:** Expense flows.
- **Testing:** Rounding, duplicates, conflicts.
- **Entry criteria:** Currency rules set.
- **Exit criteria:** Balances reconcile.

## Phase 13 — Trip memories and document storage

- **Objectives:** Local memories; review approved backup.
- **Dependencies:** 03,05,13
- **Deliverables:** Journal and local files.
- **Testing:** Privacy, size, export, deletion.
- **Entry criteria:** Storage boundary approved.
- **Exit criteria:** No Firebase Storage/hidden backup.

## Phase 14 — Gamification

- **Objectives:** Local achievements and stats.
- **Dependencies:** 04,06,09,12
- **Deliverables:** Badge rules/UI.
- **Testing:** Idempotent awards.
- **Entry criteria:** Metric definitions.
- **Exit criteria:** No misleading exposure.

## Phase 15 — Offline synchronization

- **Objectives:** Queues and reconciliation.
- **Dependencies:** 02–14
- **Deliverables:** Sync engine and status UX.
- **Testing:** Conflict, replay, duplicate, clock skew.
- **Entry criteria:** Authority per entity defined.
- **Exit criteria:** No stale location replay.

## Phase 16 — Testing, security and performance

- **Objectives:** Full QA/security across modules.
- **Dependencies:** 02–15
- **Deliverables:** Evidence-backed reports.
- **Testing:** Unit/integration/rules/UI/device/quota.
- **Entry criteria:** Candidate feature-complete.
- **Exit criteria:** No critical gaps; evidence recorded.

## Phase 17 — Deployment and contest preparation

- **Objectives:** Build/sign/distribute within approved free means.
- **Dependencies:** 16
- **Deliverables:** Contest materials/APK if authorized.
- **Testing:** Reproducibility, signing, demo, privacy.
- **Entry criteria:** Release and signing authorized.
- **Exit criteria:** No secrets/payment/publish without approval.
