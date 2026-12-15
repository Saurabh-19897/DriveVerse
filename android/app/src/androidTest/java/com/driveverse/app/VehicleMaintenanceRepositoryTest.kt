package com.driveverse.app

import android.content.Context
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.driveverse.app.core.data.vehicle.*
import com.driveverse.app.core.data.account.*
import com.driveverse.app.core.data.notifications.*
import com.driveverse.app.core.database.*
import com.driveverse.app.core.domain.auth.AuthUser
import com.driveverse.app.core.domain.routing.CloudResult
import com.driveverse.app.core.domain.storage.*
import java.io.File
import com.driveverse.app.core.domain.vehicle.*
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VehicleMaintenanceRepositoryTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val a = "synthetic-maintenance-${UUID.randomUUID()}"
    private val b = "synthetic-maintenance-${UUID.randomUUID()}"
    private fun user(uid: String) = AuthUser(uid, null, "Test", true, setOf("test"))
    private val auth = RoomVehicleRepositoryTest.MutableTestAuthRepository(user(a))
    private lateinit var db: DriveVerseDatabase
    private lateinit var vehicles: RoomVehicleRepository
    private lateinit var m2: RoomVehicleM2Repository
    private lateinit var repo: RoomVehicleMaintenanceRepository
    private val today = LocalDate.now()
    private fun request() = UUID.randomUUID().toString()
    private fun money(value: String = "12.50", currency: String = "INR") = MoneyInput(BigDecimal(value), currency)
    private fun service(category: ServiceCategory = ServiceCategory.ENGINE_OIL) = ServiceDraft(today.minusDays(2), category,
        "Service", "Centre", BigDecimal("100.0"), money(), today.plusDays(20), BigDecimal("200.0"), "Notes")
    private fun ok(result: M2Result<Unit>) { assertTrue("Expected success, got $result", result is M2Result.Ok) }
    private suspend fun vehicle() = (vehicles.createVehicle(VehicleDraft(VehicleType.CAR, "Synthetic", fuelType = FuelType.PETROL,
        insuranceExpiryDate = today.plusDays(30), pucExpiryDate = today.plusDays(7))) as VehicleResult.Success).value.vehicleId
    private suspend fun data(id: String) = requireNotNull(repo.observe(id).first { it != null })

    @Before fun setup() {
        db = Room.inMemoryDatabaseBuilder(context, DriveVerseDatabase::class.java).build()
        val files = VehicleDocumentFiles(context)
        vehicles = RoomVehicleRepository(auth, db.vehicleDao(), db.userAccountDao(), db, files)
        m2 = RoomVehicleM2Repository(auth, db, vehicles, files)
        repo = RoomVehicleMaintenanceRepository(auth, db, vehicles)
    }
    @After fun close() { db.close() }

    @Test fun serviceExpenseCrudIsAtomicAndRetriesDoNotDuplicate() = runBlocking {
        val v = vehicle(); val request = request()
        ok(repo.saveService(v, null, request, service()))
        ok(repo.saveService(v, null, request, service()))
        var data = data(v)
        val s = data.services.single(); val e = data.expenses.single()
        assertEquals(s.id, e.draft.serviceId)
        assertEquals(1250L, e.minor)
        ok(repo.saveExpense(v, e.id, request(), e.draft.copy(money = money("20.00"))))
        assertEquals(money("20.00"), data(v).services.single().draft.cost)
        ok(repo.saveService(v, s.id, request(), s.draft.copy(cost = money("30.00"))))
        assertEquals(3000L, data(v).expenses.single().minor)
        ok(repo.deleteExpense(v, e.id))
        assertNull(data(v).services.single().draft.cost)
        ok(repo.saveService(v, s.id, request(), s.draft.copy(cost = money("40.00"))))
        ok(repo.deleteService(v, s.id))
        data = data(v)
        assertTrue(data.services.isEmpty()); assertNull(data.expenses.single().draft.serviceId)
        assertEquals(4000L, data.expenses.single().minor)
    }

    @Test fun independentSchedulesAndHistoricalCorrectionsFollowCanonicalReadings() = runBlocking {
        val v = vehicle()
        ok(repo.saveService(v, null, request(), service()))
        ok(repo.saveService(v, null, request(), service(ServiceCategory.TYRES).copy(odometer = null)))
        var d = data(v)
        val oil = d.reminders.first { it.category == ServiceCategory.ENGINE_OIL }
        val tyre = d.reminders.first { it.category == ServiceCategory.TYRES }
        ok(repo.finishReminder(v, oil.id, false))
        assertEquals(ReminderStatus.ACTIVE, data(v).reminders.first { it.id == tyre.id }.status)
        ok(repo.modifyReminder(v, tyre.id, null, BigDecimal("250.0")))
        val now = System.currentTimeMillis()
        ok(m2.saveReading(v, null, now - 1000, BigDecimal("240.0")))
        ok(m2.saveReading(v, null, now, BigDecimal("260.0")))
        d = data(v)
        assertEquals(ReminderState.OVERDUE, MaintenanceRules.state(null, BigDecimal("250"), d.currentOdometer, today))
        assertTrue(m2.saveReading(v, null, now + 1, BigDecimal("1")) is M2Result.Failed)
        ok(m2.deleteReading(v, db.vehicleDao().odometerReadings(a, v).last().readingId))
        assertEquals(ReminderState.UPCOMING, MaintenanceRules.state(null, BigDecimal("250"), data(v).currentOdometer, today))
        ok(repo.finishReminder(v, tyre.id, true))
        assertEquals(ReminderStatus.CANCELLED, data(v).reminders.first { it.id == tyre.id }.status)
    }

    @Test fun fuelAndServiceShareReadingAndReleaseWithoutDeletingOtherSource() = runBlocking {
        val v = vehicle()
        ok(repo.saveService(v, null, request(), service()))
        val reading = db.vehicleDao().odometerReadings(a, v).single()
        val fuel = FuelDraft(reading.recordedAtMs, FuelType.PETROL, FuelUnit.LITRE, BigDecimal("1"), BigDecimal("2"), "INR", true, BigDecimal("100"), null, null)
        ok(m2.saveFuel(v, null, fuel))
        val fuelId = db.vehicleM2Dao().fuel(a, v).single().logId
        ok(repo.deleteService(v, data(v).services.single().id))
        assertEquals("FUEL", db.vehicleDao().odometerReadings(a, v).single().source)
        ok(m2.deleteFuel(v, fuelId))
        assertTrue(db.vehicleDao().odometerReadings(a, v).isEmpty())
    }

    @Test fun fuelChangesReevaluateOdometerScheduleAndLinkedReadingCannotBeEditedDirectly() = runBlocking {
        val v = vehicle()
        ok(repo.saveService(v, null, request(), service()))
        val linked = db.vehicleDao().odometerReadings(a, v).single()
        assertEquals(M2Result.Failed(M2Error.LINKED), m2.deleteReading(v, linked.readingId))
        val t = System.currentTimeMillis() - 1000
        val fuel = FuelDraft(t, FuelType.PETROL, FuelUnit.LITRE, BigDecimal("1"), BigDecimal("2"), "INR", true, BigDecimal("210"), null, null)
        ok(m2.saveFuel(v, null, fuel))
        val id = db.vehicleM2Dao().fuel(a, v).single().logId
        assertEquals(BigDecimal("210.0"), data(v).currentOdometer)
        ok(m2.saveFuel(v, id, fuel.copy(odometer = BigDecimal("190"))))
        assertEquals(BigDecimal("190.0"), data(v).currentOdometer)
        ok(m2.deleteFuel(v, id))
        assertEquals(BigDecimal("100.0"), data(v).currentOdometer)
    }

    @Test fun expiryChangesAndRemovalInvalidateRevisions() = runBlocking {
        val v = vehicle()
        val original = data(v).reminders.associateBy { it.kind }
        assertEquals(setOf(ReminderKind.INSURANCE, ReminderKind.PUC), original.keys)
        val draft = VehicleDraft(VehicleType.CAR, "Synthetic", fuelType = FuelType.PETROL, insuranceExpiryDate = today.plusDays(5))
        assertTrue(vehicles.updateVehicle(v, draft) is VehicleResult.Success)
        val changed = data(v).reminders.associateBy { it.kind }
        assertTrue(changed.getValue(ReminderKind.INSURANCE).revision > original.getValue(ReminderKind.INSURANCE).revision)
        assertEquals(ReminderStatus.CANCELLED, changed.getValue(ReminderKind.PUC).status)
        assertTrue(vehicles.updateVehicle(v, draft.copy(insuranceExpiryDate = null)) is VehicleResult.Success)
        assertTrue(data(v).reminders.none { it.status == ReminderStatus.ACTIVE })
    }

    @Test fun ownerSwitchAndVehicleDeletionPreserveOtherAccounts() = runBlocking {
        val va = vehicle(); ok(repo.saveService(va, null, request(), service()))
        auth.switchTo(user(b)); val vb = vehicle(); ok(repo.saveService(vb, null, request(), service()))
        assertNull(repo.observe(va).first())
        assertTrue(repo.saveService(va, null, request(), service()) is M2Result.Failed)
        assertTrue(repo.deleteService(va, data(vb).services.single().id) is M2Result.Failed)
        auth.switchTo(user(a)); assertTrue(vehicles.deleteVehicle(va) is VehicleResult.Success)
        assertTrue(db.vehicleMaintenanceDao().services(a, va).isEmpty())
        assertTrue(db.vehicleMaintenanceDao().expenses(a, va).isEmpty())
        assertTrue(db.vehicleMaintenanceDao().reminders(a, va).isEmpty())
        auth.switchTo(user(b)); assertEquals(1, data(vb).services.size)
        db.userAccountDao().deleteAccountData(a)
        assertEquals(1, data(vb).expenses.size)
    }

    @Test fun failedExpenseInsertRollsBackServiceReadingAndSchedule() = runBlocking {
        val v = vehicle()
        db.openHelper.writableDatabase.execSQL("CREATE TRIGGER fail_expense BEFORE INSERT ON maintenance_expenses BEGIN SELECT RAISE(ABORT, 'test'); END")
        assertTrue(repo.saveService(v, null, request(), service()) is M2Result.Failed)
        val d = data(v)
        assertTrue(d.services.isEmpty()); assertTrue(d.expenses.isEmpty()); assertNull(d.currentOdometer)
        assertTrue(d.reminders.none { it.kind == ReminderKind.SERVICE })
    }

    @Test fun expensesGroupByCurrencyAndRejectDuplicateServiceLinks() = runBlocking {
        val v = vehicle(); ok(repo.saveService(v, null, request(), service()))
        val serviceId = data(v).services.single().id
        val draft = ExpenseDraft(today, MaintenanceCategory.PARTS, "Parts", money("10", "JPY"), serviceId, null)
        assertEquals(M2Result.Failed(M2Error.DUPLICATE), repo.saveExpense(v, null, request(), draft))
        ok(repo.saveExpense(v, null, request(), draft.copy(serviceId = null)))
        assertEquals(setOf("INR", "JPY"), data(v).expenses.map { it.draft.money.currency }.toSet())
    }

    @Test fun deliveriesAreUniqueAndEditsInvalidateTheOldRevision() = runBlocking {
        val v = vehicle(); ok(repo.saveService(v, null, request(), service()))
        val r = data(v).reminders.first { it.kind == ReminderKind.SERVICE }
        val dao = db.vehicleMaintenanceDao()
        val delivery = ReminderDeliveryEntity(a, v, r.id, r.revision, "D7", 123)
        assertTrue(dao.insertDelivery(delivery) != -1L)
        assertEquals(-1L, dao.insertDelivery(delivery))
        ok(repo.modifyReminder(v, r.id, today.plusDays(30), null))
        val changed = data(v).reminders.first { it.id == r.id }
        assertTrue(changed.revision > r.revision)
        assertTrue(dao.deliveries(a, v, r.id, r.revision).isEmpty())
        ok(repo.finishReminder(v, r.id, true))
        assertEquals(ReminderStatus.CANCELLED, data(v).reminders.first { it.id == r.id }.status)
    }

    @Test fun confirmedDisposableAccountDeletionCascadesOnlyItsMaintenanceData() = runBlocking {
        val va = vehicle(); ok(repo.saveService(va, null, request(), service()))
        auth.switchTo(user(b)); val vb = vehicle(); ok(repo.saveService(vb, null, request(), service()))
        auth.switchTo(user(a))
        val journal = object : AccountDeletionConfirmationJournal {
            private val confirmed = mutableSetOf<String>()
            override suspend fun recordConfirmedDeletion(ownerUid: String) = confirmed.add(ownerUid)
            override suspend fun hasConfirmedDeletion(ownerUid: String) = ownerUid in confirmed
            override suspend fun clearConfirmedDeletion(ownerUid: String) = confirmed.remove(ownerUid)
        }
        val cloud = object : CloudStorageRepository {
            override suspend fun upload(file: File, mimeType: String, kind: PrivateStorageKind): CloudResult<PrivateAssetReference> = error("Unused")
            override suspend fun downloadGrant(asset: PrivateAssetReference): CloudResult<PrivateAssetDownloadGrant> = error("Unused")
            override suspend fun delete(asset: PrivateAssetReference): CloudResult<Unit> = error("Unused")
        }
        val tokens = object : DeviceTokenRepository {
            override suspend fun refreshCurrentDeviceToken() = DeviceTokenRegistrationResult.CLOUD_UNAVAILABLE
            override suspend fun registerRefreshedToken(token: String) = DeviceTokenRegistrationResult.CLOUD_UNAVAILABLE
            override suspend fun unregisterCurrentDeviceToken() = DeviceTokenCleanupResult.NOT_APPLICABLE
        }
        val coordinator = AccountDeletionCoordinator(auth, db.userAccountDao(), cloud, tokens, journal, context, VehicleDocumentFiles(context))
        assertEquals(AccountDeletionResult.Deleted, coordinator.deleteCurrentAccount())
        assertTrue(db.vehicleMaintenanceDao().services(a, va).isEmpty())
        assertTrue(db.vehicleMaintenanceDao().expenses(a, va).isEmpty())
        assertTrue(db.vehicleMaintenanceDao().reminders(a, va).isEmpty())
        auth.switchTo(user(b)); assertEquals(1, data(vb).services.size)
    }

    @Test fun populatedVersionFourMigratesWithFuelDocumentAndExpiryIntact() = runBlocking {
        val name = "synthetic-migration-${UUID.randomUUID()}.db"
        LegacyDatabaseFixture.create(context, name, 4) { legacy ->
            legacy.execSQL("INSERT INTO user_profiles VALUES ('owner', 'Test', NULL, 10, 10)")
            legacy.execSQL("INSERT INTO vehicles(vehicle_id,owner_uid,vehicle_type,nickname,insurance_expiry_date,created_at_ms,updated_at_ms) VALUES ('vehicle','owner','CAR','Test','2030-01-01',10,10)")
            legacy.execSQL("INSERT INTO odometer_readings VALUES ('reading','owner','vehicle',1234,100,'FUEL')")
            legacy.execSQL("INSERT INTO fuel_logs VALUES ('fuel','owner','vehicle',100,'PETROL','LITRE',1000,100,'INR',1,'reading',NULL,NULL)")
            legacy.execSQL("INSERT INTO vehicle_documents VALUES ('doc','owner','vehicle','OTHER','Test','application/pdf',10,'READY',100)")
        }
        val disk = Room.databaseBuilder(context, DriveVerseDatabase::class.java, name).addMigrations(MIGRATION_4_5).build()
        try {
            assertEquals(1234L, disk.vehicleDao().odometerReadings("owner", "vehicle").single().readingTenthsKm)
            assertEquals("reading", disk.vehicleM2Dao().fuel("owner", "vehicle").single().readingId)
            assertEquals(1, disk.vehicleM2Dao().ownerDocuments("owner").size)
            assertEquals("INSURANCE", disk.vehicleMaintenanceDao().reminders("owner", "vehicle").single().kind)
            disk.openHelper.writableDatabase.query("PRAGMA foreign_key_check").use { assertEquals(0, it.count) }
        } finally { disk.close(); context.deleteDatabase(name) }
    }
}
