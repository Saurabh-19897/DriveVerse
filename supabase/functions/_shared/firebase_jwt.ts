import { toOwnedArrayBuffer } from "./http.ts";

export interface FirebaseIdentity {
    uid: string;
    claims: Record<string, unknown>;
}

export interface FirebaseVerificationOptions {
    projectId: string;
    nowSeconds?: number;
    fetcher?: typeof fetch;
    skipCache?: boolean;
}

type FirebaseSigningJwk = JsonWebKey & { kid?: string };

interface JwkSet {
    keys: FirebaseSigningJwk[];
}

let cachedKeySet: JwkSet | null = null;
let cachedUntilMs = 0;

export class FirebaseTokenError extends Error {
    constructor() {
        super("invalid Firebase ID token");
        this.name = "FirebaseTokenError";
    }
}

export function clearFirebaseKeyCacheForTests(): void {
    cachedKeySet = null;
    cachedUntilMs = 0;
}

export async function verifyFirebaseIdToken(
    token: string,
    options: FirebaseVerificationOptions,
): Promise<FirebaseIdentity> {
    const { projectId } = options;
    const nowSeconds = options.nowSeconds ?? Math.floor(Date.now() / 1000);
    const fetcher = options.fetcher ?? fetch;
    if (!projectId || token.length > 8192 || token.length < 32) throw new FirebaseTokenError();

    let header: Record<string, unknown>;
    let claims: Record<string, unknown>;
    let signature: Uint8Array;
    const parts = token.split(".");
    if (parts.length !== 3) throw new FirebaseTokenError();
    try {
        header = decodeJson(parts[0]);
        claims = decodeJson(parts[1]);
        signature = decodeBase64Url(parts[2]);
    } catch {
        throw new FirebaseTokenError();
    }

    if (header.alg !== "RS256" || typeof header.kid !== "string" || !header.kid) {
        throw new FirebaseTokenError();
    }
    const aud = claims.aud;
    const issuer = claims.iss;
    const uid = claims.sub;
    const exp = claims.exp;
    const issuedAt = claims.iat;
    const authTime = claims.auth_time;
    if (aud !== projectId || issuer !== `https://securetoken.google.com/${projectId}`) {
        throw new FirebaseTokenError();
    }
    if (typeof uid !== "string" || uid.length < 1 || uid.length > 128 || /[\u0000-\u001f\u007f]/.test(uid)) {
        throw new FirebaseTokenError();
    }
    if (typeof exp !== "number" || !Number.isSafeInteger(exp) || exp <= nowSeconds) {
        throw new FirebaseTokenError();
    }
    if (
        typeof issuedAt !== "number" || !Number.isSafeInteger(issuedAt) || issuedAt <= 0 ||
        issuedAt > nowSeconds + 60
    ) {
        throw new FirebaseTokenError();
    }
    if (exp <= issuedAt || exp - issuedAt > 3660) throw new FirebaseTokenError();
    if (
        typeof authTime !== "number" || !Number.isSafeInteger(authTime) || authTime <= 0 ||
        authTime > nowSeconds + 60 || authTime > issuedAt + 60
    ) {
        throw new FirebaseTokenError();
    }

    const keySet = await getSigningKeys(fetcher, options.skipCache === true);
    const jwk = keySet.keys.find((key) => key.kid === header.kid && key.kty === "RSA" && key.use === "sig");
    if (!jwk) throw new FirebaseTokenError();
    try {
        const cryptoKey = await crypto.subtle.importKey(
            "jwk",
            jwk,
            { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
            false,
            ["verify"],
        );
        const signedContent = new TextEncoder().encode(`${parts[0]}.${parts[1]}`);
        const valid = await crypto.subtle.verify(
            "RSASSA-PKCS1-v1_5",
            cryptoKey,
            toOwnedArrayBuffer(signature),
            toOwnedArrayBuffer(signedContent),
        );
        if (!valid) throw new FirebaseTokenError();
    } catch (error) {
        if (error instanceof FirebaseTokenError) throw error;
        throw new FirebaseTokenError();
    }
    return { uid, claims };
}

async function getSigningKeys(fetcher: typeof fetch, skipCache: boolean): Promise<JwkSet> {
    if (!skipCache && cachedKeySet && cachedUntilMs > Date.now()) return cachedKeySet;
    const response = await fetcher(
        "https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com",
        { signal: AbortSignal.timeout(5000), headers: { Accept: "application/json" } },
    );
    if (!response.ok) throw new FirebaseTokenError();
    const payload: unknown = await response.json();
    if (!payload || typeof payload !== "object" || !Array.isArray((payload as { keys?: unknown }).keys)) {
        throw new FirebaseTokenError();
    }
    const maxAge = response.headers.get("cache-control")?.match(/max-age=(\d+)/i)?.[1];
    const ttlSeconds = Math.min(Math.max(Number(maxAge ?? 300), 0), 24 * 60 * 60);
    cachedKeySet = payload as unknown as JwkSet;
    cachedUntilMs = Date.now() + ttlSeconds * 1000;
    return cachedKeySet;
}

function decodeJson(encoded: string): Record<string, unknown> {
    const value: unknown = JSON.parse(new TextDecoder().decode(decodeBase64Url(encoded)));
    if (!value || typeof value !== "object" || Array.isArray(value)) throw new FirebaseTokenError();
    return value as Record<string, unknown>;
}

function decodeBase64Url(value: string): Uint8Array {
    if (!/^[A-Za-z0-9_-]+$/.test(value)) throw new FirebaseTokenError();
    const base64 = value.replace(/-/g, "+").replace(/_/g, "/").padEnd(Math.ceil(value.length / 4) * 4, "=");
    const binary = atob(base64);
    return Uint8Array.from(binary, (character) => character.charCodeAt(0));
}
