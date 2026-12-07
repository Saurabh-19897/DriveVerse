# Supabase Integration Plan — Approved, Future Phase Only

The project owner approved Supabase Free Edge Functions and private Storage as part of the hybrid Firebase/Supabase architecture. No project, CLI config, migration, function or bucket is created in Phase 02. Configure only in an explicitly authorized later phase and never enable billing or require a payment method.

When the approved integration phase begins: use private buckets, RLS ownership/membership, and trusted TypeScript functions that verify Firebase JWT signature, issuer, audience and expiry and check membership. Keep service-role secrets server-side. Free-tier limits and inactivity pause behavior must be rechecked against official terms at that time; no SLA or uninterrupted availability is assumed. This document is an approved plan, not implemented or verified integration.
