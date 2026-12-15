package com.driveverse.app

import android.graphics.Bitmap
import android.net.Uri
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.driveverse.app.core.data.vehicle.RoomVehicleM2Repository
import com.driveverse.app.core.data.vehicle.RoomVehicleRepository
import com.driveverse.app.core.data.vehicle.VehicleDocumentFiles
import com.driveverse.app.core.database.DriveVerseDatabase
import com.driveverse.app.core.domain.auth.AuthUser
import com.driveverse.app.core.domain.vehicle.*
import java.io.ByteArrayOutputStream
import java.util.Random
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test

/** Run the two methods in separate processes, stopping only the isolated package during the first. */
class VehicleImportInterruptionTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val prefs = context.getSharedPreferences("m4-import-verification", 0)
    private val uidA = "m4-synthetic-import-a"
    private val uidB = "m4-synthetic-import-b"
    private fun user(uid: String) = AuthUser(uid, null, "Synthetic", true, setOf("test"))
    private fun guard() = assumeTrue("Requires the isolated M4 package", context.packageName == "com.driveverse.app.m4verify")
    private fun database() = Room.databaseBuilder(context, DriveVerseDatabase::class.java, "m4-import-verification.db").build()
    private fun ok(result: M2Result<Unit>) = assertTrue("Import failed", result is M2Result.Ok)

    @Test fun startActiveImport() = runBlocking {
        guard()
        val db = database()
        val files = VehicleDocumentFiles(context)
        val auth = RoomVehicleRepositoryTest.MutableTestAuthRepository(user(uidA))
        val vehicles = RoomVehicleRepository(auth, db.vehicleDao(), db.userAccountDao(), db, files)
        val repo = RoomVehicleM2Repository(auth, db, vehicles, files)
        fun fixture(): Uri {
            val name = "${UUID.randomUUID()}.png"
            return Uri.parse("content://${instrumentation.context.packageName}.vehiclefixture/$name")
        }
        val uri = fixture()
        val pixels = IntArray(256 * 256) { RandomHolder.random.nextInt() or (0xff shl 24) }
        val bitmap = Bitmap.createBitmap(pixels, 256, 256, Bitmap.Config.ARGB_8888)
        val bytes = ByteArrayOutputStream().use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out); out.toByteArray() }
        bitmap.recycle()
        assertTrue(bytes.size > 32768)
        context.contentResolver.openOutputStream(uri, "w")!!.use { it.write(bytes) }
        suspend fun vehicle() = (vehicles.createVehicle(VehicleDraft(VehicleType.CAR, "Synthetic import")) as VehicleResult.Success).value.vehicleId
        val a = vehicle()
        ok(repo.importDocument(a, uri.toString(), DocumentCategory.OTHER))
        val aDoc = requireNotNull(repo.observe(a).first { it != null }).documents.single().id
        auth.switchTo(user(uidB))
        val b = vehicle()
        ok(repo.importDocument(b, uri.toString(), DocumentCategory.OTHER))
        val bDoc = requireNotNull(repo.observe(b).first { it != null }).documents.single().id
        auth.switchTo(user(uidA))
        assertTrue(prefs.edit().putString("a", a).putString("aDoc", aDoc).putString("b", b)
            .putString("bDoc", bDoc).putString("fixture", uri.toString()).commit())
        // The provider pauses after writing 32 KiB. The host stops this package while its .tmp is nonempty.
        ok(repo.importDocument(a, uri.buildUpon().appendQueryParameter("slow", "1").build().toString(), DocumentCategory.OTHER))
        fail("The host must interrupt the active copy before the provider resumes")
    }

    @Test fun verifyAfterInterruption() = runBlocking {
        guard()
        val a = requireNotNull(prefs.getString("a", null))
        val b = requireNotNull(prefs.getString("b", null))
        val aDoc = requireNotNull(prefs.getString("aDoc", null))
        val bDoc = requireNotNull(prefs.getString("bDoc", null))
        val uri = requireNotNull(prefs.getString("fixture", null))
        val temporary = context.filesDir.resolve("vehicle_documents").walkTopDown().filter { it.name.endsWith(".tmp") }.toList()
        assertTrue("No active partial file found after process stop", temporary.any { it.length() > 0 })
        val db = database()
        val files = VehicleDocumentFiles(context)
        val auth = RoomVehicleRepositoryTest.MutableTestAuthRepository(user(uidA))
        val vehicles = RoomVehicleRepository(auth, db.vehicleDao(), db.userAccountDao(), db, files)
        val repo = RoomVehicleM2Repository(auth, db, vehicles, files)
        val restored = requireNotNull(repo.observe(a).first { it != null })
        assertEquals(listOf(aDoc), restored.documents.map { it.id })
        assertTrue(temporary.none { it.exists() })
        assertTrue(repo.render(a, aDoc, 0) is M2Result.Ok)
        assertNull(repo.observe(b).first { it == null })
        ok(repo.importDocument(a, uri, DocumentCategory.OTHER))
        assertEquals(2, requireNotNull(repo.observe(a).first { it != null }).documents.size)
        auth.switchTo(user(uidB))
        assertEquals(listOf(bDoc), requireNotNull(repo.observe(b).first { it != null }).documents.map { it.id })
        assertTrue(repo.render(b, bDoc, 0) is M2Result.Ok)
        db.close()
        files.deleteOwner(uidA)
        files.deleteOwner(uidB)
        context.deleteDatabase("m4-import-verification.db")
        context.contentResolver.delete(Uri.parse(uri), null, null)
        prefs.edit().clear().commit()
        Unit
    }

    private object RandomHolder { val random = Random(42) }
}
