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

### Approved Phase 05 retention plan (implementation gated by milestone)

M1 vehicle profiles and initial odometer readings stay in Room until the user deletes a vehicle or the account. Vehicle deletion cascades its odometer children. Account deletion removes the target `user_profiles` row and, by FK cascade, only its vehicles and readings in the existing recoverable Phase 04 workflow; do not remove another UID's records. Sign-out is not deletion. Future M2 documents stay in app-private local files only and must be removed with their vehicle/account, with interrupted imports and orphan recovery. App-layer encryption, cloud backup/sync, export/restore and recovery on a different device are not provided. App-private sandboxing does not protect against rooted/compromised or unlocked-device access, and flash deletion is not guaranteed physical erasure. Each later milestone must add cleanup in the same milestone that introduces persistent records or files.

M2 stores document metadata and fuel/odometer history in Room. Documents stay in app-private files until deletion. Vehicle deletion unlinks that vehicle's files before the Room cascade. Confirmed account deletion unlinks the owner's files before the local cascade; cleanup failures retain the existing deletion job for retry. Opening a vehicle management section reconciles pending document deletions and unreferenced files for the current owner. Sign-out preserves these records and files.

## Phase 05 M3 retention

Service records, expenses, schedules and delivery state remain on the device for the owning account. Deleting a service preserves its linked expense as standalone. Deleting an expense removes the service cost summary. Vehicle deletion cascades its records and cancels its visible notices. Confirmed account deletion uses the existing recovery workflow and removes the target UID’s records and notices. No cloud backup is provided.
