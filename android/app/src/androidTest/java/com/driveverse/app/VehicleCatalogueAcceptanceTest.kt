package com.driveverse.app

import android.graphics.Bitmap
import android.net.Uri
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.driveverse.app.core.data.vehicle.*
import com.driveverse.app.core.database.DriveVerseDatabase
import com.driveverse.app.core.domain.auth.AuthUser
import com.driveverse.app.core.domain.vehicle.*
import java.io.ByteArrayOutputStream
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

/** Executes the catalogue procedures against production repositories using synthetic owners and files. */
class VehicleCatalogueAcceptanceTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val a = "catalogue-a-${UUID.randomUUID()}"
    private val b = "catalogue-b-${UUID.randomUUID()}"
    private fun user(id: String) = AuthUser(id, null, "Synthetic", true, setOf("test"))
    private val auth = RoomVehicleRepositoryTest.MutableTestAuthRepository(user(a))
    private lateinit var db: DriveVerseDatabase
    private lateinit var files: VehicleDocumentFiles
    private lateinit var vehicles: RoomVehicleRepository
    private lateinit var m2: RoomVehicleM2Repository
    private lateinit var m3: RoomVehicleMaintenanceRepository
    private lateinit var history: RoomVehicleHistoryRepository
    private val fixtures = mutableListOf<Uri>()
    private val today = LocalDate.now()
    private val zone = ZoneId.systemDefault()
    private fun d(s: String) = BigDecimal(s)
    private fun request() = UUID.randomUUID().toString()
    private fun ok(r: M2Result<Unit>) = assertTrue("Expected success", r is M2Result.Ok)
    private fun failed(r: M2Result<Unit>) = assertTrue("Expected rejection", r is M2Result.Failed)
    private suspend fun vehicle(type: VehicleType = VehicleType.CAR, fuel: FuelType = FuelType.PETROL): String =
        (vehicles.createVehicle(VehicleDraft(type, "Synthetic", manufacturer = "Test", model = "Model",
            registrationNumber = "SYNTHETIC", fuelType = fuel, insuranceExpiryDate = today.plusDays(10),
            pucIssueDate = today.minusDays(10), pucExpiryDate = today.plusDays(5))) as VehicleResult.Success).value.vehicleId
    private suspend fun data(v: String) = requireNotNull(m2.observe(v).first { it != null })
    private suspend fun maintenance(v: String) = requireNotNull(m3.observe(v).first { it != null })
    private suspend fun stats(v: String, period: HistoryPeriod = HistoryPeriod.AllTime): VehicleStatistics {
        val source = (history.observe(v).first { it is VehicleHistoryAccess.Available } as VehicleHistoryAccess.Available).source
        return VehicleHistoryCalculator.calculate(source, period, zone, today)
    }
    private fun time(days: Long) = today.minusDays(days).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
    private fun fuel(days: Long, km: String?, quantity: String = "10", full: Boolean = true, type: FuelType = FuelType.PETROL,
        unit: FuelUnit = FuelUnit.LITRE, currency: String = "INR") =
        FuelDraft(time(days), type, unit, d(quantity), d("10.25"), currency, full, km?.let(::d), null, null)
    private fun service(category: ServiceCategory = ServiceCategory.GENERAL) = ServiceDraft(today.minusDays(3), category,
        "Synthetic service", null, d("300"), MoneyInput(d("12.50"), "INR"), today.plusDays(10), d("500"), null)
    private fun fixture(ext: String, bytes: ByteArray): Uri {
        val uri = Uri.parse("content://${instrumentation.context.packageName}.vehiclefixture/${request()}.$ext")
        fixtures += uri
        context.contentResolver.openOutputStream(uri, "w")!!.use { it.write(bytes) }
        return uri
    }
    private fun png(): ByteArray {
        val bitmap = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
        return ByteArrayOutputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out); bitmap.recycle(); out.toByteArray()
        }
    }
    @Before fun setup() {
        db = Room.inMemoryDatabaseBuilder(context, DriveVerseDatabase::class.java).build()
        files = VehicleDocumentFiles(context)
        vehicles = RoomVehicleRepository(auth, db.vehicleDao(), db.userAccountDao(), db, files)
        m2 = RoomVehicleM2Repository(auth, db, vehicles, files)
        m3 = RoomVehicleMaintenanceRepository(auth, db, vehicles)
        history = RoomVehicleHistoryRepository(auth, db)
    }
    @After fun cleanup() {
        files.deleteOwner(a); files.deleteOwner(b)
        fixtures.forEach { context.contentResolver.delete(it, null, null) }
        db.close()
    }

    @Test fun tst017DocumentLifecycle() = runBlocking {
        val v = vehicle()
        val uri = fixture("png", png())
        ok(m2.importDocument(v, uri.toString(), DocumentCategory.REGISTRATION))
        val doc = data(v).documents.single()
        assertTrue(m2.render(v, doc.id, 0) is M2Result.Ok)
        ok(m2.deleteDocument(v, doc.id))
        assertTrue(data(v).documents.isEmpty())
    }
    @Test fun tst018FuelLifecycle() = runBlocking {
        val v = vehicle()
        ok(m2.saveFuel(v, null, fuel(5, "100")))
        val id = data(v).fuel.single().id
        ok(m2.saveFuel(v, id, fuel(5, "110", "12")))
        assertEquals(d("12.000"), data(v).fuel.single().quantity)
        ok(m2.deleteFuel(v, id))
        assertTrue(data(v).fuel.isEmpty())
    }
    @Test fun tst019FullToFullAndRecompute() = runBlocking {
        val v = vehicle()
        ok(m2.saveFuel(v, null, fuel(5, "100", "40")))
        ok(m2.saveFuel(v, null, fuel(4, null, "10", false)))
        ok(m2.saveFuel(v, null, fuel(3, "700", "20")))
        assertEquals(d("20.0"), data(v).intervals.single().value)
        ok(m2.deleteFuel(v, data(v).fuel[1].id))
        assertEquals(d("30.0"), data(v).intervals.single().value)
    }
    @Test fun tst020CanonicalOdometerLifecycle() = runBlocking {
        val v = vehicle()
        ok(m2.saveReading(v, null, time(5), d("100")))
        ok(m2.saveReading(v, null, time(3), d("200")))
        val first = data(v).readings.first().id
        failed(m2.saveReading(v, first, time(5), d("201")))
        ok(m2.saveReading(v, first, time(5), d("110")))
        ok(m2.deleteReading(v, first))
        assertEquals(d("200.0"), data(v).vehicle.currentOdometerKm)
    }
    @Test fun tst194DocumentRejectionAndOwnership() = runBlocking {
        val v = vehicle()
        val good = fixture("png", png())
        val bad = fixture("png", ByteArray(20) { 1 })
        val large = fixture("png", ByteArray(10_000_001) { 1 })
        failed(m2.importDocument(v, bad.toString(), DocumentCategory.OTHER))
        failed(m2.importDocument(v, large.toString(), DocumentCategory.OTHER))
        ok(m2.importDocument(v, good.toString(), DocumentCategory.OTHER))
        val id = data(v).documents.single().id
        auth.switchTo(user(b))
        failed(m2.deleteDocument(v, id))
        assertTrue(m2.render(v, id, 0) is M2Result.Failed)
        auth.switchTo(user(a))
        assertTrue(m2.render(v, id, 0) is M2Result.Ok)
        // Active interruption is executed separately by VehicleImportInterruptionTest.
    }
    @Test fun tst195InvalidFuelAndDuplicate() = runBlocking {
        val v = vehicle()
        val draft = fuel(4, "100")
        listOf(draft.copy(quantity = d("0")), draft.copy(quantity = d("-1")),
            draft.copy(unit = FuelUnit.KILOGRAM), draft.copy(currency = "XYZ"),
            draft.copy(station = "x".repeat(101))).forEach { failed(m2.saveFuel(v, null, it)) }
        ok(m2.saveFuel(v, null, draft))
        failed(m2.saveFuel(v, null, draft))
        assertEquals(1, data(v).fuel.size)
    }
    @Test fun tst196FuelChangesAndCurrencySeparation() = runBlocking {
        val v = vehicle(fuel = FuelType.PETROL)
        ok(m2.saveFuel(v, null, fuel(5, "100")))
        ok(m2.saveFuel(v, null, fuel(4, "300", currency = "USD")))
        failed(m2.saveFuel(v, null, fuel(3, "400", type = FuelType.CNG, unit = FuelUnit.KILOGRAM)))
        assertEquals(setOf("INR", "USD"), stats(v).fuelSpend.keys)
        val id = data(v).fuel.last().id
        ok(m2.deleteFuel(v, id))
        assertTrue(stats(v).averages.isEmpty())
    }
    @Test fun tst197OdometerNeighborsAndDeletion() = runBlocking {
        val v = vehicle()
        ok(m2.saveReading(v, null, time(5), d("100")))
        ok(m2.saveReading(v, null, time(3), d("300")))
        failed(m2.saveReading(v, null, time(4), d("99")))
        failed(m2.saveReading(v, null, time(4), d("301")))
        ok(m2.saveReading(v, null, time(5), d("100")))
        assertEquals(2, data(v).readings.size)
        data(v).readings.forEach { ok(m2.deleteReading(v, it.id)) }
        assertNull(stats(v).distance)
    }
    @Test fun p05Doc001PickerContentAndIsolation() = runBlocking {
        val v = vehicle()
        val valid = fixture("png", png())
        val invalid = fixture("bad", byteArrayOf(1, 2, 3))
        failed(m2.importDocument(v, invalid.toString(), DocumentCategory.OTHER))
        ok(m2.importDocument(v, valid.toString(), DocumentCategory.OTHER))
        val doc = data(v).documents.single()
        auth.switchTo(user(b))
        assertTrue(m2.render(v, doc.id, 0) is M2Result.Failed)
        auth.switchTo(user(a))
        assertTrue(m2.render(v, doc.id, 0) is M2Result.Ok)
        ok(m2.deleteDocument(v, doc.id))
        assertTrue(data(v).documents.isEmpty())
        // The real picker and process interruption have separate device procedures.
    }

    @Test fun tst026And203StatisticsAndInvalidation() = runBlocking {
        val v = vehicle()
        ok(m2.saveFuel(v, null, fuel(5, "100")))
        ok(m2.saveFuel(v, null, fuel(4, "400", "20")))
        ok(m2.saveFuel(v, null, fuel(3, "900", "25", currency = "USD")))
        val period = HistoryPeriod.Range(today.minusDays(4), today)
        val first = stats(v, period)
        assertEquals(d("800.0"), first.distance)
        assertEquals(d("17.8"), first.averages.single().value)
        assertEquals(d("20.0"), first.best.single().value)
        assertEquals(setOf("INR", "USD"), first.fuelSpend.keys)
        val id = data(v).fuel.last().id
        ok(m2.deleteFuel(v, id))
        assertEquals(d("15.0"), stats(v, period).averages.single().value)
    }
    @Test fun completeOwnershipWorkflow() = runBlocking {
        val car = vehicle()
        val bike = vehicle(VehicleType.MOTORCYCLE)
        val uri = fixture("png", png())
        ok(m2.importDocument(car, uri.toString(), DocumentCategory.INSURANCE))
        ok(m2.saveReading(car, null, time(6), d("50")))
        ok(m2.saveFuel(car, null, fuel(5, "100")))
        ok(m2.saveFuel(car, null, fuel(4, "300")))
        ok(m3.saveService(car, null, request(), service()))
        ok(m3.saveService(car, null, request(), service(ServiceCategory.TYRES).copy(odometer = null)))
        ok(m3.saveExpense(car, null, request(), ExpenseDraft(today, MaintenanceCategory.PARTS, "Synthetic parts",
            MoneyInput(d("2.25"), "USD"), null, null)))
        val before = stats(car)
        assertEquals(d("20.0"), before.averages.single().value)
        assertEquals(2, before.maintenanceSpend.size)
        assertEquals(4, before.reminders.size)
        val last = data(car).fuel.last()
        ok(m2.saveFuel(car, last.id, fuel(4, "250")))
        assertEquals(d("15.0"), stats(car).averages.single().value)
        auth.switchTo(user(b))
        assertEquals(VehicleHistoryAccess.Unavailable, history.observe(car).first { it != VehicleHistoryAccess.Loading })
        val other = vehicle()
        failed(m2.deleteFuel(car, last.id))
        auth.switchTo(user(a))
        assertTrue(vehicles.deleteVehicle(car) is VehicleResult.Success)
        assertEquals(VehicleHistoryAccess.Unavailable, history.observe(car).first { it != VehicleHistoryAccess.Loading })
        assertEquals(bike, (history.observe(bike).first { it is VehicleHistoryAccess.Available } as VehicleHistoryAccess.Available).source.vehicle.vehicleId)
        auth.switchTo(user(b))
        assertEquals(other, (history.observe(other).first { it is VehicleHistoryAccess.Available } as VehicleHistoryAccess.Available).source.vehicle.vehicleId)
    }
}
