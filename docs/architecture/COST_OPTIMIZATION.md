# Free-Tier Limits and Cost Controls

**Verified 2026-12-06.** Recheck before implementation/release. These are not production capacity guarantees.

| Service | Allowance/condition | Risk/fallback | Official source |
|---|---|---|---|
| Firebase RTDB Spark | 1 GB stored, 10 GB/month downloads, 100 concurrent connections | Hard limits may interrupt service; scope listeners, coalesce writes, bound data; local fallback. | [Pricing](https://firebase.google.com/pricing), [billing](https://firebase.google.com/docs/database/usage/billing), [limits](https://firebase.google.com/docs/database/usage/limits) |
| Firebase Auth | Most non-phone methods no-cost; phone/SMS is paid/not Spark | Email/password and Google only; recheck per-provider limits. | [Plans](https://firebase.google.com/docs/projects/billing/firebase-pricing-plans), [limits](https://firebase.google.com/docs/auth/limits) |
| FCM, Crashlytics, App Distribution | Listed no-cost; product limits still apply | Best effort; local/manual fallback. | [Firebase pricing](https://firebase.google.com/pricing), [FCM](https://firebase.google.com/products/cloud-messaging) |
| Supabase Free (unapproved) | 2 projects; 500 MB DB/project; 1 GB Storage; 5 GB cached + 5 GB uncached egress; 500k function calls; 50k MAU; pauses after 1 week inactivity; no SLA | Pause/quota may disable cloud features; local fallback. Resolve ADR-003. | [Pricing](https://supabase.com/pricing), [billing](https://supabase.com/docs/guides/platform/billing-on-supabase), [function limits](https://supabase.com/docs/guides/functions/limits) |
| OpenFreeMap | Homepage says no request/view limit; no SLA/support; offline download max 3,000 tiles/50 MB, 4 parallel requests, user-started | May change; manual/no-map fallback. | [Service/terms](https://openfreemap.org/) |
| OpenRouteService | Exact current standard quota not confirmed from accessible official table during review | Treat as unverified; manual fallback. | [Plans](https://openrouteservice.org/plans/), [API docs](https://openrouteservice.org/dev/#/api-docs) |
| GitHub Actions | Included usage varies by account/repository | Verify quota; minimize jobs/artifacts; no paid runners. | [Billing](https://docs.github.com/en/billing/concepts/product-billing/github-actions) |

No workload or target scale is verified. Estimate convoy concurrency, update rate, payload, listeners, retention, route calls and file egress before coding. Keep headroom, scope listeners, debounce routes, cache only within terms and bound retries.
