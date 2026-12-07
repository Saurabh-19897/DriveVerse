# Dependency-Aware Development Roadmap

Implementation is authorized one phase at a time by this roadmap and explicit project-owner instructions. Phase 02 is currently authorized. Security, privacy, offline support and tests are gates throughout.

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

## Phase 03 — Firebase and Supabase configuration

- **Objectives:** Configure only explicitly approved free services.
- **Dependencies:** 02
- **Deliverables:** Local emulator config and rules.
- **Testing:** Rules denial/token/RLS tests.
- **Entry criteria:** Explicit Phase 03 authorization, Spark/Free only, no billing; Supabase architecture is approved but still must pass security and quota review.
- **Exit criteria:** No secrets; rules validated.

## Phase 04 — Authentication and user management

- **Objectives:** Identity, profiles, consent and account lifecycle.
- **Dependencies:** 02–03
- **Deliverables:** Auth flows and local profile.
- **Testing:** Auth, denial, isolation tests.
- **Entry criteria:** Phase 03 authorized.
- **Exit criteria:** Account isolation/deletion verified.

## Phase 05 — Vehicle management

- **Objectives:** Local records, documents and reminders.
- **Dependencies:** 02–04
- **Deliverables:** Room-backed vehicle module.
- **Testing:** CRUD, validation, offline.
- **Entry criteria:** Local storage baseline.
- **Exit criteria:** Ownership and offline behavior verified.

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
