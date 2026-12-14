import { authenticateFirebaseRequest, readFirebaseServiceAccount } from "../_shared/firebase_request.ts";
import { isEmptyObject, jsonResponse, preflightResponse, readJsonObject } from "../_shared/http.ts";
import { provisionSupabaseAuthenticatedRole } from "../_shared/identity_claims.ts";

Deno.serve(async (request) => {
    if (request.method === "OPTIONS") return preflightResponse();
    if (request.method !== "POST") return jsonResponse({ error: "method_not_allowed" }, 405);
    const identity = await authenticateFirebaseRequest(request);
    if (!identity) return jsonResponse({ error: "unauthorized" }, 401);
    const body = await readJsonObject(request, 1024);
    if (!body || !isEmptyObject(body)) return jsonResponse({ error: "invalid_request" }, 400);
    try {
        const account = readFirebaseServiceAccount();
        await provisionSupabaseAuthenticatedRole(
            account,
            identity.uid,
            identity.firebaseAccount.customAttributes,
        );
        return jsonResponse({ ready: true });
    } catch {
        return jsonResponse({ error: "identity_provisioning_unavailable" }, 503);
    }
});
