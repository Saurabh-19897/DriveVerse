# Development guidelines

- Follow SOLID principles and Clean Architecture.
- Follow Kotlin coding conventions.
- Implement modular, reusable, and maintainable code.
- Use dependency injection wherever appropriate.
- Never hardcode sensitive credentials.
- Preserve the mandatory zero-investment constraint: no paid API, billing account, payment method, Firebase Blaze upgrade, Google Cloud billing, paid hosting, or dependency requiring payment details.
- Keep Firebase on Spark. Do not add Cloud Functions, Cloud Storage, SMS authentication, Google Maps APIs, or a separately hosted backend.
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

Follow the currently authorized phase. The current task is architecture and project-foundation documentation only; do not implement business features or provision Firebase/cloud resources. Future implementation phases require explicit authorization.
