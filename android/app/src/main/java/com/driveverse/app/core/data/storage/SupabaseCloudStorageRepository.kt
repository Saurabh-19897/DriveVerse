package com.driveverse.app.core.data.storage

import com.driveverse.app.core.domain.auth.AuthRepository
import com.driveverse.app.core.domain.auth.AuthResult
import com.driveverse.app.core.domain.routing.CloudFailureReason
import com.driveverse.app.core.domain.routing.CloudResult
import com.driveverse.app.core.domain.storage.CloudStorageRepository
import com.driveverse.app.core.domain.storage.PrivateAssetDownloadGrant
import com.driveverse.app.core.domain.storage.PrivateAssetReference
import com.driveverse.app.core.domain.storage.PrivateStorageKind
import com.driveverse.app.core.integration.supabase.EdgeFunctionClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SupabaseCloudStorageRepository @Inject constructor(
    private val authRepository: AuthRepository,
    private val edgeFunctionClient: EdgeFunctionClient,
) : CloudStorageRepository {
    override suspend fun upload(
        file: File,
        mimeType: String,
        kind: PrivateStorageKind,
    ): CloudResult<PrivateAssetReference> {
        if (!file.isFile || file.length() !in 1..kind.maxBytes || mimeType !in kind.mimeTypes) {
            return CloudResult.Failure(CloudFailureReason.INVALID_REQUEST)
        }
        val bytes = try {
            withContext(Dispatchers.IO) { file.readBytes() }
        } catch (_: Exception) {
            return CloudResult.Failure(CloudFailureReason.INVALID_REQUEST)
        }
        if (bytes.size.toLong() > kind.maxBytes) return CloudResult.Failure(CloudFailureReason.INVALID_REQUEST)
        val token = when (val result = authRepository.idToken()) {
            is AuthResult.Success -> result.value
            is AuthResult.Failure -> return CloudResult.Failure(CloudFailureReason.AUTHENTICATION_REQUIRED)
        }
        return try {
            val response = edgeFunctionClient.request(
                functionName = "private-storage",
                method = "POST",
                firebaseIdToken = token,
                contentType = mimeType,
                body = bytes,
                queryParameters = mapOf("kind" to kind.wireName),
            )
            if (!response.isSuccessful) return CloudResult.Failure(mapHttpStatus(response.status))
            val objectPath = response.jsonOrNull()?.optString("objectPath")?.takeIf(String::isNotBlank)
                ?: return CloudResult.Failure(CloudFailureReason.INVALID_PROVIDER_RESPONSE)
            CloudResult.Success(PrivateAssetReference(kind, objectPath))
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            CloudResult.Failure(CloudFailureReason.PROVIDER_UNAVAILABLE)
        }
    }

    override suspend fun downloadGrant(asset: PrivateAssetReference): CloudResult<PrivateAssetDownloadGrant> {
        val token = when (val result = authRepository.idToken()) {
            is AuthResult.Success -> result.value
            is AuthResult.Failure -> return CloudResult.Failure(CloudFailureReason.AUTHENTICATION_REQUIRED)
        }
        return try {
            val response = edgeFunctionClient.request(
                functionName = "private-storage",
                method = "GET",
                firebaseIdToken = token,
                contentType = "application/json",
                queryParameters = mapOf("kind" to asset.kind.wireName, "path" to asset.objectPath),
            )
            if (!response.isSuccessful) return CloudResult.Failure(mapHttpStatus(response.status))
            val body = response.jsonOrNull() ?: return CloudResult.Failure(CloudFailureReason.INVALID_PROVIDER_RESPONSE)
            val url = body.optString("url").takeIf(String::isNotBlank)
                ?: return CloudResult.Failure(CloudFailureReason.INVALID_PROVIDER_RESPONSE)
            val expiry = body.optInt("expiresInSeconds", 0).takeIf { it in 1..300 }
                ?: return CloudResult.Failure(CloudFailureReason.INVALID_PROVIDER_RESPONSE)
            CloudResult.Success(PrivateAssetDownloadGrant(url, expiry))
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            CloudResult.Failure(CloudFailureReason.PROVIDER_UNAVAILABLE)
        }
    }

    override suspend fun delete(asset: PrivateAssetReference): CloudResult<Unit> {
        val token = when (val result = authRepository.idToken()) {
            is AuthResult.Success -> result.value
            is AuthResult.Failure -> return CloudResult.Failure(CloudFailureReason.AUTHENTICATION_REQUIRED)
        }
        return try {
            val response = edgeFunctionClient.request(
                functionName = "private-storage",
                method = "DELETE",
                firebaseIdToken = token,
                contentType = "application/json",
                queryParameters = mapOf("kind" to asset.kind.wireName, "path" to asset.objectPath),
            )
            // The handler validates ownership before storage access; a missing owned object is idempotent success.
            if (response.isSuccessful || response.status == 404) {
                CloudResult.Success(Unit)
            } else {
                CloudResult.Failure(mapHttpStatus(response.status))
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            CloudResult.Failure(CloudFailureReason.PROVIDER_UNAVAILABLE)
        }
    }
}

private fun mapHttpStatus(status: Int): CloudFailureReason = when (status) {
    400, 413, 415 -> CloudFailureReason.INVALID_REQUEST
    401 -> CloudFailureReason.AUTHENTICATION_REQUIRED
    429 -> CloudFailureReason.RATE_LIMITED
    503 -> CloudFailureReason.CONFIGURATION_MISSING
    else -> CloudFailureReason.PROVIDER_UNAVAILABLE
}
