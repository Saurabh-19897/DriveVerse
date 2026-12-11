import { createRouteProviderHandler } from "../route-provider/handler.ts";

type LimitCall = { subject: string; scope: string; limit: number; windowSeconds: number };
type HarnessOptions = {
    rejectLimit?: (call: LimitCall) => boolean;
    providerResponse?: Response;
    dailyLimit?: string;
    now?: () => number;
};

function createHarness(options: HarnessOptions = {}) {
    const limits: LimitCall[] = [];
    let providerCalls = 0;
    const env = new Map([
        ["OPENROUTESERVICE_API_KEY", "test-only-provider-key"],
        ["ORS_DIRECTIONS_DAILY_LIMIT", options.dailyLimit ?? "2000"],
        ["ORS_GEOCODING_DAILY_LIMIT", "900"],
        ["ORS_POI_DAILY_LIMIT", "450"],
    ]);
    const handler = createRouteProviderHandler({
        authenticate: async (request) =>
            request.headers.get("authorization") === "Bearer test-token" ? { uid: "test-user" } : null,
        consumeRateLimit: async (subject, scope, limit, windowSeconds) => {
            const call = { subject, scope, limit, windowSeconds };
            limits.push(call);
            return options.rejectLimit?.(call) !== true;
        },
        readEnvironment: (name) => env.get(name),
        fetchProvider: async () => {
            providerCalls += 1;
            return options.providerResponse ??
                new Response(JSON.stringify({ routes: [{ summary: { distance: 10 } }] }), {
                    status: 200,
                    headers: { "content-type": "application/json" },
                });
        },
        now: options.now,
    });
    const request = () =>
        new Request("http://local.test/route-provider", {
            method: "POST",
            headers: { authorization: "Bearer test-token", "content-type": "application/json" },
            body: JSON.stringify({ operation: "directions", coordinates: [[77.5, 12.9], [78, 13]] }),
        });
    return { handler, request, limits, providerCalls: () => providerCalls, env };
}

async function responseBody(response: Response): Promise<Record<string, unknown>> {
    return await response.json() as Record<string, unknown>;
}

function assert(condition: unknown, message: string): asserts condition {
    if (!condition) throw new Error(message);
}

Deno.test("enforces configured daily and per-minute account limits with HTTP 429", async () => {
    for (const rejectedScope of ["directions", "directions-minute"]) {
        const harness = createHarness({
            rejectLimit: (call) =>
                call.subject === `ors-account:${rejectedScope}` && call.scope === rejectedScope,
        });
        const response = await harness.handler(harness.request());
        const body = await responseBody(response);
        assert(response.status === 429, `${rejectedScope} account cap did not return 429`);
        assert(
            body.error === "provider_quota_exhausted",
            "rate limit response leaked or changed its error code",
        );
        assert(harness.providerCalls() === 0, "provider was called after an account cap was reached");
    }
});

Deno.test("enforces per-user daily and per-minute limits before contacting the provider", async () => {
    for (const rejectedScope of ["directions", "directions-minute"]) {
        const harness = createHarness({
            rejectLimit: (call) => call.subject === "test-user" && call.scope === rejectedScope,
        });
        const response = await harness.handler(harness.request());
        const body = await responseBody(response);
        assert(response.status === 429, `${rejectedScope} user cap did not return 429`);
        assert(body.error === "user_rate_limit_exceeded", "user rate limit error code was incorrect");
        assert(harness.providerCalls() === 0, "provider was called after a per-user cap was reached");
    }
});

Deno.test("uses the configured daily cap and bounded per-minute window", async () => {
    const harness = createHarness({ dailyLimit: "1200" });
    const response = await harness.handler(harness.request());
    assert(response.status === 200, "valid configured caps were rejected");
    const userDaily = harness.limits.find((call) =>
        call.subject === "test-user" && call.scope === "directions"
    );
    const accountDaily = harness.limits.find((call) => call.subject === "ors-account:directions");
    const userMinute = harness.limits.find((call) =>
        call.subject === "test-user" && call.scope === "directions-minute"
    );
    const accountMinute = harness.limits.find((call) => call.subject === "ors-account:directions-minute");
    assert(
        userDaily?.limit === 60 && userDaily.windowSeconds === 86400,
        "daily user cap/window was incorrect",
    );
    assert(
        accountDaily?.limit === 1200 && accountDaily.windowSeconds === 86400,
        "daily account cap/window was incorrect",
    );
    assert(
        userMinute?.limit === 4 && userMinute.windowSeconds === 60,
        "per-minute user cap/window was incorrect",
    );
    assert(
        accountMinute?.limit === 40 && accountMinute.windowSeconds === 60,
        "per-minute account cap/window was incorrect",
    );
});

Deno.test("fails closed when the configured daily cap exceeds its approved maximum", async () => {
    const harness = createHarness({ dailyLimit: "2001" });
    const response = await harness.handler(harness.request());
    const body = await responseBody(response);
    assert(
        response.status === 503 && body.error === "provider_quota_not_configured",
        "invalid cap did not fail closed",
    );
    assert(
        harness.limits.length === 0 && harness.providerCalls() === 0,
        "invalid cap reached rate limiter or provider",
    );
});

Deno.test("caches successful responses and refreshes them after the route TTL", async () => {
    let currentTime = 1_000_000;
    const harness = createHarness({ now: () => currentTime });
    const first = await harness.handler(harness.request());
    const cached = await harness.handler(harness.request());
    assert(first.status === 200 && cached.status === 200, "successful route response was not returned");
    assert(harness.providerCalls() === 1, "identical requests did not use the response cache");
    currentTime += 5 * 60_000 + 1;
    const expired = await harness.handler(harness.request());
    assert(
        expired.status === 200 && harness.providerCalls() === 2,
        "expired route response was not refreshed",
    );
});

Deno.test("translates an upstream HTTP 429 into a sanitized provider quota response", async () => {
    const harness = createHarness({
        providerResponse: new Response(JSON.stringify({ message: "upstream detail" }), { status: 429 }),
    });
    const response = await harness.handler(harness.request());
    const text = await response.text();
    assert(response.status === 429, "provider 429 was not preserved as a rate limit");
    assert(text.includes("provider_quota_exhausted"), "provider quota error code was not returned");
    assert(!text.includes("upstream detail"), "upstream response details were exposed to the client");
});
