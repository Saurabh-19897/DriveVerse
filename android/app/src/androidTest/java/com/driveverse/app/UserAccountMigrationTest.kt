package com.driveverse.app

import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import com.driveverse.app.core.database.DatabaseModule
import com.driveverse.app.core.database.DriveVerseDatabase
import com.driveverse.app.core.database.EmergencyContactEntity
import com.driveverse.app.core.database.UserProfileEntity
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

@RunWith(AndroidJUnit4::class)
class UserAccountMigrationTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val databaseName = "phase04-migration-test.db"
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
            .addMigrations(DatabaseModule.MIGRATION_1_2)
            .allowMainThreadQueries()
            .build()
    }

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

    private fun scalarCount(db: androidx.sqlite.db.SupportSQLiteDatabase, sql: String): Int =
        db.query(sql).use { cursor ->
            assertEquals(true, cursor.moveToFirst())
            cursor.getInt(0)
        }
}
