# Proposed API Specification

No endpoint is approved, implemented or deployed. Supabase Edge Functions conflict with the no-separately-hosted-backend instruction; no deployable OpenAPI contract is published until resolved.

Possible trusted operations include invitation redemption, leader transfer, notification dispatch, protected file authorization and provider proxy. Require Firebase token signature/issuer/audience/expiry verification, trip membership/ownership, validation, bounded body/rate, idempotency and safe logs. Never expose service-role or FCM secrets to Android.

Until approved, use local/manual fallback or defer server-dependent behavior. Never substitute client-side checks for trusted enforcement.
