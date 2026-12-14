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

Deno.test("accepts only the Phase 04 profile-photo storage kind", () => {
    if (Object.keys(STORAGE_KINDS).join() !== "profile_photo") {
        throw new Error("private storage exposes kinds outside Phase 04");
    }
    if (
        validateUpload("vehicle_document", "application/pdf", new TextEncoder().encode("%PDF-1.7")) !== null
    ) {
        throw new Error("unsupported future storage kind was accepted");
    }
    if (validateUpload("profile_photo", "image/png", new Uint8Array()) !== null) {
        throw new Error("empty upload was accepted");
    }
    if (
        validateUpload(
            "profile_photo",
            "image/jpeg",
            new Uint8Array(STORAGE_KINDS.profile_photo.maxBytes + 1),
        ) !== null
    ) {
        throw new Error("oversized profile photo was accepted");
    }
});

Deno.test("scopes profile-photo paths to a hashed owner", async () => {
    const alicePrefix = await uidStoragePrefix("profile_photo", "alice");
    const bobPrefix = await uidStoragePrefix("profile_photo", "bob");
    const path = `${alicePrefix}${"1".repeat(8)}-${"1".repeat(4)}-${"1".repeat(4)}-${"1".repeat(4)}-${
        "1".repeat(12)
    }.jpg`;
    if (alicePrefix.includes("alice") || alicePrefix === bobPrefix) {
        throw new Error("storage owner path is not isolated");
    }
    if (!isOwnedStoragePath("profile_photo", path, alicePrefix)) {
        throw new Error("valid owner path was rejected");
    }
    if (isOwnedStoragePath("vehicle_document", path, alicePrefix)) {
        throw new Error("unsupported future storage kind was accepted");
    }
    if (isOwnedStoragePath("profile_photo", path.replace(alicePrefix, bobPrefix), alicePrefix)) {
        throw new Error("cross-owner file access was accepted");
    }
});
