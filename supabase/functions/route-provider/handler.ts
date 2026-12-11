import { jsonResponse, preflightResponse, readJsonObject } from "../_shared/http.ts";
import {
    buildProviderRequest,
    HEIGIT_API_BASE_URL,
    normalizeRouteRequest,
    RouteOperation,
} from "../_shared/route_validation.ts";

const MAX_UPSTREAM_RESPONSE_BYTES = 2 * 1024 * 1024;
const RESPONSE_CACHE_CAPACITY = 256;

type RateLimitIdentity = { uid: string };
type RateLimit = (
    subject: string,
    scope:
        | "directions"
        | "geocoding"
        | "places"
        | "directions-minute"
        | "geocoding-minute"
        | "places-minute"
        | "test-notification",
    limit: number,
    windowSeconds: number,
) => Promise<boolean>;

export type RouteProviderDependencies = {
    authenticate: (request: Request) => Promise<RateLimitIdentity | null>;
    consumeRateLimit: RateLimit;
    readEnvironment: (name: string) => string | undefined;
    fetchProvider?: typeof fetch;
    now?: () => number;
};

export function createRouteProviderHandler(dependencies: RouteProviderDependencies) {
    const responseCache = new Map<string, { expiresAt: number; payload: unknown }>();
    const fetchProvider = dependencies.fetchProvider ?? fetch;
    const now = dependencies.now ?? Date.now;

    return async (request: Request): Promise<Response> => {
        if (request.method === "OPTIONS") return preflightResponse();
        if (request.method !== "POST") return jsonResponse({ error: "method_not_allowed" }, 405);
        const identity = await dependencies.authenticate(request);
        if (!identity) return jsonResponse({ error: "unauthorized" }, 401);
        const body = await readJsonObject(request, 64 * 1024);
        if (!body) return jsonResponse({ error: "invalid_request" }, 400);
        const operation = normalizeRouteRequest(body);
        if (!operation) return jsonResponse({ error: "invalid_request" }, 400);
        const apiKey = dependencies.readEnvironment("OPENROUTESERVICE_API_KEY")?.trim();
        if (!apiKey) return jsonResponse({ error: "provider_configuration_missing" }, 503);

        const rateLimit = configuredRateLimit(operation.operation, dependencies.readEnvironment);
        const minuteLimit = configuredMinuteLimit(operation.operation);
        if (rateLimit === null || minuteLimit === null) {
            return jsonResponse({ error: "provider_quota_not_configured" }, 503);
        }
        try {
            const userLimit = Math.max(1, Math.min(100, Math.floor(rateLimit / 20)));
            const dailyScope = scopeFor(operation.operation);
            const userAllowed = await dependencies.consumeRateLimit(
                identity.uid,
                dailyScope,
                userLimit,
                86400,
            );
            if (!userAllowed) return jsonResponse({ error: "user_rate_limit_exceeded" }, 429);
            const accountAllowed = await dependencies.consumeRateLimit(
                `ors-account:${dailyScope}`,
                dailyScope,
                rateLimit,
                86400,
            );
            if (!accountAllowed) return jsonResponse({ error: "provider_quota_exhausted" }, 429);
            const minuteScope = minuteScopeFor(operation.operation);
            const userMinuteLimit = Math.max(1, Math.min(10, Math.floor(minuteLimit / 10)));
            const userMinuteAllowed = await dependencies.consumeRateLimit(
                identity.uid,
                minuteScope,
                userMinuteLimit,
                60,
            );
            if (!userMinuteAllowed) return jsonResponse({ error: "user_rate_limit_exceeded" }, 429);
            const accountMinuteAllowed = await dependencies.consumeRateLimit(
                `ors-account:${minuteScope}`,
                minuteScope,
                minuteLimit,
                60,
            );
            if (!accountMinuteAllowed) return jsonResponse({ error: "provider_quota_exhausted" }, 429);
        } catch {
            return jsonResponse({ error: "rate_limit_unavailable" }, 503);
        }

        try {
            const providerRequest = buildProviderRequest(operation);
            const cacheKey = await responseCacheKey(operation);
            const cached = responseCache.get(cacheKey);
            if (cached && cached.expiresAt > now()) return jsonResponse(cached.payload);
            if (cached) responseCache.delete(cacheKey);
            const response = await fetchProvider(`${HEIGIT_API_BASE_URL}${providerRequest.path}`, {
                method: providerRequest.method,
                signal: AbortSignal.timeout(15000),
                headers: {
                    Authorization: apiKey,
                    Accept: "application/geo+json, application/json",
                    ...(providerRequest.body ? { "Content-Type": "application/json" } : {}),
                },
                ...(providerRequest.body ? { body: JSON.stringify(providerRequest.body) } : {}),
            });
            if (response.status === 429 || response.status === 403) {
                return jsonResponse({ error: "provider_quota_exhausted" }, 429);
            }
            if (!response.ok) return jsonResponse({ error: "route_provider_failed" }, 502);
            const responseBytes = await readResponseBounded(response, MAX_UPSTREAM_RESPONSE_BYTES);
            if (!responseBytes) return jsonResponse({ error: "route_response_too_large" }, 502);
            let providerBody: unknown;
            try {
                providerBody = JSON.parse(new TextDecoder().decode(responseBytes));
            } catch {
                return jsonResponse({ error: "invalid_route_provider_response" }, 502);
            }
            if (!providerBody || typeof providerBody !== "object" || Array.isArray(providerBody)) {
                return jsonResponse({ error: "invalid_route_provider_response" }, 502);
            }
            storeCachedResponse(
                responseCache,
                cacheKey,
                providerBody,
                cacheTtlMs(operation.operation),
                now(),
            );
            return jsonResponse(providerBody);
        } catch (error) {
            if (error instanceof DOMException && error.name === "TimeoutError") {
                return jsonResponse({ error: "route_provider_timeout" }, 504);
            }
            return jsonResponse({ error: "route_provider_unavailable" }, 503);
        }
    };
}

function configuredRateLimit(
    operation: RouteOperation,
    readEnvironment: RouteProviderDependencies["readEnvironment"],
): number | null {
    const envName = operation === "directions"
        ? "ORS_DIRECTIONS_DAILY_LIMIT"
        : operation === "geocoding" || operation === "reverse_geocoding"
        ? "ORS_GEOCODING_DAILY_LIMIT"
        : "ORS_POI_DAILY_LIMIT";
    const value = readEnvironment(envName)?.trim();
    if (!value || !/^\d+$/.test(value)) return null;
    const limit = Number(value);
    const maximum = operation === "directions" ? 2000 : operation === "places" ? 500 : 1000;
    return Number.isSafeInteger(limit) && limit > 0 && limit <= maximum ? limit : null;
}

function configuredMinuteLimit(operation: RouteOperation): number | null {
    if (operation === "directions") return 40;
    if (operation === "places") return 60;
    return 100;
}

function scopeFor(operation: RouteOperation): "directions" | "geocoding" | "places" {
    if (operation === "directions") return "directions";
    if (operation === "places") return "places";
    return "geocoding";
}

function minuteScopeFor(
    operation: RouteOperation,
): "directions-minute" | "geocoding-minute" | "places-minute" {
    if (operation === "directions") return "directions-minute";
    if (operation === "places") return "places-minute";
    return "geocoding-minute";
}

async function responseCacheKey(
    operation: NonNullable<ReturnType<typeof normalizeRouteRequest>>,
): Promise<string> {
    const digest = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(JSON.stringify(operation)));
    return Array.from(new Uint8Array(digest), (byte) => byte.toString(16).padStart(2, "0")).join("");
}

function cacheTtlMs(operation: RouteOperation): number {
    switch (operation) {
        case "directions":
            return 5 * 60_000;
        case "places":
            return 15 * 60_000;
        case "geocoding":
        case "reverse_geocoding":
            return 10 * 60_000;
    }
}

function storeCachedResponse(
    responseCache: Map<string, { expiresAt: number; payload: unknown }>,
    key: string,
    payload: unknown,
    ttlMs: number,
    now: number,
): void {
    if (responseCache.size >= RESPONSE_CACHE_CAPACITY) {
        const oldestKey = responseCache.keys().next().value;
        if (oldestKey) responseCache.delete(oldestKey);
    }
    responseCache.set(key, { expiresAt: now + ttlMs, payload });
}

async function readResponseBounded(response: Response, maxBytes: number): Promise<Uint8Array | null> {
    const length = response.headers.get("content-length");
    if (length && Number(length) > maxBytes) return null;
    const reader = response.body?.getReader();
    if (!reader) return null;
    const chunks: Uint8Array[] = [];
    let total = 0;
    try {
        while (true) {
            const { done, value } = await reader.read();
            if (done) break;
            total += value.byteLength;
            if (total > maxBytes) {
                await reader.cancel();
                return null;
            }
            chunks.push(value);
        }
    } finally {
        reader.releaseLock();
    }
    const output = new Uint8Array(total);
    let offset = 0;
    for (const chunk of chunks) {
        output.set(chunk, offset);
        offset += chunk.length;
    }
    return output;
}
