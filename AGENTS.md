# Development guidelines

- Follow SOLID principles and Clean Architecture.
- Follow Kotlin coding conventions.
- Implement modular, reusable, and maintainable code.
- Use dependency injection wherever appropriate.
- Never hardcode sensitive credentials.
- Preserve the mandatory zero-investment constraint: no paid API, billing account, payment method, Firebase Blaze upgrade, Google Cloud billing, paid hosting, or dependency requiring payment details.
- Keep Firebase on Spark and Supabase on Free. Do not add Firebase Cloud Functions, Firebase Cloud Storage, SMS authentication, Google Maps APIs, paid hosting, or paid dependencies. Supabase Edge Functions and private Storage are approved for later phases only; do not configure or deploy them in Phase 02.
- Prefer local-first behavior; document free-tier, platform, availability, and scale limits instead of claiming unsupported reliability.
- Never commit service account credentials, signing keys, passwords, private API credentials, runtime user data, or personal location data.
- Require strict authenticated, trip-member-specific Realtime Database rules and leader-only permissions; validate rules before client access.
- Require explicit location sharing consent and stop updates on trip exit/completion or consent revocation.
- Implement features module by module.
- Do not modify unrelated working functionality.
- Maintain proper error handling and logging.
- Write unit and integration tests.
- Keep documentation synchronized with implementation.
- Validate builds after every implementation phase.
- Do not introduce unnecessary dependencies.
- Prioritize user privacy and driver safety.
- Do not implement features beyond the current authorized development phase.

## Phase boundary

- Phase 01 is limited to documentation and repository foundation.
- Phase 02 authorizes Android application foundation and design system implementation.
- Future phases authorize business functionality according to `docs/development/ROADMAP.md` and explicit project-owner instructions.
- Implement and test source code only within the currently authorized phase. Do not proceed to the next phase without authorization.
- Do not request repeated approval for routine implementation decisions inside an authorized phase. Obtain project-owner approval for changes to approved business requirements or the technology architecture.
- Cloud setup and deployment are not authorized by Phase 02.
- Preserve unrelated work, update documentation and progress after each phase, and do not push directly to `main`.
- Never claim implementation or verification without evidence.

## Documentation source of truth

Read the documentation index at docs/README.md. Stable Feature IDs and acceptance criteria live in docs/business/FEATURES.md; traceability is in docs/testing/REQUIREMENTS_TRACEABILITY_MATRIX.md; feature state is in docs/development/PROGRESS.md. Preserve root-level legacy documents and their canonical links.

Do not treat proposed architecture, test specifications, quota checks or demo scenarios as implemented or verified behavior. The hybrid Firebase Spark and Supabase Free architecture is approved, but integration remains phase-gated and no cloud resource may be configured in Phase 02. Never weaken Realtime Database authorization to make a feature fit.
