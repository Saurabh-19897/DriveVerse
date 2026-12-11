export function isAllowedDevelopmentAccount(uid: string, allowlistValue: string | undefined): boolean {
    if (!allowlistValue) return false;
    const allowlist = new Set(allowlistValue.split(",").map((value) => value.trim()).filter(Boolean));
    return allowlist.has(uid);
}

export type TestNotificationMode = "send" | "validate_only";

/** Keep the caller from choosing any registration or recipient. */
export function parseTestNotificationMode(body: Record<string, unknown>): TestNotificationMode | null {
    if (Object.keys(body).length === 0) return "send";
    if (Object.keys(body).length === 1 && body.validate_only === true) return "validate_only";
    return null;
}

export function buildFcmTestRequest(
    token: string,
    eventId: string,
    validateOnly: boolean,
): Record<string, unknown> {
    const request: Record<string, unknown> = {
        message: {
            token,
            data: { event_id: eventId, category: "MILESTONE" },
            android: { priority: "normal" },
        },
    };
    if (validateOnly) request.validate_only = true;
    return request;
}

export interface SanitizedFcmError {
    httpStatus: number;
    code?: number;
    status?: string;
    message?: string;
    details: Array<{
        type: "google.rpc.BadRequest" | "google.firebase.fcm.v1.FcmError";
        errorCode?: string;
        fieldViolations?: Array<{ field: string; description?: string }>;
    }>;
}

export function sanitizeFcmError(
    httpStatus: number,
    value: unknown,
    registrationToken: string,
): SanitizedFcmError {
    const root = asRecord(value);
    const error = asRecord(root?.error);
    const result: SanitizedFcmError = { httpStatus, details: [] };

    if (
        typeof error?.code === "number" && Number.isInteger(error.code) && error.code >= 100 &&
        error.code <= 599
    ) {
        result.code = error.code;
    }
    if (typeof error?.status === "string" && /^[A-Z][A-Z0-9_]{0,63}$/.test(error.status)) {
        result.status = error.status;
    }
    const message = sanitizeText(error?.message, registrationToken);
    if (message) result.message = message;

    if (Array.isArray(error?.details)) {
        for (const item of error.details) {
            const detail = asRecord(item);
            if (!detail) continue;
            const type = detail?.["@type"];
            if (
                type !== "type.googleapis.com/google.rpc.BadRequest" &&
                type !== "type.googleapis.com/google.firebase.fcm.v1.FcmError"
            ) continue;

            const safeDetail: SanitizedFcmError["details"][number] = {
                type: type === "type.googleapis.com/google.rpc.BadRequest"
                    ? "google.rpc.BadRequest"
                    : "google.firebase.fcm.v1.FcmError",
            };
            if (typeof detail.errorCode === "string" && /^[A-Z][A-Z0-9_]{0,63}$/.test(detail.errorCode)) {
                safeDetail.errorCode = detail.errorCode;
            }
            if (Array.isArray(detail.fieldViolations)) {
                safeDetail.fieldViolations = detail.fieldViolations.flatMap((violation) => {
                    const fieldViolation = asRecord(violation);
                    if (
                        typeof fieldViolation?.field !== "string" ||
                        !/^[A-Za-z][A-Za-z0-9_.\[\]]{0,127}$/.test(fieldViolation.field)
                    ) return [];
                    const safeViolation: { field: string; description?: string } = {
                        field: fieldViolation.field,
                    };
                    const description = sanitizeText(fieldViolation.description, registrationToken);
                    if (description) safeViolation.description = description;
                    return [safeViolation];
                });
            }
            result.details.push(safeDetail);
        }
    }
    return result;
}

export function ownAndroidTokens(value: unknown): string[] {
    if (!value || typeof value !== "object" || Array.isArray(value)) return [];
    const tokens = new Set<string>();
    for (const item of Object.values(value as Record<string, unknown>)) {
        if (!item || typeof item !== "object" || Array.isArray(item)) continue;
        const registration = item as { token?: unknown; platform?: unknown };
        if (
            registration.platform === "android" && typeof registration.token === "string" &&
            registration.token.length > 0 && registration.token.length <= 4096
        ) {
            tokens.add(registration.token);
        }
    }
    return [...tokens].slice(0, 20);
}

export async function loadOwnDeviceTokens(
    databaseUrl: URL,
    uid: string,
    idToken: string,
    fetcher: typeof fetch = fetch,
): Promise<string[]> {
    const localHost = ["127.0.0.1", "localhost", "10.0.2.2"].includes(databaseUrl.hostname);
    const firebaseHost = databaseUrl.hostname.endsWith(".firebaseio.com") ||
        databaseUrl.hostname.endsWith(".firebasedatabase.app");
    if (
        (!firebaseHost || databaseUrl.protocol !== "https:") &&
        (!localHost || !["http:", "https:"].includes(databaseUrl.protocol))
    ) {
        throw new Error("database configuration unavailable");
    }
    if (!uid || uid.length > 128 || !idToken || idToken.length > 8192) {
        throw new Error("identity unavailable");
    }
    const endpoint = new URL(
        `deviceTokens/${encodeURIComponent(uid)}.json`,
        `${databaseUrl.toString().replace(/\/$/, "")}/`,
    );
    endpoint.searchParams.set("auth", idToken);
    const response = await fetcher(endpoint, {
        signal: AbortSignal.timeout(8000),
        headers: { Accept: "application/json" },
    });
    if (!response.ok) throw new Error("device registrations unavailable");
    return ownAndroidTokens(await response.json());
}

function asRecord(value: unknown): Record<string, unknown> | null {
    return value !== null && typeof value === "object" && !Array.isArray(value)
        ? value as Record<string, unknown>
        : null;
}

function sanitizeText(value: unknown, registrationToken: string): string | undefined {
    if (typeof value !== "string") return undefined;
    let safe = value;
    if (registrationToken) safe = safe.replaceAll(registrationToken, "[redacted]");
    safe = safe
        .replace(/-----BEGIN [^-]+-----[\s\S]*?-----END [^-]+-----/g, "[redacted]")
        .replace(/\bBearer\s+\S+/gi, "Bearer [redacted]")
        .replace(/\bya29\.[A-Za-z0-9._~-]+/g, "[redacted]")
        .replace(/\b[A-Za-z0-9_+/=-]{100,}\b/g, "[redacted]")
        .replace(/[\r\n\t]+/g, " ")
        .slice(0, 256);
    return safe || undefined;
}
