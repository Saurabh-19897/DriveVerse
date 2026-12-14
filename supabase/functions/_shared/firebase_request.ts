import { FirebaseIdentity, FirebaseTokenError, verifyFirebaseIdToken } from "./firebase_jwt.ts";
import {
    FirebaseAccountRecord,
    FirebaseAccountVerificationError,
    lookupActiveFirebaseAccount,
} from "./firebase_account.ts";
import { requiredEnvironment } from "./http.ts";

export type AuthenticatedFirebaseIdentity = FirebaseIdentity & {
    idToken: string;
    firebaseAccount: FirebaseAccountRecord;
};

export interface FirebaseIdentityAndSessionOptions {
    projectId: string;
    serviceAccount: FirebaseServiceAccount;
    nowSeconds?: number;
    fetcher?: typeof fetch;
}

export async function verifyFirebaseIdentityAndSession(
    token: string,
    options: FirebaseIdentityAndSessionOptions,
): Promise<FirebaseIdentity & { firebaseAccount: FirebaseAccountRecord }> {
    const identity = await verifyFirebaseIdToken(token, {
        projectId: options.projectId,
        nowSeconds: options.nowSeconds,
        fetcher: options.fetcher,
    });
    const authTime = identity.claims.auth_time;
    if (typeof authTime !== "number") throw new FirebaseTokenError();
    const firebaseAccount = await lookupActiveFirebaseAccount(
        options.serviceAccount,
        options.projectId,
        identity.uid,
        authTime,
        options.fetcher,
    );
    return { ...identity, firebaseAccount };
}

export async function authenticateFirebaseRequest(
    request: Request,
): Promise<AuthenticatedFirebaseIdentity | null> {
    const header = request.headers.get("authorization");
    const token = header?.match(/^Bearer ([A-Za-z0-9._~-]+)$/)?.[1];
    const projectId = Deno.env.get("FIREBASE_PROJECT_ID")?.trim();
    if (!token || !projectId) return null;
    let serviceAccount: FirebaseServiceAccount;
    try {
        serviceAccount = readFirebaseServiceAccount(projectId);
    } catch {
        console.warn("DriveVerse Firebase request rejected (stage=service_account_configuration).");
        return null;
    }
    try {
        const identity = await verifyFirebaseIdentityAndSession(token, { projectId, serviceAccount });
        return { ...identity, idToken: token };
    } catch (error) {
        const stage = error instanceof FirebaseTokenError
            ? "firebase_id_token_validation"
            : error instanceof FirebaseAccountVerificationError
            ? error.stage
            : "firebase_authentication_unexpected";
        console.warn(`DriveVerse Firebase request rejected (stage=${stage}).`);
        return null;
    }
}

export interface FirebaseServiceAccount {
    type: "service_account";
    project_id: string;
    client_email: string;
    private_key: string;
    token_uri?: string;
}

export function readFirebaseServiceAccount(
    projectId = requiredEnvironment("FIREBASE_PROJECT_ID"),
): FirebaseServiceAccount {
    let account: FirebaseServiceAccount;
    try {
        const parsed: unknown = JSON.parse(requiredEnvironment("FIREBASE_SERVICE_ACCOUNT_JSON"));
        if (!parsed || typeof parsed !== "object" || Array.isArray(parsed)) {
            throw new Error("invalid service account");
        }
        account = parsed as FirebaseServiceAccount;
    } catch {
        throw new Error("server configuration unavailable");
    }
    if (
        account.type !== "service_account" || account.project_id !== projectId ||
        typeof account.client_email !== "string" || !account.client_email.trim() ||
        typeof account.private_key !== "string" ||
        !account.private_key.includes("-----BEGIN PRIVATE KEY-----") ||
        !account.private_key.includes("-----END PRIVATE KEY-----") ||
        (account.token_uri !== undefined && account.token_uri !== "https://oauth2.googleapis.com/token")
    ) {
        throw new Error("server configuration unavailable");
    }
    return account;
}
