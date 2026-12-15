package com.driveverse.app

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.driveverse.app.core.data.vehicle.*
import com.driveverse.app.core.database.DriveVerseDatabase
import com.driveverse.app.core.domain.auth.AuthUser
import com.driveverse.app.core.domain.vehicle.*
import java.math.BigDecimal
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class VehicleHistoryRepositoryTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val a = "history-synthetic-a"
    private val b = "history-synthetic-b"
    private fun user(uid: String) = AuthUser(uid, null, "Synthetic", true, setOf("test"))
    private val auth = RoomVehicleRepositoryTest.MutableTestAuthRepository(user(a))
    private lateinit var db: DriveVerseDatabase
    private lateinit var vehicles: RoomVehicleRepository
    private lateinit var m2: RoomVehicleM2Repository
    private lateinit var m3: RoomVehicleMaintenanceRepository
    private lateinit var history: RoomVehicleHistoryRepository
    private lateinit var files: VehicleDocumentFiles
    private fun ok(result: M2Result<Unit>) = assertTrue("Expected success", result is M2Result.Ok)
    private fun request() = UUID.randomUUID().toString()
    private fun d(value: String) = BigDecimal(value)
    private suspend fun vehicle(type: VehicleType = VehicleType.CAR): String =
        (vehicles.createVehicle(VehicleDraft(type, "Synthetic", fuelType = FuelType.PETROL,
            insuranceExpiryDate = LocalDate.now().plusDays(5), pucExpiryDate = LocalDate.now().minusDays(1))) as VehicleResult.Success).value.vehicleId
    private suspend fun source(id: String) =
        (history.observe(id).first { it is VehicleHistoryAccess.Available } as VehicleHistoryAccess.Available).source
    private fun fuel(time: Long, km: String, quantity: String = "10") =
        FuelDraft(time, FuelType.PETROL, FuelUnit.LITRE, d(quantity), d("10.25"), "INR", true, d(km), null, null)

    @Before fun setup() {
        db = Room.inMemoryDatabaseBuilder(context, DriveVerseDatabase::class.java).build()
        files = VehicleDocumentFiles(context)
        vehicles = RoomVehicleRepository(auth, db.vehicleDao(), db.userAccountDao(), db, files)
        m2 = RoomVehicleM2Repository(auth, db, vehicles, files)
        m3 = RoomVehicleMaintenanceRepository(auth, db, vehicles)
        history = RoomVehicleHistoryRepository(auth, db)
    }
    @After fun close() { db.close(); files.deleteOwner(a); files.deleteOwner(b) }

    @Test fun sourceMutationsUpdateStatisticsAndHistory() = runBlocking {
        val v = vehicle()
        val now = System.currentTimeMillis() - 10000
        ok(m2.saveFuel(v, null, fuel(now, "100")))
        ok(m2.saveFuel(v, null, fuel(now + 1000, "400", "20")))
        var s = source(v)
        fun calculate(source: VehicleHistorySource) = VehicleHistoryCalculator.calculate(source, HistoryPeriod.AllTime,
            ZoneId.systemDefault(), LocalDate.now())
        assertEquals(d("300.0"), calculate(s).distance)
        assertEquals(d("15.0"), calculate(s).averages.single().value)
        val changes = history.observe(v)
        ok(m2.saveFuel(v, s.fuel.last().id, fuel(now + 1000, "500", "20")))
        s = (changes.first { it is VehicleHistoryAccess.Available } as VehicleHistoryAccess.Available).source
        assertEquals(d("400.0"), calculate(s).distance)
        ok(m2.deleteFuel(v, s.fuel.last().id))
        s = source(v)
        assertNull(calculate(s).distance)
        assertTrue(calculate(s).averages.isEmpty())
    }

    @Test fun activeObserverRefreshesAndRejectsForeignRoutesOnSwitch() = runBlocking {
        val va = vehicle()
        val stream = history.observe(va)
        assertTrue(stream.first { it is VehicleHistoryAccess.Available } is VehicleHistoryAccess.Available)
        auth.switchTo(user(b))
        val vb = vehicle(VehicleType.MOTORCYCLE)
        assertEquals(VehicleHistoryAccess.Unavailable, stream.first { it == VehicleHistoryAccess.Unavailable })
        assertEquals(vb, source(vb).vehicle.vehicleId)
        assertTrue(m2.saveFuel(va, null, fuel(System.currentTimeMillis() - 1000, "100")) is M2Result.Failed)
        auth.switchTo(null)
        assertEquals(VehicleHistoryAccess.Unavailable, history.observe(vb).first { it != VehicleHistoryAccess.Loading })
    }

    @Test fun serviceExpenseReminderAndDeletionUseOneSnapshot() = runBlocking {
        val v = vehicle()
        val today = LocalDate.now()
        val service = ServiceDraft(today.minusDays(2), ServiceCategory.TYRES, "Synthetic", null, d("100"),
            MoneyInput(d("12.50"), "INR"), today.plusDays(10), d("200"), null)
        ok(m3.saveService(v, null, request(), service))
        var s = source(v)
        assertEquals(1, s.expenses.size)
        assertEquals(s.services.single().id, s.expenses.single().draft.serviceId)
        assertEquals(3, s.reminders.count { it.status == ReminderStatus.ACTIVE })
        ok(m3.deleteService(v, s.services.single().id))
        s = source(v)
        assertNull(s.expenses.single().draft.serviceId)
        val stats = VehicleHistoryCalculator.calculate(s, HistoryPeriod.AllTime, ZoneId.systemDefault(), today)
        assertEquals(d("12.50"), stats.maintenanceSpend["INR"])
        assertTrue(vehicles.deleteVehicle(v) is VehicleResult.Success)
        assertEquals(VehicleHistoryAccess.Unavailable, history.observe(v).first { it != VehicleHistoryAccess.Loading })
    }
}
