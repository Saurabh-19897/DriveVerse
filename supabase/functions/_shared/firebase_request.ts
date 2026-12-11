import { FirebaseIdentity, verifyFirebaseIdToken } from "./firebase_jwt.ts";
import { requiredEnvironment } from "./http.ts";

export type AuthenticatedFirebaseIdentity = FirebaseIdentity & { idToken: string };

export async function authenticateFirebaseRequest(
    request: Request,
): Promise<AuthenticatedFirebaseIdentity | null> {
    const header = request.headers.get("authorization");
    const token = header?.match(/^Bearer ([A-Za-z0-9._~-]+)$/)?.[1];
    const projectId = Deno.env.get("FIREBASE_PROJECT_ID")?.trim();
    if (!token || !projectId) return null;
    try {
        const identity = await verifyFirebaseIdToken(token, { projectId });
        return { ...identity, idToken: token };
    } catch {
        return null;
    }
}

export interface FirebaseServiceAccount {
    project_id: string;
    client_email: string;
    private_key: string;
    token_uri?: string;
}

export function readFirebaseServiceAccount(): FirebaseServiceAccount {
    const projectId = requiredEnvironment("FIREBASE_PROJECT_ID");
    let account: FirebaseServiceAccount;
    try {
        account = JSON.parse(requiredEnvironment("FIREBASE_SERVICE_ACCOUNT_JSON")) as FirebaseServiceAccount;
    } catch {
        throw new Error("server configuration unavailable");
    }
    if (account.project_id !== projectId || !account.client_email || !account.private_key) {
        throw new Error("server configuration unavailable");
    }
    return account;
}
