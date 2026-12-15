package com.driveverse.app.core.database

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** Reserved app-level metadata table; retained for forward-compatible app settings. */
@Entity(tableName = "foundation_metadata")
data class FoundationMetadataEntity(
    @PrimaryKey val key: String,
    val value: String,
)

@Entity(tableName = "user_profiles")
data class UserProfileEntity(
    @PrimaryKey @androidx.room.ColumnInfo(name = "owner_uid") val ownerUid: String,
    @androidx.room.ColumnInfo(name = "display_name") val displayName: String,
    @androidx.room.ColumnInfo(name = "profile_photo_path") val profilePhotoPath: String? = null,
    @androidx.room.ColumnInfo(name = "created_at_ms") val createdAtMs: Long,
    @androidx.room.ColumnInfo(name = "updated_at_ms") val updatedAtMs: Long,
)

@Entity(
    tableName = "notification_preferences",
    primaryKeys = ["owner_uid", "category"],
    foreignKeys = [
        ForeignKey(
            entity = UserProfileEntity::class,
            parentColumns = ["owner_uid"],
            childColumns = ["owner_uid"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class NotificationPreferenceEntity(
    @androidx.room.ColumnInfo(name = "owner_uid") val ownerUid: String,
    val category: String,
    @androidx.room.ColumnInfo(defaultValue = "0") val enabled: Boolean,
    @androidx.room.ColumnInfo(name = "updated_at_ms") val updatedAtMs: Long,
)

@Entity(
    tableName = "privacy_preferences",
    foreignKeys = [
        ForeignKey(
            entity = UserProfileEntity::class,
            parentColumns = ["owner_uid"],
            childColumns = ["owner_uid"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class PrivacyPreferenceEntity(
    @PrimaryKey @androidx.room.ColumnInfo(name = "owner_uid") val ownerUid: String,
    @androidx.room.ColumnInfo(name = "share_profile_in_trips", defaultValue = "0") val shareProfileInTrips: Boolean = false,
    @androidx.room.ColumnInfo(name = "location_sharing_default", defaultValue = "0") val locationSharingDefault: Boolean = false,
    @androidx.room.ColumnInfo(name = "updated_at_ms") val updatedAtMs: Long,
)

@Entity(
    tableName = "emergency_contacts",
    primaryKeys = ["owner_uid", "contact_id"],
    foreignKeys = [
        ForeignKey(
            entity = UserProfileEntity::class,
            parentColumns = ["owner_uid"],
            childColumns = ["owner_uid"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["owner_uid", "position"])],
)
data class EmergencyContactEntity(
    @androidx.room.ColumnInfo(name = "owner_uid") val ownerUid: String,
    @androidx.room.ColumnInfo(name = "contact_id") val contactId: String,
    @androidx.room.ColumnInfo(name = "display_name") val displayName: String,
    @androidx.room.ColumnInfo(name = "phone_number") val phoneNumber: String,
    val relationship: String?,
    val position: Int,
    @androidx.room.ColumnInfo(name = "created_at_ms") val createdAtMs: Long,
    @androidx.room.ColumnInfo(name = "updated_at_ms") val updatedAtMs: Long,
)

/** Deliberately has no FK so a retry record survives local account-row deletion. */
@Entity(tableName = "account_deletion_jobs")
data class AccountDeletionJobEntity(
    @PrimaryKey @androidx.room.ColumnInfo(name = "owner_uid") val ownerUid: String,
    @androidx.room.ColumnInfo(name = "photo_object_path") val photoObjectPath: String?,
    val phase: String,
    @androidx.room.ColumnInfo(name = "requested_at_ms") val requestedAtMs: Long,
)

@Dao
interface UserAccountDao {
    @Query("SELECT * FROM user_profiles WHERE owner_uid = :ownerUid LIMIT 1")
    fun observeProfile(ownerUid: String): Flow<UserProfileEntity?>

    @Query("SELECT * FROM notification_preferences WHERE owner_uid = :ownerUid ORDER BY category")
    fun observeNotificationPreferences(ownerUid: String): Flow<List<NotificationPreferenceEntity>>

    @Query("SELECT enabled FROM notification_preferences WHERE owner_uid = :ownerUid AND category = :category LIMIT 1")
    suspend fun notificationEnabled(ownerUid: String, category: String): Boolean?

    @Query("SELECT MAX(enabled) FROM notification_preferences WHERE owner_uid = :ownerUid")
    suspend fun anyNotificationEnabled(ownerUid: String): Boolean?

    @Query("SELECT * FROM privacy_preferences WHERE owner_uid = :ownerUid LIMIT 1")
    fun observePrivacyPreferences(ownerUid: String): Flow<PrivacyPreferenceEntity?>

    @Query("SELECT * FROM emergency_contacts WHERE owner_uid = :ownerUid ORDER BY position, contact_id")
    fun observeEmergencyContacts(ownerUid: String): Flow<List<EmergencyContactEntity>>

    @Query("SELECT * FROM account_deletion_jobs WHERE owner_uid = :ownerUid LIMIT 1")
    fun observeDeletionJob(ownerUid: String): Flow<AccountDeletionJobEntity?>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertProfileIfMissing(profile: UserProfileEntity)

    @Update
    suspend fun updateProfile(profile: UserProfileEntity): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPrivacyPreferences(preferences: PrivacyPreferenceEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPrivacyPreferencesIfMissing(preferences: PrivacyPreferenceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNotificationPreference(preference: NotificationPreferenceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEmergencyContact(contact: EmergencyContactEntity)

    @Transaction
    suspend fun insertContactIfBelowLimit(contact: EmergencyContactEntity): Boolean {
        val count = countEmergencyContacts(contact.ownerUid)
        if (count >= 5) return false
        upsertEmergencyContact(contact.copy(position = count))
        return true
    }

    @Query("DELETE FROM emergency_contacts WHERE owner_uid = :ownerUid AND contact_id = :contactId")
    suspend fun deleteEmergencyContact(ownerUid: String, contactId: String)

    @Query("SELECT COUNT(*) FROM emergency_contacts WHERE owner_uid = :ownerUid")
    suspend fun countEmergencyContacts(ownerUid: String): Int

    @Query("SELECT * FROM user_profiles WHERE owner_uid = :ownerUid LIMIT 1")
    suspend fun getProfile(ownerUid: String): UserProfileEntity?

    @Query("SELECT * FROM account_deletion_jobs WHERE owner_uid = :ownerUid LIMIT 1")
    suspend fun getDeletionJob(ownerUid: String): AccountDeletionJobEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDeletionJob(job: AccountDeletionJobEntity)

    @Query("DELETE FROM user_profiles WHERE owner_uid = :ownerUid")
    suspend fun deleteProfile(ownerUid: String)

    @Query("DELETE FROM account_deletion_jobs WHERE owner_uid = :ownerUid")
    suspend fun deleteDeletionJob(ownerUid: String)

    @Transaction
    suspend fun deleteAccountData(ownerUid: String) {
        deleteProfile(ownerUid)
        deleteDeletionJob(ownerUid)
    }

    @Query("SELECT * FROM account_deletion_jobs WHERE phase = 'IDENTITY_DELETED'")
    suspend fun identityDeletedJobs(): List<AccountDeletionJobEntity>

    @Query("SELECT * FROM account_deletion_jobs")
    suspend fun deletionJobs(): List<AccountDeletionJobEntity>
}

/** Room schema for Phase 04 account data; all records are scoped by Firebase UID. */
@Database(
    entities = [
        FoundationMetadataEntity::class,
        UserProfileEntity::class,
        NotificationPreferenceEntity::class,
        PrivacyPreferenceEntity::class,
        EmergencyContactEntity::class,
        AccountDeletionJobEntity::class,
        VehicleEntity::class,
        OdometerReadingEntity::class,
        VehicleDocumentEntity::class,
        FuelLogEntity::class,
        VehicleDeletionJobEntity::class,
        ServiceRecordEntity::class,
        MaintenanceExpenseEntity::class,
        VehicleReminderEntity::class,
        ReminderDeliveryEntity::class,
    ],
    version = 5,
    exportSchema = true,
)
abstract class DriveVerseDatabase : RoomDatabase() {
    abstract fun userAccountDao(): UserAccountDao
    abstract fun vehicleDao(): VehicleDao
    abstract fun vehicleM2Dao(): VehicleM2Dao
    abstract fun vehicleMaintenanceDao(): VehicleMaintenanceDao
}
