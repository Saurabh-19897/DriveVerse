# Deployment Plan

Planning only; no build, workflow, signing config, release artifact or cloud environment exists.

## Local/signing
Build only in an authorized implementation phase with pinned user-owned tools. Keep keystore/password outside repo in secure user-controlled storage; never expose in Git, logs or artifacts.

## CI/distribution
Recheck Actions included quota, Spark eligibility and App Distribution limits. No paid runners or billing. Trusted credentials stay outside Android/repo. Do not add fake workflows.

## Contest
Use approved user-controlled delivery, APK checksum/signature, install steps, limitations and simulated demo. No publishing or push to main authorized in Phase 01.
