export const CORS_HEADERS = {
    "Access-Control-Allow-Origin": "*",
    "Access-Control-Allow-Headers": "authorization, apikey, content-type, x-client-info",
    "Access-Control-Allow-Methods": "GET, POST, PUT, DELETE, OPTIONS",
};

export function jsonResponse(body: unknown, status = 200): Response {
    return new Response(JSON.stringify(body), {
        status,
        headers: {
            ...CORS_HEADERS,
            "Content-Type": "application/json; charset=utf-8",
            "Cache-Control": "no-store",
            "X-Request-ID": crypto.randomUUID(),
        },
    });
}

export function preflightResponse(): Response {
    return new Response("ok", { headers: CORS_HEADERS });
}

export function bearerToken(request: Request): string | null {
    const header = request.headers.get("authorization");
    const match = header?.match(/^Bearer ([A-Za-z0-9._~-]+)$/);
    return match?.[1] ?? null;
}

export async function readJsonObject(
    request: Request,
    maxBytes = 64 * 1024,
): Promise<Record<string, unknown> | null> {
    const lengthHeader = request.headers.get("content-length");
    if (lengthHeader && (!/^\d+$/.test(lengthHeader) || Number(lengthHeader) > maxBytes)) return null;
    const reader = request.body?.getReader();
    if (!reader) return null;
    const chunks: Uint8Array[] = [];
    let length = 0;
    try {
        while (true) {
            const { done, value } = await reader.read();
            if (done) break;
            length += value.byteLength;
            if (length > maxBytes) {
                await reader.cancel();
                return null;
            }
            chunks.push(value);
        }
    } catch {
        return null;
    } finally {
        reader.releaseLock();
    }
    const bytes = new Uint8Array(length);
    let offset = 0;
    for (const chunk of chunks) {
        bytes.set(chunk, offset);
        offset += chunk.byteLength;
    }
    try {
        const value: unknown = JSON.parse(new TextDecoder().decode(bytes));
        return value !== null && typeof value === "object" && !Array.isArray(value)
            ? value as Record<string, unknown>
            : null;
    } catch {
        return null;
    }
}

export function requiredEnvironment(name: string): string {
    const value = Deno.env.get(name)?.trim();
    if (!value) throw new Error("server configuration unavailable");
    return value;
}

export function isEmptyObject(value: Record<string, unknown>): boolean {
    return Object.keys(value).length === 0;
}

export function toOwnedArrayBuffer(value: Uint8Array): ArrayBuffer {
    const owned = new Uint8Array(value.byteLength);
    owned.set(value);
    return owned.buffer;
}
