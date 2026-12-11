import { authenticateFirebaseRequest, readFirebaseServiceAccount } from "../_shared/firebase_request.ts";
import { createGoogleAccessToken } from "../_shared/google_oauth.ts";
import { jsonResponse, preflightResponse, readJsonObject, requiredEnvironment } from "../_shared/http.ts";
import {
    buildFcmTestRequest,
    isAllowedDevelopmentAccount,
    loadOwnDeviceTokens,
    parseTestNotificationMode,
    sanitizeFcmError,
} from "../_shared/test_notification.ts";
import { consumeRateLimit } from "../_shared/supabase_admin.ts";

Deno.serve(async (request) => {
    if (request.method === "OPTIONS") return preflightResponse();
    if (request.method !== "POST") return jsonResponse({ error: "method_not_allowed" }, 405);
    const identity = await authenticateFirebaseRequest(request);
    if (!identity) return jsonResponse({ error: "unauthorized" }, 401);
    const body = await readJsonObject(request, 1024);
    const mode = body ? parseTestNotificationMode(body) : null;
    if (!mode) return jsonResponse({ error: "invalid_request" }, 400);
    if (!isAllowedDevelopmentAccount(identity.uid, Deno.env.get("FIREBASE_DEV_UIDS"))) {
        return jsonResponse({ error: "development_account_required" }, 403);
    }

    try {
        if (!await consumeRateLimit(identity.uid, "test-notification", 5, 600)) {
            return jsonResponse({ error: "test_notification_rate_limit_exceeded" }, 429);
        }
        const account = readFirebaseServiceAccount();
        const projectId = requiredEnvironment("FIREBASE_PROJECT_ID");
        const databaseUrl = validateDatabaseUrl(requiredEnvironment("FIREBASE_DATABASE_URL"));
        const accessToken = await createGoogleAccessToken(account, [
            "https://www.googleapis.com/auth/firebase.messaging",
        ]);
        const ownTokens = await loadOwnDeviceTokens(databaseUrl, identity.uid, identity.idToken);
        if (mode === "validate_only" && ownTokens.length === 0) {
            return jsonResponse({ error: "no_android_device_tokens" }, 409);
        }
        let sent = 0;
        let valid = 0;
        const failures: ReturnType<typeof sanitizeFcmError>[] = [];
        for (const token of ownTokens) {
            const eventId = `dev-${crypto.randomUUID()}`;
            const response = await fetch(
                `https://fcm.googleapis.com/v1/projects/${encodeURIComponent(projectId)}/messages:send`,
                {
                    method: "POST",
                    signal: AbortSignal.timeout(10000),
                    headers: { Authorization: `Bearer ${accessToken}`, "Content-Type": "application/json" },
                    body: JSON.stringify(buildFcmTestRequest(token, eventId, mode === "validate_only")),
                },
            );
            if (response.ok) {
                if (mode === "validate_only") valid += 1;
                else sent += 1;
            } else {
                const upstream = await response.json().catch(() => null);
                const diagnostic = sanitizeFcmError(response.status, upstream, token);
                console.error(JSON.stringify({ event: "test_notification_fcm_rejected", mode, diagnostic }));
                failures.push(diagnostic);
            }
        }
        if (mode === "validate_only") {
            return jsonResponse({
                validation_only: true,
                checked: ownTokens.length,
                valid,
                invalid: failures.length,
                errors: failures,
            }, failures.length === 0 ? 200 : 422);
        }
        return jsonResponse({ sent });
    } catch {
        return jsonResponse({ error: "test_notification_unavailable" }, 503);
    }
});

function validateDatabaseUrl(value: string): URL {
    const url = new URL(value);
    const local = ["127.0.0.1", "localhost", "10.0.2.2"].includes(url.hostname);
    if (url.protocol !== "https:" && !local) throw new Error("server configuration unavailable");
    return url;
}
