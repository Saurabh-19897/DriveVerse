# Firebase Integration Plan

No project/app registration exists. Future setup requires explicit authorization, stays Spark and uses no billing/payment. Enable email/password and Google only, no SMS. Create RTDB default-deny rules, write emulator tests and validate membership, ownership and leader transitions before client access. FCM is best-effort; sender credentials stay in approved trusted secrets, never client/repository. Crashlytics excludes precise location and sensitive breadcrumbs. Recheck App Distribution eligibility. Firebase client config is public and not authorization.
