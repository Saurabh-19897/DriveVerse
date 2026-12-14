import {
    clearFirebaseKeyCacheForTests,
    FirebaseTokenError,
    verifyFirebaseIdToken,
} from "../_shared/firebase_jwt.ts";
import {
    clearFirebaseAccountAccessTokenCacheForTests,
    FirebaseAccountVerificationError,
} from "../_shared/firebase_account.ts";
import { FirebaseServiceAccount, verifyFirebaseIdentityAndSession } from "../_shared/firebase_request.ts";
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

const serviceAccountKey = new Uint8Array(await crypto.subtle.exportKey("pkcs8", pair.privateKey));
const serviceAccountKeyBase64 = btoa(String.fromCharCode(...serviceAccountKey));
const testServiceAccount: FirebaseServiceAccount = {
    type: "service_account",
    project_id: projectId,
    client_email: "driveverse-test@driveverse-test-project.iam.gserviceaccount.com",
    private_key: `-----BEGIN PRIVATE KEY-----\n${serviceAccountKeyBase64}\n-----END PRIVATE KEY-----\n`,
};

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

function accountFetcher(
    user: Record<string, unknown> | null,
    failureAt?: "oauth" | "lookup",
): typeof fetch {
    return async (input) => {
        const url = input instanceof Request ? input.url : String(input);
        if (url.includes("/service_accounts/v1/jwk/")) {
            return new Response(JSON.stringify({ keys: [publicJwk] }), {
                headers: { "Cache-Control": "public, max-age=300", "Content-Type": "application/json" },
            });
        }
        if (url === "https://oauth2.googleapis.com/token") {
            return failureAt === "oauth"
                ? new Response("{}", { status: 503 })
                : new Response(JSON.stringify({ access_token: "synthetic-test-access-token" }), {
                    headers: { "Content-Type": "application/json" },
                });
        }
        if (url.endsWith(`/projects/${projectId}/accounts:lookup`)) {
            return failureAt === "lookup"
                ? new Response("{}", { status: 503 })
                : new Response(JSON.stringify({ users: user ? [user] : [] }), {
                    headers: { "Content-Type": "application/json" },
                });
        }
        throw new Error("unexpected URL in Firebase verifier test");
    };
}

function activeAccount(overrides: Record<string, unknown> = {}): Record<string, unknown> {
    return {
        localId: "synthetic-auth-emulator-user",
        disabled: false,
        validSince: String(nowSeconds - 120),
        customAttributes: "{}",
        ...overrides,
    };
}

async function expectIdentityRejected(
    tokenValue: string,
    fetcher: typeof fetch,
    errorType: typeof FirebaseTokenError | typeof FirebaseAccountVerificationError,
): Promise<void> {
    try {
        await verifyFirebaseIdentityAndSession(tokenValue, {
            projectId,
            serviceAccount: testServiceAccount,
            nowSeconds,
            fetcher,
        });
    } catch (error) {
        if (error instanceof errorType) return;
        throw error;
    }
    throw new Error("invalid Firebase identity was accepted");
}

async function expectFirebaseAccountRejectedAtStage(
    tokenValue: string,
    fetcher: typeof fetch,
    expectedStage: FirebaseAccountVerificationError["stage"],
): Promise<void> {
    try {
        await verifyFirebaseIdentityAndSession(tokenValue, {
            projectId,
            serviceAccount: testServiceAccount,
            nowSeconds,
            fetcher,
        });
    } catch (error) {
        if (error instanceof FirebaseAccountVerificationError && error.stage === expectedStage) return;
        throw new Error("Firebase account rejection did not match the expected safe stage");
    }
    throw new Error("invalid Firebase account state was accepted");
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

Deno.test("accepts an active Firebase account and unrevoked session", async () => {
    clearFirebaseKeyCacheForTests();
    clearFirebaseAccountAccessTokenCacheForTests();
    const identity = await verifyFirebaseIdentityAndSession(await token(baseClaims()), {
        projectId,
        serviceAccount: testServiceAccount,
        nowSeconds,
        fetcher: accountFetcher(activeAccount()),
    });
    if (
        identity.uid !== "synthetic-auth-emulator-user" ||
        identity.firebaseAccount.disabled !== false ||
        identity.firebaseAccount.validSince !== nowSeconds - 120
    ) {
        throw new Error("active Firebase account verification did not return the expected identity");
    }
});

Deno.test("accepts an enabled Firebase account when Identity Toolkit omits disabled=false", async () => {
    clearFirebaseKeyCacheForTests();
    clearFirebaseAccountAccessTokenCacheForTests();
    const identity = await verifyFirebaseIdentityAndSession(await token(baseClaims()), {
        projectId,
        serviceAccount: testServiceAccount,
        nowSeconds,
        fetcher: accountFetcher(activeAccount({ disabled: undefined })),
    });
    if (identity.firebaseAccount.disabled !== false) {
        throw new Error("omitted disabled field was not safely normalized to the enabled default");
    }
});

Deno.test("accepts an enabled Firebase account when no valid-since revocation boundary exists", async () => {
    clearFirebaseKeyCacheForTests();
    clearFirebaseAccountAccessTokenCacheForTests();
    const identity = await verifyFirebaseIdentityAndSession(await token(baseClaims()), {
        projectId,
        serviceAccount: testServiceAccount,
        nowSeconds,
        fetcher: accountFetcher(activeAccount({ disabled: undefined, validSince: undefined })),
    });
    if (identity.firebaseAccount.disabled !== false || "validSince" in identity.firebaseAccount) {
        throw new Error("missing optional account-state fields were not normalized to their documented defaults");
    }
});

Deno.test("reuses service OAuth tokens but checks Firebase account state on every request", async () => {
    clearFirebaseKeyCacheForTests();
    clearFirebaseAccountAccessTokenCacheForTests();
    let tokenExchanges = 0;
    let accountLookups = 0;
    const responseFetcher = accountFetcher(activeAccount());
    const fetcher: typeof fetch = async (input, init) => {
        const url = input instanceof Request ? input.url : String(input);
        if (url === "https://oauth2.googleapis.com/token") tokenExchanges += 1;
        if (url.endsWith(`/projects/${projectId}/accounts:lookup`)) accountLookups += 1;
        return await responseFetcher(input, init);
    };
    const idToken = await token(baseClaims());

    try {
        for (let request = 0; request < 2; request += 1) {
            await verifyFirebaseIdentityAndSession(idToken, {
                projectId,
                serviceAccount: testServiceAccount,
                nowSeconds,
                fetcher,
            });
        }
        if (tokenExchanges !== 1 || accountLookups !== 2) {
            throw new Error("Firebase account verification did not preserve per-request checks");
        }
    } finally {
        clearFirebaseAccountAccessTokenCacheForTests();
    }
});

Deno.test("rejects a disabled Firebase account", async () => {
    clearFirebaseKeyCacheForTests();
    await expectFirebaseAccountRejectedAtStage(
        await token(baseClaims()),
        accountFetcher(activeAccount({ disabled: true })),
        "firebase_account_disabled",
    );
});

Deno.test("rejects malformed disabled field values", async () => {
    clearFirebaseKeyCacheForTests();
    for (const disabled of [null, "false", 0]) {
        await expectFirebaseAccountRejectedAtStage(
            await token(baseClaims()),
            accountFetcher(activeAccount({ disabled })),
            "firebase_account_state_invalid",
        );
    }
});

Deno.test("rejects a deleted or nonexistent Firebase account", async () => {
    clearFirebaseKeyCacheForTests();
    await expectFirebaseAccountRejectedAtStage(
        await token(baseClaims()),
        accountFetcher(null),
        "firebase_account_missing",
    );
});

Deno.test("rejects an ID token revoked before the account valid-since boundary", async () => {
    clearFirebaseKeyCacheForTests();
    await expectFirebaseAccountRejectedAtStage(
        await token(baseClaims()),
        accountFetcher(activeAccount({ validSince: String(nowSeconds - 30) })),
        "firebase_session_revoked",
    );
});

Deno.test("accepts a session authenticated at the valid-since second", async () => {
    clearFirebaseKeyCacheForTests();
    clearFirebaseAccountAccessTokenCacheForTests();
    const identity = await verifyFirebaseIdentityAndSession(await token(baseClaims()), {
        projectId,
        serviceAccount: testServiceAccount,
        nowSeconds,
        fetcher: accountFetcher(activeAccount({ validSince: String(nowSeconds - 60) })),
    });
    if (identity.firebaseAccount.validSince !== nowSeconds - 60) {
        throw new Error("valid-since boundary equality was not accepted");
    }
});

Deno.test("still rejects a revoked session when disabled is omitted", async () => {
    clearFirebaseKeyCacheForTests();
    await expectFirebaseAccountRejectedAtStage(
        await token(baseClaims()),
        accountFetcher(activeAccount({ disabled: undefined, validSince: String(nowSeconds - 30) })),
        "firebase_session_revoked",
    );
});

Deno.test("classifies invalid revocation metadata without accepting the account", async () => {
    clearFirebaseKeyCacheForTests();
    for (const validSince of [null, "not-a-timestamp"]) {
        await expectFirebaseAccountRejectedAtStage(
            await token(baseClaims()),
            accountFetcher(activeAccount({ validSince })),
            "firebase_revocation_metadata_invalid",
        );
    }
});

Deno.test("classifies account identity mismatch without exposing account identifiers", async () => {
    clearFirebaseKeyCacheForTests();
    await expectFirebaseAccountRejectedAtStage(
        await token(baseClaims()),
        accountFetcher(activeAccount({ localId: "different-synthetic-user" })),
        "firebase_account_identity_mismatch",
    );
});

Deno.test("rejects identity backend failures", async () => {
    clearFirebaseKeyCacheForTests();
    clearFirebaseAccountAccessTokenCacheForTests();
    try {
        await verifyFirebaseIdentityAndSession(await token(baseClaims()), {
            projectId,
            serviceAccount: testServiceAccount,
            nowSeconds,
            fetcher: accountFetcher(activeAccount(), "oauth"),
        });
        throw new Error("service-account OAuth failure was accepted");
    } catch (error) {
        if (!(error instanceof FirebaseAccountVerificationError) || error.stage !== "service_account_oauth") {
            throw new Error("service-account OAuth failure was not classified safely");
        }
    }

    clearFirebaseKeyCacheForTests();
    clearFirebaseAccountAccessTokenCacheForTests();
    try {
        await verifyFirebaseIdentityAndSession(await token(baseClaims()), {
            projectId,
            serviceAccount: testServiceAccount,
            nowSeconds,
            fetcher: accountFetcher(activeAccount(), "lookup"),
        });
        throw new Error("Firebase account lookup failure was accepted");
    } catch (error) {
        if (!(error instanceof FirebaseAccountVerificationError) || error.stage !== "firebase_accounts_lookup") {
            throw new Error("Firebase account lookup failure was not classified safely");
        }
    }
});

Deno.test("rejects expired and wrong-project tokens before account lookup", async () => {
    clearFirebaseKeyCacheForTests();
    await expectIdentityRejected(
        await token(baseClaims({ exp: nowSeconds - 1 })),
        accountFetcher(activeAccount()),
        FirebaseTokenError,
    );
    clearFirebaseKeyCacheForTests();
    await expectIdentityRejected(
        await token(baseClaims({
            aud: "another-project",
            iss: "https://securetoken.google.com/another-project",
        })),
        accountFetcher(activeAccount()),
        FirebaseTokenError,
    );
});

Deno.test("rejects malformed tokens without calling Firebase", async () => {
    clearFirebaseKeyCacheForTests();
    let requestCount = 0;
    const fetcher: typeof fetch = async () => {
        requestCount += 1;
        return new Response("{}", { status: 503 });
    };
    await expectIdentityRejected("not-a-jwt", fetcher, FirebaseTokenError);
    if (requestCount !== 0) throw new Error("malformed token reached an external Firebase endpoint");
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
