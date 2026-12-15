package com.driveverse.app.core.data.account

import android.content.Context
import com.driveverse.app.core.data.notifications.DeviceTokenCleanupResult
import com.driveverse.app.core.data.notifications.DeviceTokenRepository
import com.driveverse.app.core.data.vehicle.VehicleDocumentFiles
import com.driveverse.app.core.database.AccountDeletionJobEntity
import com.driveverse.app.core.database.UserAccountDao
import com.driveverse.app.core.domain.auth.AuthFailureCode
import com.driveverse.app.core.domain.auth.AuthRepository
import com.driveverse.app.core.domain.routing.CloudResult
import com.driveverse.app.core.domain.storage.CloudStorageRepository
import com.driveverse.app.core.domain.storage.PrivateAssetReference
import com.driveverse.app.core.domain.storage.PrivateStorageKind
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

enum class AccountDeletionFailureCode {
    NOT_AUTHENTICATED,
    PROFILE_CLEANUP_PENDING,
    DEVICE_TOKEN_CLEANUP_PENDING,
    FIREBASE_DELETE_FAILED,
    LOCAL_CLEANUP_PENDING,
}

sealed interface AccountDeletionResult {
    data object Deleted : AccountDeletionResult
    data class Failure(
        val code: AccountDeletionFailureCode,
        val authFailure: AuthFailureCode? = null,
    ) : AccountDeletionResult
}

/** Runs an idempotent, current-user-only deletion sequence and records recoverable progress. */
@Singleton
class AccountDeletionCoordinator @Inject constructor(
    private val authRepository: AuthRepository,
    private val accountDao: UserAccountDao,
    private val cloudStorageRepository: CloudStorageRepository,
    private val deviceTokenRepository: DeviceTokenRepository,
    private val confirmationJournal: AccountDeletionConfirmationJournal,
    @ApplicationContext private val context: Context,
    private val documentFiles: VehicleDocumentFiles,
    private val notices: com.driveverse.app.core.integration.notifications.LocalVehicleNotifications? = null,
) {
    suspend fun deleteCurrentAccount(): AccountDeletionResult {
        val user = authRepository.currentUser()
            ?: return AccountDeletionResult.Failure(AccountDeletionFailureCode.NOT_AUTHENTICATED)
        val existingJob = accountDao.getDeletionJob(user.uid)
        val identityDeletionConfirmed = try {
            confirmationJournal.hasConfirmedDeletion(user.uid)
        } catch (_: Exception) {
            return AccountDeletionResult.Failure(AccountDeletionFailureCode.LOCAL_CLEANUP_PENDING)
        }
        if (existingJob?.phase == IDENTITY_DELETED || identityDeletionConfirmed) {
            return finishLocalCleanup(user.uid)
        }

        val photoPath = existingJob?.photoObjectPath ?: accountDao.getProfile(user.uid)?.profilePhotoPath
        var job = existingJob ?: AccountDeletionJobEntity(
            ownerUid = user.uid,
            photoObjectPath = photoPath,
            phase = CLEANUP_PENDING,
            requestedAtMs = System.currentTimeMillis(),
        )
        try {
            accountDao.upsertDeletionJob(job.copy(photoObjectPath = photoPath, phase = CLEANUP_PENDING))

            if (photoPath != null) {
                when (
                    cloudStorageRepository.delete(
                        PrivateAssetReference(PrivateStorageKind.PROFILE_PHOTO, photoPath),
                    )
                ) {
                    is CloudResult.Success -> Unit
                    is CloudResult.Failure -> return AccountDeletionResult.Failure(
                        AccountDeletionFailureCode.PROFILE_CLEANUP_PENDING,
                    )
                }
            }

            when (deviceTokenRepository.unregisterCurrentDeviceToken()) {
                DeviceTokenCleanupResult.REMOVED,
                DeviceTokenCleanupResult.NOT_APPLICABLE -> Unit
                DeviceTokenCleanupResult.NO_AUTHENTICATED_USER,
                DeviceTokenCleanupResult.FAILED -> return AccountDeletionResult.Failure(
                    AccountDeletionFailureCode.DEVICE_TOKEN_CLEANUP_PENDING,
                )
            }

            job = job.copy(phase = AUTH_DELETE_PENDING)
            accountDao.upsertDeletionJob(job)
            when (val deleted = authRepository.deleteCurrentUser()) {
                is com.driveverse.app.core.domain.auth.AuthResult.Success -> Unit
                is com.driveverse.app.core.domain.auth.AuthResult.Failure -> {
                    return AccountDeletionResult.Failure(
                        AccountDeletionFailureCode.FIREBASE_DELETE_FAILED,
                        authFailure = deleted.error.code,
                    )
                }
            }

            val confirmationRecorded = confirmationJournal.recordConfirmedDeletion(user.uid)
            try {
                accountDao.upsertDeletionJob(job.copy(phase = IDENTITY_DELETED))
            } catch (error: Exception) {
                if (!confirmationRecorded) throw error
                return AccountDeletionResult.Failure(AccountDeletionFailureCode.LOCAL_CLEANUP_PENDING)
            }
            return finishLocalCleanup(user.uid)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            return AccountDeletionResult.Failure(AccountDeletionFailureCode.LOCAL_CLEANUP_PENDING)
        }
    }

    suspend fun recoverCompletedDeletions() {
        for (job in accountDao.deletionJobs()) {
            val confirmedByFirebase = job.phase == IDENTITY_DELETED || runCatching {
                confirmationJournal.hasConfirmedDeletion(job.ownerUid)
            }.getOrDefault(false)
            if (confirmedByFirebase) finishLocalCleanup(job.ownerUid)
        }
    }

    private suspend fun finishLocalCleanup(ownerUid: String): AccountDeletionResult = try {
        withContext(Dispatchers.IO) {
            documentFiles.locked {
                notices?.cancelOwner(ownerUid)
                clearPhotoCache(ownerUid)
                documentFiles.deleteOwner(ownerUid)
                accountDao.deleteAccountData(ownerUid)
            }
        }
        runCatching { confirmationJournal.clearConfirmedDeletion(ownerUid) }
        AccountDeletionResult.Deleted
    } catch (error: CancellationException) {
        throw error
    } catch (_: Exception) {
        AccountDeletionResult.Failure(AccountDeletionFailureCode.LOCAL_CLEANUP_PENDING)
    }

    private fun clearPhotoCache(ownerUid: String) {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(ownerUid.toByteArray())
            .joinToString(separator = "") { byte -> "%02x".format(byte.toInt() and 0xff) }
            .take(24)
        File(context.filesDir, PROFILE_PHOTO_CACHE_DIR).listFiles()
            .orEmpty()
            .filter { it.name.startsWith("$digest-") }
            .forEach { file ->
                if (!file.delete() && file.exists()) {
                    throw java.io.IOException("Could not remove the current user's cached profile photo")
                }
            }
    }

    private companion object {
        const val CLEANUP_PENDING = "CLEANUP_PENDING"
        const val AUTH_DELETE_PENDING = "AUTH_DELETE_PENDING"
        const val IDENTITY_DELETED = "IDENTITY_DELETED"
        const val PROFILE_PHOTO_CACHE_DIR = "driveverse_profile_photos"
    }
}
