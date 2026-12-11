package com.driveverse.app.core.domain.storage

import com.driveverse.app.core.domain.routing.CloudResult
import java.io.File

enum class PrivateStorageKind(
    val wireName: String,
    val maxBytes: Long,
    val mimeTypes: Set<String>,
) {
    PROFILE_PHOTO("profile_photo", 2L * 1024 * 1024, setOf("image/jpeg", "image/png", "image/webp")),
    VEHICLE_DOCUMENT("vehicle_document", 5L * 1024 * 1024, setOf("application/pdf", "image/jpeg", "image/png", "image/webp")),
    VEHICLE_IMAGE("vehicle_image", 3L * 1024 * 1024, setOf("image/jpeg", "image/png", "image/webp")),
    TRIP_MEMORY("trip_memory", 3L * 1024 * 1024, setOf("image/jpeg", "image/png", "image/webp")),
    VOICE_MESSAGE("voice_message", 2L * 1024 * 1024, setOf("audio/aac", "audio/mp4", "audio/mpeg", "audio/ogg", "audio/wav")),
}

data class PrivateAssetReference(val kind: PrivateStorageKind, val objectPath: String)

data class PrivateAssetDownloadGrant(val signedUrl: String, val expiresInSeconds: Int)

interface CloudStorageRepository {
    suspend fun upload(file: File, mimeType: String, kind: PrivateStorageKind): CloudResult<PrivateAssetReference>
    suspend fun downloadGrant(asset: PrivateAssetReference): CloudResult<PrivateAssetDownloadGrant>
    suspend fun delete(asset: PrivateAssetReference): CloudResult<Unit>
}
