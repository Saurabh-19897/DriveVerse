import { authenticateFirebaseRequest } from "../_shared/firebase_request.ts";
import { jsonResponse, preflightResponse, requiredEnvironment } from "../_shared/http.ts";
import {
    isOwnedStoragePath,
    readBoundedBody,
    STORAGE_KINDS,
    uidStoragePrefix,
    validateUpload,
} from "../_shared/private_storage.ts";
import { supabaseServiceHeaders, supabaseServiceUrl } from "../_shared/supabase_admin.ts";

const SIGNED_URL_TTL_SECONDS = 120;

Deno.serve(async (request) => {
    if (request.method === "OPTIONS") return preflightResponse();
    if (!["POST", "GET", "DELETE"].includes(request.method)) {
        return jsonResponse({ error: "method_not_allowed" }, 405);
    }
    const identity = await authenticateFirebaseRequest(request);
    if (!identity) return jsonResponse({ error: "unauthorized" }, 401);

    const url = new URL(request.url);
    const kind = url.searchParams.get("kind") ?? "";
    const config = STORAGE_KINDS[kind];
    if (!config) return jsonResponse({ error: "unsupported_file_type" }, 400);

    try {
        const prefix = await uidStoragePrefix(kind, identity.uid);
        if (request.method === "POST") return await uploadFile(request, kind, config, prefix);
        const path = url.searchParams.get("path") ?? "";
        if (!isOwnedStoragePath(kind, path, prefix)) return jsonResponse({ error: "file_not_found" }, 404);
        if (request.method === "GET") return await createSignedDownloadUrl(config.bucket, path);
        return await deleteFile(config.bucket, path);
    } catch {
        return jsonResponse({ error: "private_storage_unavailable" }, 503);
    }
});

async function uploadFile(
    request: Request,
    kind: string,
    config: (typeof STORAGE_KINDS)[string],
    prefix: string,
): Promise<Response> {
    const bytes = await readBoundedBody(request, config.maxBytes);
    if (!bytes) return jsonResponse({ error: "file_size_limit_exceeded" }, 413);
    const contentType = request.headers.get("content-type") ?? "";
    const extension = validateUpload(kind, contentType, bytes);
    if (!extension) return jsonResponse({ error: "unsupported_file_content" }, 415);
    const path = `${prefix}${crypto.randomUUID()}.${extension}`;
    const endpoint = storageObjectUrl(config.bucket, path);
    const uploadBody = new ArrayBuffer(bytes.byteLength);
    new Uint8Array(uploadBody).set(bytes);
    const result = await fetch(endpoint, {
        method: "POST",
        signal: AbortSignal.timeout(15000),
        headers: supabaseServiceHeaders({
            "Content-Type": contentType.split(";")[0].trim().toLowerCase(),
            "x-upsert": "false",
            "Cache-Control": "no-store",
        }),
        body: uploadBody,
    });
    if (!result.ok) return jsonResponse({ error: "upload_failed" }, 502);
    return jsonResponse({ objectPath: path }, 201);
}

async function createSignedDownloadUrl(bucket: string, path: string): Promise<Response> {
    const endpoint = supabaseServiceUrl(`storage/v1/object/sign/${encodePath(bucket)}/${encodePath(path)}`);
    const result = await fetch(endpoint, {
        method: "POST",
        signal: AbortSignal.timeout(10000),
        headers: supabaseServiceHeaders({ "Content-Type": "application/json", Accept: "application/json" }),
        body: JSON.stringify({ expiresIn: SIGNED_URL_TTL_SECONDS }),
    });
    if (!result.ok) return jsonResponse({ error: "file_not_found" }, 404);
    const payload: unknown = await result.json();
    const signedPath = payload && typeof payload === "object"
        ? (payload as { signedURL?: unknown; signedUrl?: unknown }).signedURL ??
            (payload as { signedUrl?: unknown }).signedUrl
        : null;
    if (typeof signedPath !== "string" || !signedPath.startsWith("/object/sign/")) {
        return jsonResponse({ error: "download_url_unavailable" }, 502);
    }
    const base = requiredEnvironment("SUPABASE_URL").replace(/\/$/, "");
    return jsonResponse({ url: `${base}/storage/v1${signedPath}`, expiresInSeconds: SIGNED_URL_TTL_SECONDS });
}

async function deleteFile(bucket: string, path: string): Promise<Response> {
    const endpoint = supabaseServiceUrl(`storage/v1/object/${encodePath(bucket)}`);
    const result = await fetch(endpoint, {
        method: "DELETE",
        signal: AbortSignal.timeout(10000),
        headers: supabaseServiceHeaders({ "Content-Type": "application/json", Accept: "application/json" }),
        body: JSON.stringify({ prefixes: [path] }),
    });
    return result.ok ? jsonResponse({ deleted: true }) : jsonResponse({ error: "file_not_found" }, 404);
}

function storageObjectUrl(bucket: string, path: string): URL {
    return supabaseServiceUrl(`storage/v1/object/${encodePath(bucket)}/${encodePath(path)}`);
}

function encodePath(path: string): string {
    return path.split("/").map(encodeURIComponent).join("/");
}
