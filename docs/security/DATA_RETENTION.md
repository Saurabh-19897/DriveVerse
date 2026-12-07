# Data Retention and Deletion

Proposed periods need approval; no cleanup process exists.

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
| Diagnostics | Provider-controlled | Verify terms before release | Minimize and document controls |

Deletion reports partial failure honestly. Revocation stops new location writes immediately even if remote cleanup fails.
