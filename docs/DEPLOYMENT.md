# Deployment

**Status:** Planning guidance only. There is no Android build, Firebase project, workflow, signing configuration, or release artifact yet. No cloud resource was provisioned.

## Zero-cost release policy

- Do not enable Firebase Blaze or Google Cloud billing, add a payment method, or provision paid infrastructure.
- Use only Firebase features available on Spark. Cloud Functions and Cloud Storage are excluded.
- Build Android locally. GitHub Actions may run only within the account's included free quota; keep workflows minimal and stop them when quota is exhausted. Never enable paid overage.
- Distribute test APKs directly or through Firebase App Distribution, currently listed by Firebase as no-cost. Tester limits and project setup still apply.
- A Play Store release is not assumed; developer registration has a fee. Do not make Play publishing a prerequisite.

## Environment and secrets

- Keep debug and release application identifiers/configuration distinct where practical, while retaining Spark.
- Android Firebase configuration is public and must be protected by strict Realtime Database rules; it is not authorization.
- Never commit service account JSON, server credentials, signing keys, passwords, keystores, private API tokens, or user location data.
- Generate any release key on the owner's machine, back it up securely offline, and keep it outside Git. Do not upload signing credentials to third-party CI. If safe key custody is unavailable, distribute debug/test builds only.

## Future build and release procedure

1. Build and run checks locally using pinned tool versions.
2. Validate offline mode, permission denial, Firebase rules, Spark quota behavior, and stale-location handling.
3. Review dependency licenses and confirm no feature requires paid services or payment details.
4. Produce a signed APK only on a trusted workstation; verify package identity and checksum.
5. Share through direct transfer or Firebase App Distribution with an allowlisted tester group; remove tester access when testing ends.

## Service limits

- Realtime Database Spark currently includes 1 GB stored, 10 GB/month downloaded, and 100 simultaneous connections. Storage/download quota exhaustion can suspend access; connections over the cap can be rejected. Verify limits before release and keep headroom.
- OpenFreeMap public tiles are free but as-is without an SLA. Follow current attribution and offline download terms. A map outage must not block local trip/vehicle data.
- FCM is free but best effort. Local notifications depend on Android permissions and scheduling. Neither is guaranteed for emergencies.
- WebRTC without TURN may fail behind NAT/firewalls. Reliable relaying is outside zero-investment scope.

## Official references to re-check

- [Firebase plans and no-cost products](https://firebase.google.com/docs/projects/billing/firebase-pricing-plans)
- [Realtime Database quotas](https://firebase.google.com/docs/database/usage/limits) and [Spark billing behavior](https://firebase.google.com/docs/database/usage/billing)
- [Firebase App Distribution tester limits](https://firebase.google.com/docs/app-distribution/troubleshooting)
- [OpenFreeMap terms](https://openfreemap.org/tos/) and [OpenStreetMap tile usage policy](https://operations.osmfoundation.org/policies/tiles/)
- [GitHub Actions billing and usage](https://docs.github.com/en/actions/concepts/billing-and-usage)

## Rollback and incident response

Keep prior APKs and checksums locally and publish a corrected build when needed. Provide a clear way to stop location sharing and remove tester access. If service limits or outages prevent safe operation, disable the affected feature or fall back to local/manual operation rather than upgrading or incurring cost.

> Canonical expanded documentation: [deployment/DEPLOYMENT.md](deployment/DEPLOYMENT.md). This legacy document is retained to preserve existing content.
