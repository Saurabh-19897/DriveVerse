import { createGoogleAccessToken } from "./google_oauth.ts";
import { FirebaseServiceAccount } from "./firebase_request.ts";

const IDENTITY_TOOLKIT_SCOPE = "https://www.googleapis.com/auth/identitytoolkit";
const ACCOUNTS_ENDPOINT = "https://identitytoolkit.googleapis.com/v1/accounts";

export function withSupabaseAuthenticatedRole(existingAttributes: string | undefined): string {
    let current: Record<string, unknown> = {};
    if (existingAttributes) {
        try {
            const parsed: unknown = JSON.parse(existingAttributes);
            if (parsed && typeof parsed === "object" && !Array.isArray(parsed)) {
                current = parsed as Record<string, unknown>;
            }
        } catch {
            throw new Error("Firebase custom claims could not be read");
        }
    }
    const attributes = JSON.stringify({ ...current, role: "authenticated" });
    if (attributes.length > 1000) throw new Error("Firebase custom claims are too large");
    return attributes;
}

export async function provisionSupabaseAuthenticatedRole(
    account: FirebaseServiceAccount,
    uid: string,
    fetcher: typeof fetch = fetch,
): Promise<void> {
    if (!uid || uid.length > 128) throw new Error("invalid identity");
    const accessToken = await createGoogleAccessToken(account, [IDENTITY_TOOLKIT_SCOPE], fetcher);
    const headers = {
        Authorization: `Bearer ${accessToken}`,
        "Content-Type": "application/json",
        Accept: "application/json",
    };
    const lookup = await fetcher(`${ACCOUNTS_ENDPOINT}:lookup`, {
        method: "POST",
        signal: AbortSignal.timeout(8000),
        headers,
        body: JSON.stringify({ localId: [uid] }),
    });
    if (!lookup.ok) throw new Error("Firebase account lookup failed");
    const lookupBody: unknown = await lookup.json();
    const users = lookupBody && typeof lookupBody === "object"
        ? (lookupBody as { users?: unknown }).users
        : null;
    if (!Array.isArray(users) || users.length !== 1 || !users[0] || typeof users[0] !== "object") {
        throw new Error("Firebase account lookup failed");
    }
    const current = users[0] as { localId?: unknown; customAttributes?: unknown };
    if (current.localId !== uid) throw new Error("Firebase account lookup failed");
    const attributes = withSupabaseAuthenticatedRole(
        typeof current.customAttributes === "string" ? current.customAttributes : undefined,
    );
    const update = await fetcher(`${ACCOUNTS_ENDPOINT}:update`, {
        method: "POST",
        signal: AbortSignal.timeout(8000),
        headers,
        body: JSON.stringify({ localId: uid, customAttributes: attributes }),
    });
    if (!update.ok) throw new Error("Firebase role provisioning failed");
}
