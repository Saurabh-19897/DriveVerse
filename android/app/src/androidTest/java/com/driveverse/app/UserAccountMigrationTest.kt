package com.driveverse.app

import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import com.driveverse.app.core.database.DatabaseModule
import com.driveverse.app.core.database.MIGRATION_4_5
import com.driveverse.app.core.database.DriveVerseDatabase
import com.driveverse.app.core.database.EmergencyContactEntity
import com.driveverse.app.core.database.OdometerReadingEntity
import com.driveverse.app.core.database.UserProfileEntity
import com.driveverse.app.core.database.VehicleEntity
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

@RunWith(AndroidJUnit4::class)
class UserAccountMigrationTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val databaseName = "phase05-migration-test.db"
    private lateinit var database: DriveVerseDatabase

    @Before
    fun createVersionOneDatabase() {
        context.deleteDatabase(databaseName)
        val file = context.getDatabasePath(databaseName)
        file.parentFile?.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(file, null).use { legacy ->
            legacy.execSQL("CREATE TABLE foundation_metadata (`key` TEXT NOT NULL, `value` TEXT NOT NULL, PRIMARY KEY(`key`))")
            legacy.execSQL("INSERT INTO foundation_metadata (`key`, `value`) VALUES ('existing', 'retained')")
            legacy.version = 1
        }
        database = Room.databaseBuilder(context, DriveVerseDatabase::class.java, databaseName)
            .addMigrations(DatabaseModule.MIGRATION_1_2, DatabaseModule.MIGRATION_2_3, DatabaseModule.MIGRATION_3_4, MIGRATION_4_5)
            .allowMainThreadQueries()
            .build()
    }

    @Test
    fun migrationAddsOwnerScopedVehiclesAndInitialOdometerWithoutDestructiveFallback() = runBlocking {
        val db = database.openHelper.writableDatabase
        assertEquals(5, db.version)
        assertEquals(1, scalarCount(db, "SELECT COUNT(*) FROM foundation_metadata WHERE `key` = 'existing'"))
        assertEquals(0, scalarCount(db, "SELECT COUNT(*) FROM pragma_table_info('vehicles') WHERE name = 'current_odometer'"))

        db.execSQL("INSERT INTO user_profiles(owner_uid, display_name, created_at_ms, updated_at_ms) VALUES ('vehicle-a', 'Owner A', 10, 10)")
        db.execSQL("INSERT INTO user_profiles(owner_uid, display_name, created_at_ms, updated_at_ms) VALUES ('vehicle-b', 'Owner B', 10, 10)")
        val dao = database.vehicleDao()
        dao.insertVehicleWithInitialOdometer(
            vehicle("car-a", "vehicle-a", "Shared nickname"),
            odometer("reading-a", "vehicle-a", "car-a", 123_456),
        )
        dao.insertVehicleWithInitialOdometer(vehicle("car-a2", "vehicle-a", "Shared nickname"), null)
        dao.insertVehicleWithInitialOdometer(
            vehicle("car-b", "vehicle-b", "Shared nickname"),
            odometer("reading-b", "vehicle-b", "car-b", 5),
        )
        assertEquals(2, scalarCount(db, "SELECT COUNT(*) FROM vehicles WHERE owner_uid = 'vehicle-a'"))
        assertEquals(1, dao.odometerReadings("vehicle-a", "car-a").size)
        assertEquals(1, dao.odometerReadings("vehicle-b", "car-b").size)
        assertEquals(0, scalarCount(db, "SELECT COUNT(*) FROM pragma_table_info('vehicles') WHERE name LIKE '%odometer%'"))

        assertThrows(SQLiteConstraintException::class.java) {
            db.execSQL("INSERT INTO vehicles(vehicle_id, owner_uid, vehicle_type, nickname, created_at_ms, updated_at_ms) VALUES ('invalid', 'vehicle-a', 'TRUCK', 'Bad', 10, 10)")
        }
        assertThrows(SQLiteConstraintException::class.java) {
            db.execSQL("INSERT INTO odometer_readings(reading_id, owner_uid, vehicle_id, reading_tenths_km, recorded_at_ms, source) VALUES ('foreign-reading', 'vehicle-b', 'car-a', 10, 10, 'INITIAL')")
        }
        assertThrows(SQLiteConstraintException::class.java) {
            db.execSQL("INSERT INTO odometer_readings(reading_id, owner_uid, vehicle_id, reading_tenths_km, recorded_at_ms, source) VALUES ('negative-reading', 'vehicle-a', 'car-a', -1, 10, 'INITIAL')")
        }

        assertThrows(SQLiteConstraintException::class.java) {
            runBlocking {
                dao.insertVehicleWithInitialOdometer(
                    vehicle("rolled-back", "vehicle-a", "Will roll back"),
                    odometer("reading-rollback", "vehicle-a", "car-a", 200),
                )
            }
        }
        assertNull(dao.getVehicle("vehicle-a", "rolled-back"))

        database.userAccountDao().deleteAccountData("vehicle-a")
        assertEquals(0, scalarCount(db, "SELECT COUNT(*) FROM vehicles WHERE owner_uid = 'vehicle-a'"))
        assertEquals(0, scalarCount(db, "SELECT COUNT(*) FROM odometer_readings WHERE owner_uid = 'vehicle-a'"))
        assertEquals(1, scalarCount(db, "SELECT COUNT(*) FROM vehicles WHERE owner_uid = 'vehicle-b'"))
        assertEquals(1, scalarCount(db, "SELECT COUNT(*) FROM odometer_readings WHERE owner_uid = 'vehicle-b'"))
    }

    private fun vehicle(vehicleId: String, ownerUid: String, nickname: String) = VehicleEntity(
        vehicleId = vehicleId,
        ownerUid = ownerUid,
        vehicleType = "CAR",
        nickname = nickname,
        manufacturer = null,
        model = null,
        variant = null,
        manufacturingYear = null,
        registrationNumber = null,
        fuelType = null,
        engineCapacityCc = null,
        fuelCapacityMilliunits = null,
        purchaseDate = null,
        colour = null,
        transmissionType = null,
        registrationDate = null,
        registrationExpiryDate = null,
        insuranceProvider = null,
        insurancePolicyNumber = null,
        insuranceStartDate = null,
        insuranceExpiryDate = null,
        createdAtMs = 10,
        updatedAtMs = 10,
    )

    private fun odometer(readingId: String, ownerUid: String, vehicleId: String, readingTenthsKm: Long) =
        OdometerReadingEntity(readingId, ownerUid, vehicleId, readingTenthsKm, 10, "INITIAL")

    @After
    fun closeDatabase() {
        if (::database.isInitialized) database.close()
        context.deleteDatabase(databaseName)
    }

    @Test
    fun migrationRetainsFoundationAndConstrainsUidOwnedRows() = runBlocking {
        val db = database.openHelper.writableDatabase
        assertEquals("retained", db.query("SELECT value FROM foundation_metadata WHERE `key` = 'existing'").use { cursor ->
            assertEquals(true, cursor.moveToFirst())
            cursor.getString(0)
        })

        db.execSQL("INSERT INTO user_profiles(owner_uid, display_name, created_at_ms, updated_at_ms) VALUES ('alice', 'Alice', 10, 10)")
        db.execSQL("INSERT INTO user_profiles(owner_uid, display_name, created_at_ms, updated_at_ms) VALUES ('bob', 'Bob', 10, 10)")
        db.execSQL("INSERT INTO privacy_preferences(owner_uid, updated_at_ms) VALUES ('alice', 10)")
        db.execSQL("INSERT INTO notification_preferences(owner_uid, category, updated_at_ms) VALUES ('alice', 'MILESTONE', 10)")
        db.execSQL("INSERT INTO emergency_contacts(owner_uid, contact_id, display_name, phone_number, position, created_at_ms, updated_at_ms) VALUES ('alice', 'a1', 'Alex', '+919876543210', 0, 10, 10)")
        db.execSQL("INSERT INTO emergency_contacts(owner_uid, contact_id, display_name, phone_number, position, created_at_ms, updated_at_ms) VALUES ('bob', 'b1', 'Sam', '1234567', 0, 10, 10)")

        assertEquals(
            1,
            database.userAccountDao().updateProfile(
                UserProfileEntity("alice", "Alice Updated", null, 10, 11),
            ),
        )
        assertEquals("Alice Updated", database.userAccountDao().getProfile("alice")?.displayName)
        assertEquals(1, scalarCount(db, "SELECT COUNT(*) FROM emergency_contacts WHERE owner_uid = 'alice'"))
        assertEquals(1, scalarCount(db, "SELECT COUNT(*) FROM notification_preferences WHERE owner_uid = 'alice'"))
        assertEquals(1, scalarCount(db, "SELECT COUNT(*) FROM privacy_preferences WHERE owner_uid = 'alice'"))

        val dao = database.userAccountDao()
        for (contactNumber in 2..5) {
            assertTrue(
                dao.insertContactIfBelowLimit(
                    EmergencyContactEntity(
                        ownerUid = "alice",
                        contactId = "a$contactNumber",
                        displayName = "Alex $contactNumber",
                        phoneNumber = "+9198765432$contactNumber",
                        relationship = null,
                        position = 0,
                        createdAtMs = 10,
                        updatedAtMs = 10,
                    ),
                ),
            )
        }
        assertFalse(
            dao.insertContactIfBelowLimit(
                EmergencyContactEntity(
                    ownerUid = "alice",
                    contactId = "a6",
                    displayName = "Alex 6",
                    phoneNumber = "+919876543216",
                    relationship = null,
                    position = 0,
                    createdAtMs = 10,
                    updatedAtMs = 10,
                ),
            ),
        )
        assertEquals(5, scalarCount(db, "SELECT COUNT(*) FROM emergency_contacts WHERE owner_uid = 'alice'"))
        assertEquals(1, scalarCount(db, "SELECT COUNT(*) FROM emergency_contacts WHERE owner_uid = 'bob'"))
        assertEquals(0, scalarCount(db, "SELECT location_sharing_default FROM privacy_preferences WHERE owner_uid = 'alice'"))
        assertThrows(SQLiteConstraintException::class.java) {
            db.execSQL("INSERT INTO notification_preferences(owner_uid, category, updated_at_ms) VALUES ('missing', 'MILESTONE', 10)")
        }
        assertThrows(SQLiteConstraintException::class.java) {
            db.execSQL("INSERT INTO notification_preferences(owner_uid, category, updated_at_ms) VALUES ('alice', 'UNAPPROVED', 10)")
        }
        assertThrows(SQLiteConstraintException::class.java) {
            db.execSQL("INSERT INTO emergency_contacts(owner_uid, contact_id, display_name, phone_number, position, created_at_ms, updated_at_ms) VALUES ('alice', 'bad', 'Bad', '12345', 1, 10, 10)")
        }

        db.execSQL("DELETE FROM user_profiles WHERE owner_uid = 'alice'")
        assertEquals(0, scalarCount(db, "SELECT COUNT(*) FROM emergency_contacts WHERE owner_uid = 'alice'"))
        assertEquals(0, scalarCount(db, "SELECT COUNT(*) FROM notification_preferences WHERE owner_uid = 'alice'"))
        assertEquals(1, scalarCount(db, "SELECT COUNT(*) FROM user_profiles WHERE owner_uid = 'bob'"))
    }

    @Test
    fun populatedVersionTwoMigrationPreservesPhaseFourAccountRows() = runBlocking {
        database.close()
        context.deleteDatabase(databaseName)
        val file = context.getDatabasePath(databaseName)
        file.parentFile?.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(file, null).use { legacy ->
            legacy.execSQL("CREATE TABLE foundation_metadata (`key` TEXT NOT NULL, `value` TEXT NOT NULL, PRIMARY KEY(`key`))")
            legacy.execSQL("INSERT INTO foundation_metadata (`key`, `value`) VALUES ('existing', 'retained-v2')")
            legacy.execSQL("CREATE TABLE user_profiles (owner_uid TEXT NOT NULL PRIMARY KEY CHECK(length(owner_uid) BETWEEN 1 AND 128), display_name TEXT NOT NULL CHECK(length(display_name) BETWEEN 1 AND 60), profile_photo_path TEXT CHECK(profile_photo_path IS NULL OR length(profile_photo_path) <= 512), created_at_ms INTEGER NOT NULL, updated_at_ms INTEGER NOT NULL CHECK(updated_at_ms >= created_at_ms))")
            legacy.execSQL("CREATE TABLE notification_preferences (owner_uid TEXT NOT NULL, category TEXT NOT NULL CHECK(category IN ('CONVOY_INVITATION','LEADER_ANNOUNCEMENT','MILESTONE','PIT_STOP','VEHICLE_SEPARATION','EMERGENCY','GROUP_COMMUNICATION','VEHICLE_MAINTENANCE')), enabled INTEGER NOT NULL DEFAULT 0 CHECK(enabled IN (0,1)), updated_at_ms INTEGER NOT NULL, PRIMARY KEY(owner_uid,category), FOREIGN KEY(owner_uid) REFERENCES user_profiles(owner_uid) ON DELETE CASCADE)")
            legacy.execSQL("CREATE TABLE privacy_preferences (owner_uid TEXT NOT NULL PRIMARY KEY, share_profile_in_trips INTEGER NOT NULL DEFAULT 0 CHECK(share_profile_in_trips IN (0,1)), location_sharing_default INTEGER NOT NULL DEFAULT 0 CHECK(location_sharing_default IN (0,1)), updated_at_ms INTEGER NOT NULL, FOREIGN KEY(owner_uid) REFERENCES user_profiles(owner_uid) ON DELETE CASCADE)")
            legacy.execSQL("CREATE TABLE emergency_contacts (owner_uid TEXT NOT NULL, contact_id TEXT NOT NULL CHECK(length(contact_id) BETWEEN 1 AND 64), display_name TEXT NOT NULL CHECK(length(display_name) BETWEEN 1 AND 60), phone_number TEXT NOT NULL CHECK(length(phone_number) BETWEEN 7 AND 16), relationship TEXT CHECK(relationship IS NULL OR length(relationship) <= 40), position INTEGER NOT NULL CHECK(position BETWEEN 0 AND 4), created_at_ms INTEGER NOT NULL, updated_at_ms INTEGER NOT NULL CHECK(updated_at_ms >= created_at_ms), PRIMARY KEY(owner_uid,contact_id), FOREIGN KEY(owner_uid) REFERENCES user_profiles(owner_uid) ON DELETE CASCADE)")
            legacy.execSQL("CREATE INDEX index_emergency_contacts_owner_uid_position ON emergency_contacts(owner_uid,position)")
            legacy.execSQL("CREATE TABLE account_deletion_jobs (owner_uid TEXT NOT NULL PRIMARY KEY CHECK(length(owner_uid) BETWEEN 1 AND 128), photo_object_path TEXT CHECK(photo_object_path IS NULL OR length(photo_object_path) <= 512), phase TEXT NOT NULL CHECK(phase IN ('CLEANUP_PENDING','AUTH_DELETE_PENDING','IDENTITY_DELETED')), requested_at_ms INTEGER NOT NULL)")
            legacy.execSQL("INSERT INTO user_profiles(owner_uid,display_name,profile_photo_path,created_at_ms,updated_at_ms) VALUES ('migrate-a','Owner A',NULL,10,11)")
            legacy.execSQL("INSERT INTO notification_preferences(owner_uid,category,enabled,updated_at_ms) VALUES ('migrate-a','VEHICLE_MAINTENANCE',1,11)")
            legacy.execSQL("INSERT INTO privacy_preferences(owner_uid,share_profile_in_trips,location_sharing_default,updated_at_ms) VALUES ('migrate-a',1,0,11)")
            legacy.execSQL("INSERT INTO emergency_contacts(owner_uid,contact_id,display_name,phone_number,relationship,position,created_at_ms,updated_at_ms) VALUES ('migrate-a','contact-1','Alex','1234567','Friend',0,10,11)")
            legacy.execSQL("INSERT INTO account_deletion_jobs(owner_uid,photo_object_path,phase,requested_at_ms) VALUES ('migrate-deletion',NULL,'AUTH_DELETE_PENDING',11)")
            legacy.version = 2
        }
        database = Room.databaseBuilder(context, DriveVerseDatabase::class.java, databaseName)
            .addMigrations(DatabaseModule.MIGRATION_2_3, DatabaseModule.MIGRATION_3_4, MIGRATION_4_5)
            .allowMainThreadQueries()
            .build()

        val db = database.openHelper.writableDatabase
        assertEquals(5, db.version)
        assertEquals("retained-v2", db.query("SELECT value FROM foundation_metadata WHERE `key`='existing'").use { cursor -> cursor.moveToFirst(); cursor.getString(0) })
        assertEquals("Owner A", database.userAccountDao().getProfile("migrate-a")?.displayName)
        assertEquals(1, scalarCount(db, "SELECT enabled FROM notification_preferences WHERE owner_uid='migrate-a' AND category='VEHICLE_MAINTENANCE'"))
        assertEquals(1, scalarCount(db, "SELECT share_profile_in_trips FROM privacy_preferences WHERE owner_uid='migrate-a'"))
        assertEquals(1, scalarCount(db, "SELECT COUNT(*) FROM emergency_contacts WHERE owner_uid='migrate-a' AND contact_id='contact-1'"))
        assertEquals(1, scalarCount(db, "SELECT COUNT(*) FROM account_deletion_jobs WHERE owner_uid='migrate-deletion' AND phase='AUTH_DELETE_PENDING' AND requested_at_ms=11"))

        database.vehicleDao().insertVehicleWithInitialOdometer(
            vehicle("migrated-car", "migrate-a", "Migrated vehicle"),
            odometer("migrated-odo", "migrate-a", "migrated-car", 45_600),
        )
        assertEquals(1, database.vehicleDao().odometerReadings("migrate-a", "migrated-car").size)
    }

    private fun scalarCount(db: androidx.sqlite.db.SupportSQLiteDatabase, sql: String): Int =
        db.query(sql).use { cursor ->
            assertEquals(true, cursor.moveToFirst())
            cursor.getInt(0)
        }
}
