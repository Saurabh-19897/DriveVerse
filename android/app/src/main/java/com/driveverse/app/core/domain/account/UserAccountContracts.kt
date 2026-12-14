package com.driveverse.app.core.domain.account

import com.driveverse.app.core.domain.auth.AuthUser
import kotlinx.coroutines.flow.Flow

data class UserProfile(
    val displayName: String,
    val profilePhotoPath: String?,
)

data class EmergencyContact(
    val contactId: String,
    val displayName: String,
    val phoneNumber: String,
    val relationship: String?,
    val position: Int,
)

data class PrivacyPreferences(
    val shareProfileInTrips: Boolean = false,
    val locationSharingDefault: Boolean = false,
)

data class UserAccountSnapshot(
    val authUser: AuthUser,
    val profile: UserProfile,
    val notificationPreferences: Map<String, Boolean>,
    val privacyPreferences: PrivacyPreferences,
    val emergencyContacts: List<EmergencyContact>,
    val deletionPending: Boolean,
)

enum class AccountDataFailureCode {
    NOT_AUTHENTICATED,
    INVALID_INPUT,
    CONTACT_LIMIT_REACHED,
    STORAGE_FAILURE,
}

sealed interface AccountDataResult<out T> {
    data class Success<T>(val value: T) : AccountDataResult<T>
    data class Failure(val code: AccountDataFailureCode) : AccountDataResult<Nothing>
}

interface UserAccountRepository {
    val currentAccount: Flow<UserAccountSnapshot?>

    suspend fun updateDisplayName(displayName: String): AccountDataResult<Unit>
    suspend fun setNotificationPreference(category: String, enabled: Boolean): AccountDataResult<Unit>
    suspend fun setPrivacyPreferences(preferences: PrivacyPreferences): AccountDataResult<Unit>
    suspend fun addEmergencyContact(
        displayName: String,
        phoneNumber: String,
        relationship: String?,
    ): AccountDataResult<Unit>
    suspend fun removeEmergencyContact(contactId: String): AccountDataResult<Unit>
    suspend fun updateProfilePhotoPath(objectPath: String?): AccountDataResult<String?>
}
