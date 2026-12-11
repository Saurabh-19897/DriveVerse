import { requiredEnvironment } from "./http.ts";

export function supabaseServiceHeaders(extra: HeadersInit = {}): Headers {
    const key = requiredEnvironment("SUPABASE_SERVICE_ROLE_KEY");
    const headers = new Headers(extra);
    headers.set("apikey", key);
    headers.set("Authorization", `Bearer ${key}`);
    return headers;
}

export function supabaseServiceUrl(path: string): URL {
    const base = requiredEnvironment("SUPABASE_URL");
    const url = new URL(base);
    if (url.protocol !== "https:" && !["127.0.0.1", "localhost", "kong"].includes(url.hostname)) {
        throw new Error("server configuration unavailable");
    }
    return new URL(path.replace(/^\//, ""), `${base.replace(/\/$/, "")}/`);
}

export async function consumeRateLimit(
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
    fetcher: typeof fetch = fetch,
): Promise<boolean> {
    const url = supabaseServiceUrl("rest/v1/rpc/consume_rate_limit");
    const response = await fetcher(url, {
        method: "POST",
        signal: AbortSignal.timeout(5000),
        headers: supabaseServiceHeaders({ "Content-Type": "application/json", Accept: "application/json" }),
        body: JSON.stringify({
            p_subject: subject,
            p_scope: scope,
            p_limit: limit,
            p_window_seconds: windowSeconds,
        }),
    });
    if (!response.ok) throw new Error("rate-limit service unavailable");
    return await response.json() === true;
}
