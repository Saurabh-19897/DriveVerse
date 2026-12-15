# Development guidelines

- Follow SOLID principles, Clean Architecture, Kotlin conventions and TypeScript strict mode.
- Keep code modular and reusable; use dependency injection at platform boundaries.
- Keep Firebase Spark and Supabase Free. No paid APIs, paid hosting, payment details, Firebase Blaze, Google Cloud billing, Firebase Cloud Functions, Firebase Cloud Storage, SMS authentication or Google Maps APIs.
- Prefer local-first behavior. Document free-tier, platform, availability and scale limits; do not claim unsupported reliability.
- Never commit service-account credentials, signing keys, passwords, private API credentials, runtime user data or personal location data.
- Require strict authenticated, trip-member-specific Realtime Database rules and leader-only permissions before adding business-data access. Never weaken rules to fit a feature.
- Require explicit location-sharing consent. Stop updates on trip exit/completion, sign-out or consent revocation.
- Implement changes module by module. Preserve unrelated working functionality and user changes.
- Keep error handling and privacy-safe diagnostics. Do not log credentials, tokens, documents, message contents or precise location.
- Add unit/integration tests and synchronize documentation for authorized work. Never claim verification without evidence.
- Do not introduce unnecessary dependencies or work beyond the current authorized phase.

## Phase boundary

- Phase 01 covers documentation and repository foundation.
- Phase 02 covers the Android application foundation and design system.
- Phase 03 local integration foundation is complete as of 2026-12-11.
- Phase 04 authentication and user management (USR-001–USR-012) is complete, with historical evidence preserved in the canonical progress and test records.
- **Phase 05 M0 is approved. M1 and M2 passed for VEH-001–VEH-008. M3 passed for VEH-009–VEH-013 on 2026-12-15.** M3 covers local service records, reminders and maintenance expenses. VEH-014 and all later phases require separate owner authorization.
- Phase 05 remains IN PROGRESS. See docs/testing/PHASE_05_M1_VERIFICATION.md, docs/testing/PHASE_05_M2_VERIFICATION.md and docs/testing/PHASE_05_M3_VERIFICATION.md. Stop after M3 closure until the owner explicitly authorizes M4.
- Phase 05 is local-first: Room is authoritative, Auth supplies UID, no vehicle RTDB path, Firebase Storage, Supabase vehicle integration, cloud backup/export or cross-device synchronization. Preserve the approved account-deletion recovery workflow and existing Firebase rules.
- Local implementation and testing are authorized. Before any live deployment, confirm the exact Firebase and Supabase development project IDs, verify Spark/Free status, inspect existing resources, and pass the relevant security tests. Do not deploy when those checks cannot be evidenced.
- Do not enable billing or perform destructive cloud changes. Do not push directly to `main`.
- Do not request repeated approval for routine implementation decisions inside the authorized phase. Obtain project-owner approval for changes to approved business requirements or technology architecture.

## Documentation source of truth

Read the index at [docs/README.md](docs/README.md). Stable Feature IDs and acceptance criteria are in `docs/business/FEATURES.md`; traceability is in `docs/testing/REQUIREMENTS_TRACEABILITY_MATRIX.md`; current feature and phase state is in `docs/development/PROGRESS.md`. Preserve root-level legacy documents and their canonical links.

Do not treat proposed architecture, test specifications, quota checks or demo scenarios as implemented or verified behavior. The hybrid Firebase Spark and Supabase Free architecture is approved. Phase 03 keeps future trip/business paths locked and grants no client-wide Realtime Database access; Phase 04 must preserve those controls.
