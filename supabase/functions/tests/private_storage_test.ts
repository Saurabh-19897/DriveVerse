import {
    isOwnedStoragePath,
    STORAGE_KINDS,
    uidStoragePrefix,
    validateUpload,
} from "../_shared/private_storage.ts";
import { isAllowedDevelopmentAccount, ownAndroidTokens } from "../_shared/test_notification.ts";

Deno.test("accepts only a supported private image signature", () => {
    const jpeg = new Uint8Array([0xff, 0xd8, 0xff, 0x00]);
    if (validateUpload("profile_photo", "image/jpeg", jpeg) !== "jpg") {
        throw new Error("synthetic JPEG fixture was rejected");
    }
    if (validateUpload("profile_photo", "image/png", jpeg) !== null) {
        throw new Error("mismatched file MIME was accepted");
    }
});

Deno.test("development notification authorization is allowlisted and self-only", () => {
    if (!isAllowedDevelopmentAccount("alice", "alice,bob")) {
        throw new Error("allowlisted dev account was rejected");
    }
    if (isAllowedDevelopmentAccount("mallory", "alice,bob")) throw new Error("unlisted account was allowed");
    if (isAllowedDevelopmentAccount("alice", undefined)) throw new Error("missing allowlist was allowed");
    const tokens = ownAndroidTokens({
        mine: { token: "synthetic-device-token", platform: "android" },
        otherPlatform: { token: "ignored-token", platform: "ios" },
        malformed: { token: "", platform: "android" },
    });
    if (tokens.join() !== "synthetic-device-token") {
        throw new Error("only the authenticated user's Android tokens should be returned");
    }
});

Deno.test("rejects malformed, empty and oversized files", () => {
    if (
        validateUpload("vehicle_document", "application/pdf", new TextEncoder().encode("not a pdf")) !== null
    ) {
        throw new Error("invalid PDF bytes were accepted");
    }
    if (validateUpload("vehicle_image", "image/png", new Uint8Array()) !== null) {
        throw new Error("empty upload was accepted");
    }
    if (
        validateUpload(
            "voice_message",
            "audio/ogg",
            new Uint8Array(STORAGE_KINDS.voice_message.maxBytes + 1),
        ) !== null
    ) {
        throw new Error("oversized voice message was accepted");
    }
});

Deno.test("scopes object paths to a hashed owner and file category", async () => {
    const alicePrefix = await uidStoragePrefix("vehicle_document", "alice");
    const bobPrefix = await uidStoragePrefix("vehicle_document", "bob");
    const path = `${alicePrefix}${"1".repeat(8)}-${"1".repeat(4)}-${"1".repeat(4)}-${"1".repeat(4)}-${
        "1".repeat(12)
    }.pdf`;
    if (alicePrefix.includes("alice") || alicePrefix === bobPrefix) {
        throw new Error("storage owner path is not isolated");
    }
    if (!isOwnedStoragePath("vehicle_document", path, alicePrefix)) {
        throw new Error("valid owner path was rejected");
    }
    if (isOwnedStoragePath("vehicle_image", path, await uidStoragePrefix("vehicle_image", "alice"))) {
        throw new Error("cross-category file access was accepted");
    }
    if (isOwnedStoragePath("vehicle_document", path.replace(alicePrefix, bobPrefix), alicePrefix)) {
        throw new Error("cross-owner file access was accepted");
    }
});
