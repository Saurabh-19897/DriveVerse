package com.driveverse.app.core.data.account

import com.driveverse.app.core.database.AccountDeletionJobEntity
import com.driveverse.app.core.database.EmergencyContactEntity
import com.driveverse.app.core.database.NotificationPreferenceEntity
import com.driveverse.app.core.database.PrivacyPreferenceEntity
import com.driveverse.app.core.database.UserAccountDao
import com.driveverse.app.core.database.UserProfileEntity
import com.driveverse.app.core.domain.account.AccountDataFailureCode
import com.driveverse.app.core.domain.account.AccountDataResult
import com.driveverse.app.core.domain.account.AccountInputValidator
import com.driveverse.app.core.domain.account.EmergencyContact
import com.driveverse.app.core.domain.account.PrivacyPreferences
import com.driveverse.app.core.domain.account.UserAccountRepository
import com.driveverse.app.core.domain.account.UserAccountSnapshot
import com.driveverse.app.core.domain.account.UserProfile
import com.driveverse.app.core.domain.auth.AuthRepository
import com.driveverse.app.core.domain.auth.AuthUser
import com.driveverse.app.core.integration.notifications.NotificationCategory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoomUserAccountRepository @Inject constructor(
    private val authRepository: AuthRepository,
    private val dao: UserAccountDao,
) : UserAccountRepository {
    @OptIn(ExperimentalCoroutinesApi::class)
    override val currentAccount: Flow<UserAccountSnapshot?> = authRepository.authState.flatMapLatest { user ->
        if (user == null) {
            flowOf(null)
        } else {
            flow {
                ensureAccountRows(user)
                emitAll(
                    combine(
                        dao.observeProfile(user.uid),
                        dao.observeNotificationPreferences(user.uid),
                        dao.observePrivacyPreferences(user.uid),
                        dao.observeEmergencyContacts(user.uid),
                        dao.observeDeletionJob(user.uid),
                    ) { profile, notifications, privacy, contacts, deletionJob ->
                        if (profile == null) {
                            null
                        } else {
                            UserAccountSnapshot(
                                authUser = user,
                                profile = UserProfile(profile.displayName, profile.profilePhotoPath),
                                notificationPreferences = NotificationCategory.entries.associate { category ->
                                    category.name to (notifications.firstOrNull { it.category == category.name }?.enabled ?: false)
                                },
                                privacyPreferences = privacy?.let {
                                    PrivacyPreferences(it.shareProfileInTrips, it.locationSharingDefault)
                                } ?: PrivacyPreferences(),
                                emergencyContacts = contacts.map { it.toDomain() },
                                deletionPending = deletionJob != null,
                            )
                        }
                    },
                )
            }
        }
    }

    override suspend fun updateDisplayName(displayName: String): AccountDataResult<Unit> {
        val uid = currentUid() ?: return AccountDataResult.Failure(AccountDataFailureCode.NOT_AUTHENTICATED)
        val normalized = AccountInputValidator.normalizeDisplayName(displayName)
            ?: return AccountDataResult.Failure(AccountDataFailureCode.INVALID_INPUT)
        return safely {
            val existing = dao.getProfile(uid) ?: return@safely AccountDataResult.Failure(AccountDataFailureCode.STORAGE_FAILURE)
            if (dao.updateProfile(existing.copy(displayName = normalized, updatedAtMs = now())) == 1) {
                AccountDataResult.Success(Unit)
            } else {
                AccountDataResult.Failure(AccountDataFailureCode.STORAGE_FAILURE)
            }
        }
    }

    override suspend fun setNotificationPreference(
        category: String,
        enabled: Boolean,
    ): AccountDataResult<Unit> {
        val uid = currentUid() ?: return AccountDataResult.Failure(AccountDataFailureCode.NOT_AUTHENTICATED)
        if (NotificationCategory.entries.none { it.name == category }) {
            return AccountDataResult.Failure(AccountDataFailureCode.INVALID_INPUT)
        }
        return safely {
            dao.upsertNotificationPreference(NotificationPreferenceEntity(uid, category, enabled, now()))
            AccountDataResult.Success(Unit)
        }
    }

    override suspend fun setPrivacyPreferences(preferences: PrivacyPreferences): AccountDataResult<Unit> {
        val uid = currentUid() ?: return AccountDataResult.Failure(AccountDataFailureCode.NOT_AUTHENTICATED)
        return safely {
            dao.upsertPrivacyPreferences(
                PrivacyPreferenceEntity(
                    ownerUid = uid,
                    shareProfileInTrips = preferences.shareProfileInTrips,
                    locationSharingDefault = preferences.locationSharingDefault,
                    updatedAtMs = now(),
                ),
            )
            AccountDataResult.Success(Unit)
        }
    }

    override suspend fun addEmergencyContact(
        displayName: String,
        phoneNumber: String,
        relationship: String?,
    ): AccountDataResult<Unit> {
        val uid = currentUid() ?: return AccountDataResult.Failure(AccountDataFailureCode.NOT_AUTHENTICATED)
        val name = AccountInputValidator.normalizeDisplayName(displayName)
            ?: return AccountDataResult.Failure(AccountDataFailureCode.INVALID_INPUT)
        val phone = AccountInputValidator.normalizePhoneNumber(phoneNumber)
            ?: return AccountDataResult.Failure(AccountDataFailureCode.INVALID_INPUT)
        val normalizedRelationship = relationship?.let(AccountInputValidator::normalizeRelationship)
        if (relationship != null && relationship.isNotBlank() && normalizedRelationship == null) {
            return AccountDataResult.Failure(AccountDataFailureCode.INVALID_INPUT)
        }
        return safely {
            val time = now()
            val inserted = dao.insertContactIfBelowLimit(
                EmergencyContactEntity(
                    ownerUid = uid,
                    contactId = java.util.UUID.randomUUID().toString(),
                    displayName = name,
                    phoneNumber = phone,
                    relationship = normalizedRelationship,
                    position = 0,
                    createdAtMs = time,
                    updatedAtMs = time,
                ),
            )
            if (inserted) AccountDataResult.Success(Unit)
            else AccountDataResult.Failure(AccountDataFailureCode.CONTACT_LIMIT_REACHED)
        }
    }

    override suspend fun removeEmergencyContact(contactId: String): AccountDataResult<Unit> {
        val uid = currentUid() ?: return AccountDataResult.Failure(AccountDataFailureCode.NOT_AUTHENTICATED)
        if (contactId.length !in 1..64) return AccountDataResult.Failure(AccountDataFailureCode.INVALID_INPUT)
        return safely {
            dao.deleteEmergencyContact(uid, contactId)
            AccountDataResult.Success(Unit)
        }
    }

    override suspend fun updateProfilePhotoPath(objectPath: String?): AccountDataResult<String?> {
        val uid = currentUid() ?: return AccountDataResult.Failure(AccountDataFailureCode.NOT_AUTHENTICATED)
        if (objectPath != null && (objectPath.isBlank() || objectPath.length > 512)) {
            return AccountDataResult.Failure(AccountDataFailureCode.INVALID_INPUT)
        }
        return safely {
            val existing = dao.getProfile(uid) ?: return@safely AccountDataResult.Failure(AccountDataFailureCode.STORAGE_FAILURE)
            val previousPath = existing.profilePhotoPath
            if (dao.updateProfile(existing.copy(profilePhotoPath = objectPath, updatedAtMs = now())) == 1) {
                AccountDataResult.Success(previousPath)
            } else {
                AccountDataResult.Failure(AccountDataFailureCode.STORAGE_FAILURE)
            }
        }
    }

    private suspend fun ensureAccountRows(user: AuthUser) {
        val time = now()
        val initialName = AccountInputValidator.normalizeDisplayName(user.displayName.orEmpty()) ?: "DriveVerse user"
        dao.insertProfileIfMissing(UserProfileEntity(user.uid, initialName, null, time, time))
        dao.insertPrivacyPreferencesIfMissing(PrivacyPreferenceEntity(ownerUid = user.uid, updatedAtMs = time))
    }

    private fun currentUid(): String? = authRepository.currentUser()?.uid?.takeIf { it.isNotBlank() }

    private suspend fun <T> safely(block: suspend () -> AccountDataResult<T>): AccountDataResult<T> = try {
        block()
    } catch (error: CancellationException) {
        throw error
    } catch (_: Exception) {
        AccountDataResult.Failure(AccountDataFailureCode.STORAGE_FAILURE)
    }

    private fun now(): Long = System.currentTimeMillis()

    private fun EmergencyContactEntity.toDomain() = EmergencyContact(
        contactId = contactId,
        displayName = displayName,
        phoneNumber = phoneNumber,
        relationship = relationship,
        position = position,
    )
}
