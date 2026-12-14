import type { FirebaseServiceAccount } from "./firebase_request.ts";
import { toOwnedArrayBuffer } from "./http.ts";

const GOOGLE_TOKEN_ENDPOINT = "https://oauth2.googleapis.com/token";

export async function createGoogleAccessToken(
    account: FirebaseServiceAccount,
    scopes: string[],
    fetcher: typeof fetch = fetch,
    nowSeconds = Math.floor(Date.now() / 1000),
): Promise<string> {
    const tokenUri = account.token_uri ?? GOOGLE_TOKEN_ENDPOINT;
    if (tokenUri !== GOOGLE_TOKEN_ENDPOINT || scopes.length === 0) {
        throw new Error("server configuration unavailable");
    }
    const header = encodeJson({ alg: "RS256", typ: "JWT" });
    const payload = encodeJson({
        iss: account.client_email,
        scope: scopes.join(" "),
        aud: GOOGLE_TOKEN_ENDPOINT,
        iat: nowSeconds,
        exp: nowSeconds + 300,
    });
    const content = `${header}.${payload}`;
    const keyData = decodePem(account.private_key);
    const signingKey = await crypto.subtle.importKey(
        "pkcs8",
        toOwnedArrayBuffer(keyData),
        { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
        false,
        ["sign"],
    );
    const signature = await crypto.subtle.sign(
        "RSASSA-PKCS1-v1_5",
        signingKey,
        new TextEncoder().encode(content),
    );
    const assertion = `${content}.${encodeBytes(new Uint8Array(signature))}`;
    const response = await fetcher(tokenUri, {
        method: "POST",
        signal: AbortSignal.timeout(8000),
        headers: { "Content-Type": "application/x-www-form-urlencoded", Accept: "application/json" },
        body: new URLSearchParams({
            grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer",
            assertion,
        }),
    });
    if (!response.ok) throw new Error("Google service authentication failed");
    const result: unknown = await response.json();
    if (
        !result || typeof result !== "object" ||
        typeof (result as { access_token?: unknown }).access_token !== "string"
    ) {
        throw new Error("Google service authentication failed");
    }
    return (result as { access_token: string }).access_token;
}

function encodeJson(value: unknown): string {
    return encodeBytes(new TextEncoder().encode(JSON.stringify(value)));
}

function encodeBytes(value: Uint8Array): string {
    let binary = "";
    for (const byte of value) binary += String.fromCharCode(byte);
    return btoa(binary).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/g, "");
}

function decodePem(value: string): Uint8Array {
    const base64 = value.replace(/-----BEGIN PRIVATE KEY-----|-----END PRIVATE KEY-----|\s/g, "");
    if (!/^[A-Za-z0-9+/]+=*$/.test(base64)) throw new Error("server configuration unavailable");
    const binary = atob(base64);
    return Uint8Array.from(binary, (character) => character.charCodeAt(0));
}
