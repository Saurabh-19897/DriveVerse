export interface StorageKindConfig {
    bucket: string;
    maxBytes: number;
    extensionsByMimeType: Record<string, string>;
}

export const STORAGE_KINDS: Record<string, StorageKindConfig> = {
    profile_photo: {
        bucket: "profile-photos",
        maxBytes: 2 * 1024 * 1024,
        extensionsByMimeType: { "image/jpeg": "jpg", "image/png": "png", "image/webp": "webp" },
    },
    vehicle_document: {
        bucket: "vehicle-documents",
        maxBytes: 5 * 1024 * 1024,
        extensionsByMimeType: {
            "application/pdf": "pdf",
            "image/jpeg": "jpg",
            "image/png": "png",
            "image/webp": "webp",
        },
    },
    vehicle_image: {
        bucket: "vehicle-images",
        maxBytes: 3 * 1024 * 1024,
        extensionsByMimeType: { "image/jpeg": "jpg", "image/png": "png", "image/webp": "webp" },
    },
    trip_memory: {
        bucket: "trip-memories",
        maxBytes: 3 * 1024 * 1024,
        extensionsByMimeType: { "image/jpeg": "jpg", "image/png": "png", "image/webp": "webp" },
    },
    voice_message: {
        bucket: "voice-messages",
        maxBytes: 2 * 1024 * 1024,
        extensionsByMimeType: {
            "audio/aac": "aac",
            "audio/mp4": "m4a",
            "audio/mpeg": "mp3",
            "audio/ogg": "ogg",
            "audio/wav": "wav",
        },
    },
};

export async function uidStoragePrefix(kind: string, uid: string): Promise<string> {
    if (!STORAGE_KINDS[kind] || !uid || uid.length > 128) throw new Error("invalid storage owner");
    const digest = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(uid));
    const hash = encodeBase64Url(new Uint8Array(digest));
    return `${kind}/${hash}/`;
}

export function validateUpload(kind: string, mimeTypeHeader: string, bytes: Uint8Array): string | null {
    const config = STORAGE_KINDS[kind];
    if (!config || bytes.byteLength === 0 || bytes.byteLength > config.maxBytes) return null;
    const mimeType = mimeTypeHeader.split(";")[0].trim().toLowerCase();
    const extension = config.extensionsByMimeType[mimeType];
    if (!extension || !hasExpectedSignature(mimeType, bytes)) return null;
    return extension;
}

export function isOwnedStoragePath(kind: string, path: string, expectedPrefix: string): boolean {
    return Boolean(
        STORAGE_KINDS[kind] &&
            path.startsWith(expectedPrefix) &&
            new RegExp(`^${escapeRegex(expectedPrefix)}[0-9a-f-]{36}\\.[a-z0-9]{2,5}$`).test(path),
    );
}

export async function readBoundedBody(request: Request, maxBytes: number): Promise<Uint8Array | null> {
    const declared = request.headers.get("content-length");
    if (declared && (!/^\d+$/.test(declared) || Number(declared) > maxBytes)) return null;
    const reader = request.body?.getReader();
    if (!reader) return null;
    const parts: Uint8Array[] = [];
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
            parts.push(value);
        }
    } finally {
        reader.releaseLock();
    }
    const bytes = new Uint8Array(length);
    let offset = 0;
    for (const part of parts) {
        bytes.set(part, offset);
        offset += part.byteLength;
    }
    return bytes;
}

function hasExpectedSignature(mimeType: string, bytes: Uint8Array): boolean {
    const at = (index: number) => bytes[index] ?? -1;
    switch (mimeType) {
        case "application/pdf":
            return ascii(bytes, 0, 5) === "%PDF-";
        case "image/jpeg":
            return at(0) === 0xff && at(1) === 0xd8 && at(2) === 0xff;
        case "image/png":
            return [0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a].every((value, index) =>
                at(index) === value
            );
        case "image/webp":
            return ascii(bytes, 0, 4) === "RIFF" && ascii(bytes, 8, 4) === "WEBP";
        case "audio/aac":
            return at(0) === 0xff && (at(1) & 0xf6) === 0xf0;
        case "audio/mp4":
            return ascii(bytes, 4, 4) === "ftyp";
        case "audio/mpeg":
            return ascii(bytes, 0, 3) === "ID3" || (at(0) === 0xff && (at(1) & 0xe0) === 0xe0);
        case "audio/ogg":
            return ascii(bytes, 0, 4) === "OggS";
        case "audio/wav":
            return ascii(bytes, 0, 4) === "RIFF" && ascii(bytes, 8, 4) === "WAVE";
        default:
            return false;
    }
}

function ascii(bytes: Uint8Array, start: number, length: number): string {
    return String.fromCharCode(...bytes.slice(start, start + length));
}

function encodeBase64Url(bytes: Uint8Array): string {
    let binary = "";
    for (const byte of bytes) binary += String.fromCharCode(byte);
    return btoa(binary).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/g, "");
}

function escapeRegex(value: string): string {
    return value.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
}
