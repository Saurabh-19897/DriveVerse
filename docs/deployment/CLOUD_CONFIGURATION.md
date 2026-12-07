# Cloud Configuration — Future Instructions Only

No cloud changes executed. Phase 02 authorizes Android foundation work only. No billing account/payment, Blaze, Firebase Functions/Storage, SMS, paid API or service is permitted.

## Firebase Spark (only after Phase 03 authorization)
1. Confirm ownership and no linked billing account.
2. Create/select Firebase project on Spark.
3. Register Android app and obtain config through trusted process.
4. Enable email/password and Google only; no SMS.
5. Create RTDB locked/default-deny. Author rules and emulator positive/adversarial tests before client access; enforce trip membership, own fields and leader-only actions.
6. Enable FCM/Crashlytics/App Distribution only if needed; verify current no-cost eligibility.
7. Monitor quota and degrade locally; never auto-upgrade.

## Supabase Free (approved future target only)
Do not create or configure a project in Phase 02. In its separately authorized integration phase: no payment details, private buckets, strict RLS, verified Firebase tokens where applicable, protected secrets, and quota/pause behavior must be reviewed before use.

## OpenRouteService
Verify current free limits, terms, key restrictions, cache and privacy. APK keys are extractable; use only approved design. No unapproved proxy; manual fallback.
