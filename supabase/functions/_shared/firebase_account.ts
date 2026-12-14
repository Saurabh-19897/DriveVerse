import type { FirebaseServiceAccount } from "./firebase_request.ts";
import { createGoogleAccessToken } from "./google_oauth.ts";

const IDENTITY_TOOLKIT_SCOPE = "https://www.googleapis.com/auth/identitytoolkit";
const FIREBASE_AUTH_API = "https://identitytoolkit.googleapis.com/v1/projects";
const ACCESS_TOKEN_CACHE_TTL_MS = 4 * 60 * 1000;

let accessTokenCache = new WeakMap<typeof fetch, { key: string; value: string; expiresAt: number }>();

export interface FirebaseAccountRecord {
    localId: string;
    disabled: false;
    validSince?: number;
    customAttributes?: string;
}

export type FirebaseAccountVerificationStage =
    | "identity_input"
    | "service_account_oauth"
    | "firebase_accounts_lookup"
    | "firebase_account_missing"
    | "firebase_account_response_invalid"
    | "firebase_account_identity_mismatch"
    | "firebase_account_disabled"
    | "firebase_account_state_invalid"
    | "firebase_revocation_metadata_invalid"
    | "firebase_session_revoked";

export class FirebaseAccountVerificationError extends Error {
    constructor(readonly stage: FirebaseAccountVerificationStage = "firebase_account_state_invalid") {
        super("Firebase account verification failed");
        this.name = "FirebaseAccountVerificationError";
    }
}

export async function lookupActiveFirebaseAccount(
    serviceAccount: FirebaseServiceAccount,
    projectId: string,
    uid: string,
    authTime: number,
    fetcher: typeof fetch = fetch,
): Promise<FirebaseAccountRecord> {
    if (
        !projectId || serviceAccount.project_id !== projectId || !uid || uid.length > 128 ||
        !Number.isSafeInteger(authTime) || authTime <= 0
    ) {
        throw new FirebaseAccountVerificationError("identity_input");
    }

    let accessToken: string;
    try {
        accessToken = await getIdentityToolkitAccessToken(serviceAccount, projectId, fetcher);
    } catch {
        throw new FirebaseAccountVerificationError("service_account_oauth");
    }

    let response: Response;
    try {
        response = await fetcher(
            `${FIREBASE_AUTH_API}/${encodeURIComponent(projectId)}/accounts:lookup`,
            {
                method: "POST",
                signal: AbortSignal.timeout(8000),
                headers: {
                    Authorization: `Bearer ${accessToken}`,
                    "Content-Type": "application/json",
                    Accept: "application/json",
                },
                body: JSON.stringify({ localId: [uid] }),
            },
        );
    } catch {
        throw new FirebaseAccountVerificationError("firebase_accounts_lookup");
    }
    if (!response.ok) throw new FirebaseAccountVerificationError("firebase_accounts_lookup");

    let body: unknown;
    try {
        body = await response.json();
    } catch {
        throw new FirebaseAccountVerificationError("firebase_accounts_lookup");
    }
    const users = body && typeof body === "object" && !Array.isArray(body)
        ? (body as { users?: unknown }).users
        : null;
    if (!Array.isArray(users)) {
        throw new FirebaseAccountVerificationError("firebase_account_response_invalid");
    }
    if (users.length === 0) {
        throw new FirebaseAccountVerificationError("firebase_account_missing");
    }
    if (users.length !== 1 || !users[0] || typeof users[0] !== "object") {
        throw new FirebaseAccountVerificationError("firebase_account_response_invalid");
    }

    const user = users[0] as {
        localId?: unknown;
        disabled?: unknown;
        validSince?: unknown;
        customAttributes?: unknown;
    };
    if (user.localId !== uid) {
        throw new FirebaseAccountVerificationError("firebase_account_identity_mismatch");
    }
    if (user.disabled === true) {
        throw new FirebaseAccountVerificationError("firebase_account_disabled");
    }
    // Firebase's Admin SDK treats an omitted disabled field as enabled by default.
    if (user.disabled !== undefined && user.disabled !== false) {
        throw new FirebaseAccountVerificationError("firebase_account_state_invalid");
    }
    let validSince: number | undefined;
    if (typeof user.validSince !== "undefined") {
        validSince = parseValidSince(user.validSince) ?? undefined;
        if (validSince === undefined) {
            throw new FirebaseAccountVerificationError("firebase_revocation_metadata_invalid");
        }
        if (authTime < validSince) {
            throw new FirebaseAccountVerificationError("firebase_session_revoked");
        }
    }

    return {
        localId: uid,
        disabled: false,
        ...(validSince !== undefined ? { validSince } : {}),
        ...(typeof user.customAttributes === "string" ? { customAttributes: user.customAttributes } : {}),
    };
}

async function getIdentityToolkitAccessToken(
    serviceAccount: FirebaseServiceAccount,
    projectId: string,
    fetcher: typeof fetch,
): Promise<string> {
    const key = `${serviceAccount.client_email}:${projectId}:${IDENTITY_TOOLKIT_SCOPE}`;
    const now = Date.now();
    const cached = accessTokenCache.get(fetcher);
    if (cached?.key === key && cached.expiresAt > now) {
        return cached.value;
    }

    const value = await createGoogleAccessToken(
        serviceAccount,
        [IDENTITY_TOOLKIT_SCOPE],
        fetcher,
    );
    accessTokenCache.set(fetcher, { key, value, expiresAt: now + ACCESS_TOKEN_CACHE_TTL_MS });
    return value;
}

export function clearFirebaseAccountAccessTokenCacheForTests(): void {
    accessTokenCache = new WeakMap();
}

function parseValidSince(value: unknown): number | null {
    if (typeof value !== "string" || !/^\d+$/.test(value)) return null;
    const seconds = Number(value);
    return Number.isSafeInteger(seconds) ? seconds : null;
}
