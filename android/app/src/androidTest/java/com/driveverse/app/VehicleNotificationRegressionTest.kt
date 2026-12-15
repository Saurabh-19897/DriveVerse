package com.driveverse.app

import android.app.NotificationManager
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.driveverse.app.core.data.vehicle.*
import com.driveverse.app.core.database.DriveVerseDatabase
import com.driveverse.app.core.domain.auth.AuthUser
import com.driveverse.app.core.domain.vehicle.*
import com.driveverse.app.core.integration.notifications.*
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test

class VehicleNotificationRegressionTest {
    @Test fun localDeliveryGatesDeduplicationAndOwnerCancellation() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        assumeTrue("Requires the isolated M4 package with notification permission", context.packageName == "com.driveverse.app.m4verify")
        val a = "notification-synthetic-${UUID.randomUUID()}"
        val b = "notification-synthetic-${UUID.randomUUID()}"
        fun user(id: String) = AuthUser(id, null, "Synthetic", true, setOf("test"))
        val auth = RoomVehicleRepositoryTest.MutableTestAuthRepository(user(a))
        val db = Room.inMemoryDatabaseBuilder(context, DriveVerseDatabase::class.java).build()
        val files = VehicleDocumentFiles(context)
        val vehicles = RoomVehicleRepository(auth, db.vehicleDao(), db.userAccountDao(), db, files)
        val m2 = RoomVehicleM2Repository(auth, db, vehicles, files)
        val m3 = RoomVehicleMaintenanceRepository(auth, db, vehicles)
        var enabled = false
        val preferences = object : NotificationPreferences {
            override suspend fun isEnabled(ownerUid: String, category: NotificationCategory) = enabled
            override suspend fun anyEnabled(ownerUid: String) = enabled
        }
        val notices = LocalVehicleNotifications(context)
        val coordinator = VehicleReminderCoordinator(context, auth, db, preferences, notices)
        val manager = context.getSystemService(NotificationManager::class.java)
        fun count() = manager.activeNotifications.count { it.tag?.startsWith("dv-maint|") == true }
        suspend fun awaitCount(expected: Int) {
            repeat(50) { if (count() == expected) return; delay(100) }
            assertEquals(expected, count())
        }
        fun ok(r: M2Result<Unit>) = assertTrue(r is M2Result.Ok)
        try {
            assertTrue("Notification permission and channel must be enabled for delivery", notices.available())
            val today = LocalDate.now()
            val v = (vehicles.createVehicle(VehicleDraft(VehicleType.CAR, "Synthetic", fuelType = FuelType.PETROL,
                insuranceExpiryDate = today, pucExpiryDate = today)) as VehicleResult.Success).value.vehicleId
            val draft = ServiceDraft(today.minusDays(1), ServiceCategory.TYRES, null, null, BigDecimal("100"),
                null, today, BigDecimal("200"), null)
            ok(m3.saveService(v, null, UUID.randomUUID().toString(), draft))
            ok(m3.saveService(v, null, UUID.randomUUID().toString(),
                draft.copy(category = ServiceCategory.BRAKES, odometer = null, nextOdometer = null)))
            ok(m2.saveReading(v, null, System.currentTimeMillis() - 1000, BigDecimal("201")))
            coordinator.deliver()
            awaitCount(0)
            enabled = true
            coordinator.deliver()
            val expected = if (java.time.LocalTime.now() >= java.time.LocalTime.of(9, 0)) 4 else 1
            awaitCount(expected)
            coordinator.deliver()
            awaitCount(expected)
            assertTrue(manager.activeNotifications.filter { it.tag?.startsWith("dv-maint|") == true }.all {
                it.notification.extras.getCharSequence("android.title") == "Vehicle reminder"
            })
            auth.switchTo(user(b))
            coordinator.refreshAfterSystemChange()
            awaitCount(0)
            auth.switchTo(user(a))
            val reminder = requireNotNull(m3.observe(v).first { it != null }).reminders.first { it.kind == ReminderKind.SERVICE }
            ok(m3.modifyReminder(v, reminder.id, today.plusDays(5), BigDecimal("300")))
            coordinator.deliver()
            awaitCount(0)
            assertTrue(vehicles.deleteVehicle(v) is VehicleResult.Success)
            coordinator.refreshAfterSystemChange()
            awaitCount(0)
        } finally {
            notices.cancelOwner(a)
            notices.cancelOwner(b)
            db.close()
            files.deleteOwner(a)
            files.deleteOwner(b)
        }
    }
}
