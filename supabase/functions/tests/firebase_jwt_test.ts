import {
    clearFirebaseKeyCacheForTests,
    FirebaseTokenError,
    verifyFirebaseIdToken,
} from "../_shared/firebase_jwt.ts";
import { withSupabaseAuthenticatedRole } from "../_shared/identity_claims.ts";

const projectId = "driveverse-test-project";
const nowSeconds = 1_800_000_000;
const pair = await crypto.subtle.generateKey(
    {
        name: "RSASSA-PKCS1-v1_5",
        modulusLength: 2048,
        publicExponent: new Uint8Array([1, 0, 1]),
        hash: "SHA-256",
    },
    true,
    ["sign", "verify"],
);
const publicJwk = await crypto.subtle.exportKey("jwk", pair.publicKey) as JsonWebKey & { kid?: string };
publicJwk.kid = "test-key";
publicJwk.use = "sig";
publicJwk.alg = "RS256";

function encode(value: unknown): string {
    const bytes = new TextEncoder().encode(JSON.stringify(value));
    let binary = "";
    for (const byte of bytes) binary += String.fromCharCode(byte);
    return btoa(binary).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/g, "");
}

async function token(
    claims: Record<string, unknown>,
    signingKey: CryptoKey = pair.privateKey,
): Promise<string> {
    const header = encode({ alg: "RS256", kid: "test-key", typ: "JWT" });
    const payload = encode(claims);
    const input = `${header}.${payload}`;
    const signature = await crypto.subtle.sign(
        "RSASSA-PKCS1-v1_5",
        signingKey,
        new TextEncoder().encode(input),
    );
    const bytes = new Uint8Array(signature);
    let binary = "";
    for (const byte of bytes) binary += String.fromCharCode(byte);
    return `${input}.${btoa(binary).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/g, "")}`;
}

function keyFetcher(): typeof fetch {
    return async () =>
        new Response(JSON.stringify({ keys: [publicJwk] }), {
            headers: { "Cache-Control": "public, max-age=300", "Content-Type": "application/json" },
        });
}

function baseClaims(overrides: Record<string, unknown> = {}): Record<string, unknown> {
    return {
        iss: `https://securetoken.google.com/${projectId}`,
        aud: projectId,
        sub: "synthetic-auth-emulator-user",
        iat: nowSeconds - 20,
        auth_time: nowSeconds - 60,
        exp: nowSeconds + 3500,
        ...overrides,
    };
}

Deno.test("accepts a valid signed Firebase ID token for the configured project", async () => {
    clearFirebaseKeyCacheForTests();
    const identity = await verifyFirebaseIdToken(await token(baseClaims()), {
        projectId,
        nowSeconds,
        fetcher: keyFetcher(),
    });
    if (identity.uid !== "synthetic-auth-emulator-user") {
        throw new Error("verified UID did not match token subject");
    }
});

Deno.test("rejects malformed and structurally invalid tokens", async () => {
    clearFirebaseKeyCacheForTests();
    try {
        await verifyFirebaseIdToken("not-a-jwt", { projectId, nowSeconds, fetcher: keyFetcher() });
        throw new Error("malformed token was accepted");
    } catch (error) {
        if (!(error instanceof FirebaseTokenError)) throw error;
    }
});

Deno.test("rejects an expired Firebase ID token", async () => {
    clearFirebaseKeyCacheForTests();
    const expired = await token(baseClaims({ exp: nowSeconds - 1 }));
    try {
        await verifyFirebaseIdToken(expired, { projectId, nowSeconds, fetcher: keyFetcher() });
        throw new Error("expired token was accepted");
    } catch (error) {
        if (!(error instanceof FirebaseTokenError)) throw error;
    }
});

Deno.test("rejects unreasonable token lifetimes and future issuance times", async () => {
    clearFirebaseKeyCacheForTests();
    const cases = [
        baseClaims({ exp: nowSeconds + 7200 }),
        baseClaims({ iat: nowSeconds + 120, exp: nowSeconds + 3600 }),
    ];
    for (const claims of cases) {
        try {
            await verifyFirebaseIdToken(await token(claims), {
                projectId,
                nowSeconds,
                fetcher: keyFetcher(),
            });
            throw new Error("invalid token lifetime was accepted");
        } catch (error) {
            if (!(error instanceof FirebaseTokenError)) throw error;
        }
    }
});

Deno.test("rejects a token from an unrelated Firebase project", async () => {
    clearFirebaseKeyCacheForTests();
    const foreign = await token(baseClaims({
        aud: "unrelated-project",
        iss: "https://securetoken.google.com/unrelated-project",
    }));
    try {
        await verifyFirebaseIdToken(foreign, { projectId, nowSeconds, fetcher: keyFetcher() });
        throw new Error("foreign-project token was accepted");
    } catch (error) {
        if (!(error instanceof FirebaseTokenError)) throw error;
    }
});

Deno.test("rejects an invalid signature", async () => {
    clearFirebaseKeyCacheForTests();
    const otherPair = await crypto.subtle.generateKey(
        {
            name: "RSASSA-PKCS1-v1_5",
            modulusLength: 2048,
            publicExponent: new Uint8Array([1, 0, 1]),
            hash: "SHA-256",
        },
        true,
        ["sign", "verify"],
    );
    const signedByOtherKey = await token(baseClaims(), otherPair.privateKey);
    try {
        await verifyFirebaseIdToken(signedByOtherKey, { projectId, nowSeconds, fetcher: keyFetcher() });
        throw new Error("invalid signature was accepted");
    } catch (error) {
        if (!(error instanceof FirebaseTokenError)) throw error;
    }
});

Deno.test("role claim assignment is fixed to the low-privilege authenticated role", () => {
    const updated = JSON.parse(withSupabaseAuthenticatedRole('{"feature_flag":"kept"}')) as Record<
        string,
        unknown
    >;
    if (updated.role !== "authenticated" || updated.feature_flag !== "kept") {
        throw new Error("trusted role assignment did not preserve and constrain claims");
    }
    if (withSupabaseAuthenticatedRole(undefined) !== '{"role":"authenticated"}') {
        throw new Error("client role assignment did not use the fixed authenticated claim");
    }
});

Deno.test("rejects malformed existing custom claim JSON", () => {
    try {
        withSupabaseAuthenticatedRole("not-json");
        throw new Error("malformed custom claims were accepted");
    } catch (error) {
        if (!(error instanceof Error) || error.message === "malformed custom claims were accepted") {
            throw error;
        }
    }
});
