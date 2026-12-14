# Data Retention and Deletion

Proposed periods need approval. Phase 04 implements deletion for Firebase identity, the caller's known profile photo and device token, and local UID-owned profile/settings/contact rows. No cleanup for future vehicle/trip/business data exists because those paths are not implemented.

| Data | Default | Proposed retention | Deletion |
|---|---|---|---|
| Current location | RTDB only during opted-in trip | Replace point; delete on stop; 24-hour cleanup safety bound | Stop writes immediately, delete, verify |
| Location history | Not collected by default | None absent separate consent | User/trip deletion |
| Chat/signaling | Local/minimal RTDB if enabled | Trip lifetime + 30 days proposed; signaling at session end | Policy and idempotent cleanup |
| Voice | Local by default | Until user deletion | No cloud storage approved |
| Trip/expense/journal | Local | Until user deletes/exports | User control |
| Photos/docs | App-private local | Until deleted | User deletion/export |
| Emergency contacts | Local profile | Until removed/account deletion | User/account deletion |
| Account | Firebase Auth if enabled | Until deletion plus provider/legal exceptions | Coordinated account/data deletion |
| Profile, preferences, emergency contacts | UID-scoped Room on the device | Until user removal or account deletion | Firebase identity deletion followed by transactionally removing local rows; contacts are never cloud-synced |
| Profile photo | Private Supabase Storage object referenced by local profile path | Until user removal or account deletion | Existing authenticated owner-checked delete function; account deletion retries known photo cleanup before deleting the Firebase identity |
| Device notification token | Firebase RTDB self-owned token path and Firebase Messaging registration | While this account/device opts in | Attempt own-path removal and FCM token invalidation on logout/deletion; local category preferences default off |
| Diagnostics | Provider-controlled | Verify terms before release | Minimize and document controls |

Deletion reports partial failure honestly. Revocation stops new location writes immediately even if remote cleanup fails.
