package com.driveverse.app

import android.content.Context
import android.net.Uri
import android.database.sqlite.SQLiteDatabase
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfDocument
import androidx.room.Room
import androidx.room.withTransaction
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.driveverse.app.core.data.vehicle.RoomVehicleM2Repository
import com.driveverse.app.core.data.vehicle.RoomVehicleRepository
import com.driveverse.app.core.data.vehicle.VehicleDocumentFiles
import com.driveverse.app.core.data.account.AccountDeletionCoordinator
import com.driveverse.app.core.data.account.AccountDeletionConfirmationJournal
import com.driveverse.app.core.data.account.AccountDeletionResult
import com.driveverse.app.core.data.notifications.*
import com.driveverse.app.core.domain.storage.*
import com.driveverse.app.core.domain.routing.CloudResult
import com.driveverse.app.core.database.DatabaseModule
import com.driveverse.app.core.database.DriveVerseDatabase
import com.driveverse.app.core.domain.auth.AuthUser
import com.driveverse.app.core.domain.vehicle.*
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import java.math.BigDecimal
import java.security.MessageDigest
import java.util.UUID
import java.util.zip.CRC32
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VehicleM2RepositoryTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context: Context = instrumentation.targetContext
    private val fixtureContext: Context = instrumentation.context
    private val uidA = "synthetic-m2-${UUID.randomUUID()}"
    private val uidB = "synthetic-m2-${UUID.randomUUID()}"
    private fun user(uid: String) = AuthUser(uid, null, "Test", true, setOf("test"))
    private val auth = RoomVehicleRepositoryTest.MutableTestAuthRepository(user(uidA))
    private lateinit var db: DriveVerseDatabase
    private lateinit var files: VehicleDocumentFiles
    private lateinit var vehicles: RoomVehicleRepository
    private lateinit var repo: RoomVehicleM2Repository
    private val fixtures = mutableListOf<Uri>()

    @Before fun setup() {
        db = Room.inMemoryDatabaseBuilder(context, DriveVerseDatabase::class.java).build()
        files = VehicleDocumentFiles(context)
        vehicles = RoomVehicleRepository(auth, db.vehicleDao(), db.userAccountDao(), db, files)
        repo = RoomVehicleM2Repository(auth, db, vehicles, files)
    }

    @After fun cleanup() {
        files.deleteOwner(uidA)
        files.deleteOwner(uidB)
        fixtures.forEach { context.contentResolver.delete(it, null, null) }
        db.close()
    }

    private fun ok(result: M2Result<Unit>) { assertTrue("Expected success, got $result", result is M2Result.Ok) }
    private fun failure(result: M2Result<Unit>, code: M2Error) { assertEquals(M2Result.Failed(code), result) }
    private suspend fun vehicle(fuel: FuelType = FuelType.PETROL): String =
        (vehicles.createVehicle(VehicleDraft(VehicleType.CAR, "Synthetic", fuelType = fuel)) as VehicleResult.Success).value.vehicleId
    private fun draft(time: Long, km: String?, quantity: String = "10", full: Boolean = true) =
        FuelDraft(time, FuelType.PETROL, FuelUnit.LITRE, BigDecimal(quantity), BigDecimal("100.25"), "INR",
            full, km?.let(::BigDecimal), null, null)
    private fun fixture(extension: String, bytes: ByteArray): String {
        val uri = Uri.parse("content://${fixtureContext.packageName}.vehiclefixture/${UUID.randomUUID()}.$extension")
        fixtures += uri
        context.contentResolver.openOutputStream(uri, "w")!!.use { it.write(bytes) }
        return uri.toString()
    }
    private fun image(format: Bitmap.CompressFormat): ByteArray {
        val bitmap = Bitmap.createBitmap(12, 12, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.BLUE)
        return ByteArrayOutputStream().use { out ->
            assertTrue(bitmap.compress(format, 90, out)); bitmap.recycle(); out.toByteArray()
        }
    }
    private fun pdf(): ByteArray {
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(100, 100, 1).create())
        doc.finishPage(page)
        return ByteArrayOutputStream().use { out -> doc.writeTo(out); doc.close(); out.toByteArray() }
    }

    @Test fun fuelHistoryLinksValidationAndAccountIsolation() = runBlocking {
        val id = vehicle()
        ok(repo.saveReading(id, null, 100, BigDecimal("10000")))
        ok(repo.saveFuel(id, null, draft(100, "10000")))
        ok(repo.saveFuel(id, null, draft(200, null, "10", false)))
        ok(repo.saveFuel(id, null, draft(300, "10600", "20")))
        var data = requireNotNull(repo.observe(id).first { it != null })
        assertEquals(2, data.readings.size)
        assertEquals(BigDecimal("20.0"), data.intervals.single().value)
        failure(repo.saveFuel(id, null, draft(300, "10600")), M2Error.DUPLICATE)
        failure(repo.deleteReading(id, data.readings.first().id), M2Error.LINKED)
        failure(repo.saveReading(id, data.readings.last().id, 300, BigDecimal("9000")), M2Error.LINKED)
        failure(repo.saveReading(id, null, 250, BigDecimal("9999")), M2Error.INVALID)
        val partial = data.fuel[1].id
        ok(repo.deleteFuel(id, partial))
        data = requireNotNull(repo.observe(id).first { it != null })
        assertEquals(BigDecimal("30.0"), data.intervals.single().value)
        val end = data.fuel.last().id
        failure(repo.saveFuel(id, end, draft(300, "9000", "20")), M2Error.INVALID)
        assertEquals(BigDecimal("10600.0"), requireNotNull(repo.observe(id).first { it != null }).fuel.last().odometer)
        ok(repo.saveFuel(id, end, draft(300, "10700", "20")))
        data = requireNotNull(repo.observe(id).first { it != null })
        assertEquals(BigDecimal("35.0"), data.intervals.single().value)
        val beforeRollback = db.vehicleM2Dao().fuel(uidA, id).size
        val rollback = runCatching {
            db.withTransaction {
                val row = com.driveverse.app.core.database.FuelLogEntity(
                    UUID.randomUUID().toString(), uidA, id, 400, "PETROL", "LITRE",
                    1000, 10025, "INR", true, null, null, null,
                )
                db.vehicleM2Dao().insertFuel(row)
                db.vehicleM2Dao().insertFuel(row.copy(
                    logId = UUID.randomUUID().toString(), refuelledAtMs = 500, readingId = UUID.randomUUID().toString(),
                ))
            }
        }
        assertTrue(rollback.isFailure)
        assertEquals(beforeRollback, db.vehicleM2Dao().fuel(uidA, id).size)
        auth.switchTo(user(uidB))
        assertNull(repo.observe(id).first())
        failure(repo.deleteFuel(id, end), M2Error.UNAVAILABLE)
        auth.switchTo(null)
        failure(repo.saveReading(id, null, 400, BigDecimal("11000")), M2Error.SIGN_IN)
        auth.switchTo(user(uidA))
        assertEquals(2, requireNotNull(repo.observe(id).first { it != null }).fuel.size)
        val electric = vehicle(FuelType.ELECTRIC)
        failure(repo.saveFuel(electric, null, draft(100, null)), M2Error.INVALID)
    }

    @Test fun documentsValidateRecoverAndDeleteOnlySelectedOwner() = runBlocking {
        val id = vehicle()
        val png = image(Bitmap.CompressFormat.PNG)
        val jpg = image(Bitmap.CompressFormat.JPEG)
        for ((ext, bytes) in listOf("png" to png, "jpg" to jpg, "pdf" to pdf())) {
            ok(repo.importDocument(id, fixture(ext, bytes), DocumentCategory.OTHER))
        }
        failure(repo.importDocument(id, fixture("bad", png), DocumentCategory.OTHER), M2Error.INVALID_DOCUMENT)
        failure(repo.importDocument(id, fixture("jpg", png), DocumentCategory.OTHER), M2Error.INVALID_DOCUMENT)
        failure(repo.importDocument(id, fixture("png", png.copyOf(png.size - 5)), DocumentCategory.OTHER), M2Error.INVALID_DOCUMENT)
        val boundary = paddedPng(png, 10_000_000)
        ok(repo.importDocument(id, fixture("png", boundary), DocumentCategory.PUC))
        failure(repo.importDocument(id, fixture("png", paddedPng(png, 10_000_001)), DocumentCategory.PUC), M2Error.INVALID_DOCUMENT)
        val docs = requireNotNull(repo.observe(id).first { it != null }).documents
        assertEquals(4, docs.size)
        assertThrows(IllegalArgumentException::class.java) { files.delete(uidA, id, "../../outside") }
        assertThrows(IllegalArgumentException::class.java) { files.deleteVehicle(uidA, "../outside") }
        val doc = docs.first()
        assertTrue(repo.render(id, doc.id, 0) is M2Result.Ok)
        val hash = MessageDigest.getInstance("SHA-256").digest(uidA.toByteArray()).joinToString("") { "%02x".format(it.toInt() and 255) }
        val dir = File(context.filesDir, "vehicle_documents/$hash/$id")
        val orphan = File(dir, "${UUID.randomUUID()}.tmp").apply { writeText("synthetic") }
        repo.observe(id).first { it != null }
        assertFalse(orphan.exists())
        db.vehicleM2Dao().documentState(uidA, id, doc.id, "DELETING")
        repo.observe(id).first { it != null }
        assertFalse(File(dir, "${doc.id}.bin").exists())
        assertEquals(3, db.vehicleM2Dao().ownerDocuments(uidA).size)
        auth.switchTo(user(uidB))
        failure(repo.deleteDocument(id, docs.last().id), M2Error.UNAVAILABLE)
        val other = vehicle()
        ok(repo.importDocument(other, fixture("png", png), DocumentCategory.OTHER))
        auth.switchTo(user(uidA))
        assertTrue(vehicles.deleteVehicle(id) is VehicleResult.Success)
        assertFalse(dir.exists())
        assertEquals(1, db.vehicleM2Dao().ownerDocuments(uidB).size)
        val otherDocument = db.vehicleM2Dao().ownerDocuments(uidB).single().documentId
        auth.switchTo(user(uidB))
        assertTrue(repo.render(other, otherDocument, 0) is M2Result.Ok)
        files.delete(uidB, other, otherDocument)
        assertEquals(M2Result.Failed(M2Error.MISSING_FILE), repo.render(other, otherDocument, 0))
        ok(repo.deleteDocument(other, otherDocument))
        assertTrue(db.vehicleM2Dao().ownerDocuments(uidB).isEmpty())
        files.deleteOwner(uidA)
        db.userAccountDao().deleteAccountData(uidA)
        assertNotNull(db.userAccountDao().getProfile(uidB))
    }

    private fun paddedPng(png: ByteArray, size: Int): ByteArray {
        val type = "npAD".toByteArray(Charsets.US_ASCII)
        val padding = ByteArray(size - png.size - 12)
        val crc = CRC32().apply { update(type); update(padding) }
        val out = ByteArrayOutputStream(size)
        DataOutputStream(out).use {
            it.write(png, 0, png.size - 12)
            it.writeInt(padding.size); it.write(type); it.write(padding); it.writeInt(crc.value.toInt())
            it.write(png, png.size - 12, 12)
        }
        return out.toByteArray()
    }

    @Test fun immediateMigrationPreservesInitialAndAccountRows() = runBlocking {
        val name = "synthetic-m2-${UUID.randomUUID()}.db"
        var disk = Room.databaseBuilder(context, DriveVerseDatabase::class.java, name).build()
        try {
            val vehicleRepo = RoomVehicleRepository(auth, disk.vehicleDao(), disk.userAccountDao(), disk, files)
            val id = (vehicleRepo.createVehicle(VehicleDraft(VehicleType.CAR, "Legacy", initialOdometerKm = BigDecimal("123.4"))) as VehicleResult.Success).value.vehicleId
            disk.close()
            SQLiteDatabase.openDatabase(context.getDatabasePath(name).path, null, SQLiteDatabase.OPEN_READWRITE).use { legacy ->
                legacy.execSQL("DROP TABLE fuel_logs")
                legacy.execSQL("DROP TABLE vehicle_documents")
                legacy.execSQL("DROP TABLE vehicle_deletion_jobs")
                legacy.execSQL("CREATE TABLE old_readings (reading_id TEXT NOT NULL PRIMARY KEY, owner_uid TEXT NOT NULL, vehicle_id TEXT NOT NULL, reading_tenths_km INTEGER NOT NULL, recorded_at_ms INTEGER NOT NULL, source TEXT NOT NULL CHECK(source IN ('INITIAL')), FOREIGN KEY(owner_uid,vehicle_id) REFERENCES vehicles(owner_uid,vehicle_id) ON DELETE CASCADE)")
                legacy.execSQL("INSERT INTO old_readings SELECT * FROM odometer_readings")
                legacy.execSQL("DROP TABLE odometer_readings")
                legacy.execSQL("ALTER TABLE old_readings RENAME TO odometer_readings")
                legacy.execSQL("CREATE INDEX index_odometer_readings_owner_uid_vehicle_id_recorded_at_ms ON odometer_readings(owner_uid,vehicle_id,recorded_at_ms)")
                legacy.execSQL("CREATE UNIQUE INDEX index_odometer_readings_owner_uid_vehicle_id_source ON odometer_readings(owner_uid,vehicle_id,source)")
                legacy.version = 3
            }
            disk = Room.databaseBuilder(context, DriveVerseDatabase::class.java, name).addMigrations(DatabaseModule.MIGRATION_3_4).build()
            val reading = disk.vehicleDao().odometerReadings(uidA, id).single()
            assertEquals(1234L, reading.readingTenthsKm)
            assertEquals("INITIAL", reading.source)
            assertNotNull(disk.userAccountDao().getProfile(uidA))
            assertTrue(disk.vehicleM2Dao().fuel(uidA, id).isEmpty())
        } finally {
            disk.close()
            context.deleteDatabase(name)
        }
    }

    @Test fun pendingVehicleDeletionResumesForItsOwnerOnly() = runBlocking {
        val first = vehicle()
        val second = vehicle()
        ok(repo.importDocument(first, fixture("png", image(Bitmap.CompressFormat.PNG)), DocumentCategory.OTHER))
        ok(repo.importDocument(second, fixture("png", image(Bitmap.CompressFormat.PNG)), DocumentCategory.OTHER))
        db.vehicleM2Dao().markVehicleDeleting(com.driveverse.app.core.database.VehicleDeletionJobEntity(uidA, first))
        auth.switchTo(user(uidB))
        vehicles.garage.first { it !is VehicleGarageState.Loading }
        assertEquals(1, db.vehicleM2Dao().vehicleDeletionJobs(uidA).size)
        auth.switchTo(user(uidA))
        val garage = vehicles.garage.first { it is VehicleGarageState.SignedIn } as VehicleGarageState.SignedIn
        assertEquals(listOf(second), garage.vehicles.map { it.vehicleId })
        assertTrue(db.vehicleM2Dao().vehicleDeletionJobs(uidA).isEmpty())
        assertEquals(1, db.vehicleM2Dao().ownerDocuments(uidA).size)
    }

    @Test fun confirmedDisposableAccountDeletionCleansOnlyItsFilesAndRows() = runBlocking {
        val a = vehicle()
        ok(repo.importDocument(a, fixture("png", image(Bitmap.CompressFormat.PNG)), DocumentCategory.OTHER))
        auth.switchTo(user(uidB))
        val b = vehicle()
        ok(repo.importDocument(b, fixture("png", image(Bitmap.CompressFormat.PNG)), DocumentCategory.OTHER))
        val bDocument = db.vehicleM2Dao().ownerDocuments(uidB).single().documentId
        auth.switchTo(user(uidA))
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
        val coordinator = AccountDeletionCoordinator(auth, db.userAccountDao(), cloud, tokens, journal, context, files)
        assertEquals(AccountDeletionResult.Deleted, coordinator.deleteCurrentAccount())
        assertNull(db.userAccountDao().getProfile(uidA))
        assertTrue(db.vehicleM2Dao().ownerDocuments(uidA).isEmpty())
        assertNotNull(db.userAccountDao().getProfile(uidB))
        auth.switchTo(user(uidB))
        assertTrue(repo.render(b, bDocument, 0) is M2Result.Ok)
    }

    @Test fun documentsFuelAndReadingsSurviveDatabaseReopen() = runBlocking {
        val name = "synthetic-m2-reopen-${UUID.randomUUID()}.db"
        var disk = Room.databaseBuilder(context, DriveVerseDatabase::class.java, name).build()
        try {
            var vehicleRepo = RoomVehicleRepository(auth, disk.vehicleDao(), disk.userAccountDao(), disk, files)
            var m2 = RoomVehicleM2Repository(auth, disk, vehicleRepo, files)
            val id = (vehicleRepo.createVehicle(VehicleDraft(VehicleType.CAR, "Reopen", fuelType = FuelType.PETROL)) as VehicleResult.Success).value.vehicleId
            ok(m2.importDocument(id, fixture("png", image(Bitmap.CompressFormat.PNG)), DocumentCategory.OTHER))
            ok(m2.saveFuel(id, null, draft(100, "1000")))
            val document = requireNotNull(m2.observe(id).first { it != null }).documents.single().id
            disk.close()
            disk = Room.databaseBuilder(context, DriveVerseDatabase::class.java, name).build()
            vehicleRepo = RoomVehicleRepository(auth, disk.vehicleDao(), disk.userAccountDao(), disk, files)
            m2 = RoomVehicleM2Repository(auth, disk, vehicleRepo, files)
            val data = requireNotNull(m2.observe(id).first { it != null })
            assertEquals(1, data.fuel.size)
            assertEquals(BigDecimal("1000.0"), data.readings.single().km)
            assertTrue(m2.render(id, document, 0) is M2Result.Ok)
        } finally {
            disk.close()
            context.deleteDatabase(name)
        }
    }
}
