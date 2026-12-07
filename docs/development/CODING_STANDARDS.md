# Coding Standards

- Kotlin naming/style follows official conventions; immutable defaults and explicit nullability.
- TypeScript strict types and request schemas; verify, do not merely decode, JWTs.
- Clean Architecture dependencies point inward; domain stays platform-free; modularize when justified.
- Constructor injection; Hilt when useful. Avoid unnecessary dependencies.
- Immutable UI state, one-way events, lifecycle-aware Flow, structured cancellation.
- Typed errors; no swallowed failures; preserve local data.
- Minimal logs; never log credentials, precise location, contacts, documents or tokens.
- Room migrations; DataStore for small preferences; app-private files.
- Validate at trust boundaries/rules; UI is not authorization.
- Central Version Catalog; review versions, license, maintenance, permissions and payment requirements.
- Stable Feature IDs in docs/tests; documented database names.
- Add unit/integration/UI and negative tests; sync schema/privacy/trace/progress.
- Focused branch/commits; no secrets/user data; never push main directly.
- Definition of done: criteria, rules/security, offline/permission/failure states, tests with evidence, synchronized docs, no paid dependency or unauthorized scope.
