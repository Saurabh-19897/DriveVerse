package com.driveverse.app

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.driveverse.app.core.database.DriveVerseDatabase
import com.driveverse.app.core.database.NotificationPreferenceEntity
import com.driveverse.app.core.database.UserProfileEntity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

@RunWith(AndroidJUnit4::class)
class NotificationPreferencesPersistenceTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val databaseName = "phase04-notification-reopen-test.db"

    @Test
    fun enabledCategoryRemainsAfterRoomDatabaseIsClosedAndReopened() = runBlocking {
        context.deleteDatabase(databaseName)
        val firstOpen = Room.databaseBuilder(context, DriveVerseDatabase::class.java, databaseName).build()
        try {
            val dao = firstOpen.userAccountDao()
            dao.insertProfileIfMissing(UserProfileEntity("notification-test-user", "Test User", createdAtMs = 1, updatedAtMs = 1))
            dao.upsertNotificationPreference(
                NotificationPreferenceEntity(
                    ownerUid = "notification-test-user",
                    category = "MILESTONE",
                    enabled = true,
                    updatedAtMs = 2,
                ),
            )
        } finally {
            firstOpen.close()
        }

        val reopened = Room.databaseBuilder(context, DriveVerseDatabase::class.java, databaseName).build()
        try {
            assertEquals(true, reopened.userAccountDao().notificationEnabled("notification-test-user", "MILESTONE"))
        } finally {
            reopened.close()
            context.deleteDatabase(databaseName)
        }
    }
}
