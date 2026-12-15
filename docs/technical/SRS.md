# Software Requirements Specification

**Status:** Proposed. No implementation exists. All 13 modules are in [BRD](../business/BRD.md) and [Feature Catalogue](../business/FEATURES.md).

Phase 04 (USR-001–USR-012) is complete. Phase 05 remains IN PROGRESS; M1 VEH-001–VEH-004 passed on 2026-12-15. Vehicle profiles are Room-local and owner-scoped; no vehicle cloud sync/backup/export path is approved. VEH-005–VEH-014 remain unauthorized and unimplemented. See the [Phase 05 design](PHASE_05_VEHICLE_MANAGEMENT.md), [traceability matrix](../testing/REQUIREMENTS_TRACEABILITY_MATRIX.md), and [M1 verification](../testing/PHASE_05_M1_VERIFICATION.md).

## Non-functional requirements
- Security: authenticated trip-member rules, leader-only actions, default deny and rules tests before access.
- Privacy: local-first, minimum data, explicit/revocable location/mic, retention/deletion.
- Offline: local records usable; idempotent sync; never replay location as live.
- Availability: best effort within free tiers; no emergency, route, map, voice or network SLA.
- Performance: define measurable launch, response, sync and battery targets before coding.
- Accessibility: TalkBack, scalable text, contrast, 48dp targets, reduced motion and stationary workflows.
- Compatibility: choose Android SDK/device matrix in Phase 02.
- Reliability: recoverable errors, bounded retries and no silent data loss.
- Cost: zero investment, Firebase Spark, no billing/payment, paid API or rented hosting.

## Open decisions
Jurisdiction, minimum Android version, currency, retention, rules-only invites/transfers, route key model, voice connectivity, cloud backup, and Supabase compatibility with the no-separate-backend constraint.
