package com.driveverse.app.core.database

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): DriveVerseDatabase =
        Room.databaseBuilder(context, DriveVerseDatabase::class.java, "driveverse.db")
            .addMigrations(MIGRATION_1_2)
            .build()

    @Provides
    fun provideUserAccountDao(database: DriveVerseDatabase): UserAccountDao = database.userAccountDao()

    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """CREATE TABLE IF NOT EXISTS user_profiles (
                    owner_uid TEXT NOT NULL PRIMARY KEY CHECK(length(owner_uid) BETWEEN 1 AND 128),
                    display_name TEXT NOT NULL CHECK(length(display_name) BETWEEN 1 AND 60),
                    profile_photo_path TEXT CHECK(profile_photo_path IS NULL OR length(profile_photo_path) <= 512),
                    created_at_ms INTEGER NOT NULL,
                    updated_at_ms INTEGER NOT NULL CHECK(updated_at_ms >= created_at_ms)
                )""".trimIndent(),
            )
            db.execSQL(
                """CREATE TABLE IF NOT EXISTS notification_preferences (
                    owner_uid TEXT NOT NULL,
                    category TEXT NOT NULL CHECK(category IN (
                        'CONVOY_INVITATION', 'LEADER_ANNOUNCEMENT', 'MILESTONE', 'PIT_STOP',
                        'VEHICLE_SEPARATION', 'EMERGENCY', 'GROUP_COMMUNICATION', 'VEHICLE_MAINTENANCE'
                    )),
                    enabled INTEGER NOT NULL DEFAULT 0 CHECK(enabled IN (0, 1)),
                    updated_at_ms INTEGER NOT NULL,
                    PRIMARY KEY(owner_uid, category),
                    FOREIGN KEY(owner_uid) REFERENCES user_profiles(owner_uid) ON DELETE CASCADE
                )""".trimIndent(),
            )
            db.execSQL(
                """CREATE TABLE IF NOT EXISTS privacy_preferences (
                    owner_uid TEXT NOT NULL PRIMARY KEY,
                    share_profile_in_trips INTEGER NOT NULL DEFAULT 0 CHECK(share_profile_in_trips IN (0, 1)),
                    location_sharing_default INTEGER NOT NULL DEFAULT 0 CHECK(location_sharing_default IN (0, 1)),
                    updated_at_ms INTEGER NOT NULL,
                    FOREIGN KEY(owner_uid) REFERENCES user_profiles(owner_uid) ON DELETE CASCADE
                )""".trimIndent(),
            )
            db.execSQL(
                """CREATE TABLE IF NOT EXISTS emergency_contacts (
                    owner_uid TEXT NOT NULL,
                    contact_id TEXT NOT NULL CHECK(length(contact_id) BETWEEN 1 AND 64),
                    display_name TEXT NOT NULL CHECK(length(display_name) BETWEEN 1 AND 60),
                    phone_number TEXT NOT NULL CHECK(length(phone_number) BETWEEN 7 AND 16),
                    relationship TEXT CHECK(relationship IS NULL OR length(relationship) <= 40),
                    position INTEGER NOT NULL CHECK(position BETWEEN 0 AND 4),
                    created_at_ms INTEGER NOT NULL,
                    updated_at_ms INTEGER NOT NULL CHECK(updated_at_ms >= created_at_ms),
                    PRIMARY KEY(owner_uid, contact_id),
                    FOREIGN KEY(owner_uid) REFERENCES user_profiles(owner_uid) ON DELETE CASCADE
                )""".trimIndent(),
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS index_emergency_contacts_owner_uid_position " +
                    "ON emergency_contacts(owner_uid, position)",
            )
            db.execSQL(
                """CREATE TABLE IF NOT EXISTS account_deletion_jobs (
                    owner_uid TEXT NOT NULL PRIMARY KEY CHECK(length(owner_uid) BETWEEN 1 AND 128),
                    photo_object_path TEXT CHECK(photo_object_path IS NULL OR length(photo_object_path) <= 512),
                    phase TEXT NOT NULL CHECK(phase IN ('CLEANUP_PENDING', 'AUTH_DELETE_PENDING', 'IDENTITY_DELETED')),
                    requested_at_ms INTEGER NOT NULL
                )""".trimIndent(),
            )
        }
    }
}
