package com.driveverse.app

import android.app.NotificationManager
import android.app.job.JobScheduler
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.driveverse.app.core.common.CloudConfigurationProvider
import com.driveverse.app.core.data.account.*
import com.driveverse.app.core.data.auth.*
import com.driveverse.app.core.data.notifications.FirebaseDeviceTokenRepository
import com.driveverse.app.core.data.storage.SupabaseCloudStorageRepository
import com.driveverse.app.core.data.vehicle.*
import com.driveverse.app.core.database.DatabaseModule
import com.driveverse.app.core.domain.auth.*
import com.driveverse.app.core.domain.vehicle.*
import com.driveverse.app.core.integration.firebase.FirebaseRealtimeDatabaseDataSource
import com.driveverse.app.core.integration.notifications.LocalVehicleNotifications
import com.driveverse.app.core.integration.notifications.AndroidNotificationPreferences
import com.driveverse.app.core.integration.notifications.NotificationCategory
import com.driveverse.app.core.integration.notifications.VehicleReminderCoordinator
import com.driveverse.app.core.integration.supabase.EdgeFunctionClient
import com.google.firebase.FirebaseApp
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.math.BigDecimal
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.delay
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * Run in order on a disposable emulator-only application package.
 * Each method runs in a separate instrumentation process. Credentials exist only in
 * that package's private preferences and are removed during package cleanup.
 */
class IntegratedVehicleAcceptanceTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val prefs get() = context.getSharedPreferences("integrated_acceptance", Context.MODE_PRIVATE)
    private val config by lazy { CloudConfigurationProvider() }
    private val firebaseApp by lazy { FirebaseApp.getInstance("driveverse-emulator") }
    private val firebase by lazy { com.google.firebase.auth.FirebaseAuth.getInstance(firebaseApp) }
    private val tokens by lazy {
        FirebaseDeviceTokenRepository(firebase, FirebaseRealtimeDatabaseDataSource(null, firebase),
            com.driveverse.app.core.integration.notifications.AndroidNotificationPreferences(db.userAccountDao()), context)
    }
    private val auth by lazy {
        val edge = EdgeFunctionClient(config)
        FirebaseAuthRepository(firebase, CredentialManagerGoogleIdTokenSource(context, AndroidGoogleCredentialProvider(context)),
            SupabaseRoleClaimProvisioner(config, edge), tokens)
    }
    private val db by lazy { DatabaseModule.provideDatabase(context) }
    private val files by lazy { VehicleDocumentFiles(context) }
    private val notices by lazy { LocalVehicleNotifications(context) }
    private val vehicles by lazy { RoomVehicleRepository(auth, db.vehicleDao(), db.userAccountDao(), db, files, notices) }
    private val m2 by lazy { RoomVehicleM2Repository(auth, db, vehicles, files) }
    private val m3 by lazy { RoomVehicleMaintenanceRepository(auth, db, vehicles) }
    private val history by lazy { RoomVehicleHistoryRepository(auth, db) }
    private val journal by lazy { SharedPreferencesAccountDeletionConfirmationJournal(context) }
    private val reminders by lazy { VehicleReminderCoordinator(context, auth, db, AndroidNotificationPreferences(db.userAccountDao()), notices) }
    private fun ownerFiles(label: String): java.io.File {
        val hash = java.security.MessageDigest.getInstance("SHA-256").digest(uid(label).toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it.toInt() and 255) }
        return java.io.File(context.filesDir, "vehicle_documents/" + hash)
    }
    private fun ownerRowCount(label: String): Int {
        val tables = listOf("user_profiles", "notification_preferences", "privacy_preferences", "emergency_contacts",
            "vehicles", "vehicle_deletion_jobs", "vehicle_documents", "fuel_logs", "odometer_readings", "service_records",
            "maintenance_expenses", "vehicle_reminders", "reminder_deliveries")
        val sql = db.openHelper.writableDatabase
        return tables.sumOf { table ->
            sql.query("SELECT COUNT(*) FROM $table WHERE owner_uid = ?", arrayOf<Any>(uid(label))).use { cursor ->
                check(cursor.moveToFirst())
                cursor.getInt(0)
            }
        }
    }
    private fun coordinator(receipt: AccountDeletionConfirmationJournal = journal) = AccountDeletionCoordinator(
        auth, db.userAccountDao(), SupabaseCloudStorageRepository(auth, EdgeFunctionClient(config)),
        tokens, receipt, context, files, notices)
    private fun guard() {
        assumeTrue("Requires isolated demo emulator build", context.packageName == "com.driveverse.app.m4verify")
        check(BuildConfig.FIREBASE_USE_EMULATORS && BuildConfig.FIREBASE_PROJECT_ID == "demo-driveverse")
        check(BuildConfig.FIREBASE_AUTH_EMULATOR_HOST == "127.0.0.1" && BuildConfig.FIREBASE_AUTH_EMULATOR_PORT == 9099)
        check(!BuildConfig.SUPABASE_CONFIGURED && !BuildConfig.CRASHLYTICS_ENABLED)
    }
    private fun secret(key: String) = requireNotNull(prefs.getString(key, null))
    private fun uid(label: String) = secret(label + "Uid")
    private suspend fun signIn(label: String) {
        val result = auth.signInWithEmail(secret(label + "Email"), secret(label + "Password"))
        assertTrue("Firebase sign-in succeeded", result is AuthResult.Success)
        assertTrue("Authenticated UID matches", auth.currentUser()?.uid == uid(label))
    }
    private suspend fun signOut() {
        assertTrue("Firebase sign-out succeeded", auth.signOut() is AuthResult.Success)
        assertTrue("Session cleared", auth.currentUser() == null)
    }
    private fun verifyEmail(email: String) {
        fun request(url: String): String {
            val connection = URL(url).openConnection() as HttpURLConnection
            connection.connectTimeout = 10000
            connection.readTimeout = 10000
            return try {
                check(connection.responseCode == 200)
                connection.inputStream.bufferedReader().use { it.readText() }
            } finally { connection.disconnect() }
        }
        val codes = JSONObject(request("http://127.0.0.1:9099/emulator/v1/projects/demo-driveverse/oobCodes")).getJSONArray("oobCodes")
        val item = (0 until codes.length()).map { codes.getJSONObject(it) }.last { it.optString("email") == email }
        val link = java.net.URI(item.getString("oobLink"))
        request("http://127.0.0.1:9099" + link.rawPath + "?" + link.rawQuery)
    }
    private fun ok(result: M2Result<Unit>) = assertTrue("Record operation succeeded", result is M2Result.Ok)
    private fun decimal(value: String) = BigDecimal(value)
    private val today get() = LocalDate.now()
    private fun time(daysAgo: Long) = today.minusDays(daysAgo).atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    private fun fuel(days: Long, km: String, quantity: String) = FuelDraft(time(days), FuelType.PETROL,
        FuelUnit.LITRE, decimal(quantity), decimal("10.25"), "INR", true, decimal(km), null, null)
    private suspend fun createData(label: String) {
        val v = (vehicles.createVehicle(VehicleDraft(VehicleType.CAR, "Acceptance",
            fuelType = FuelType.PETROL, registrationDate = today.minusDays(10),
            registrationExpiryDate = today.plusDays(20), insuranceExpiryDate = today.plusDays(5),
            pucIssueDate = today.minusDays(10), pucExpiryDate = today.plusDays(5))) as VehicleResult.Success).value.vehicleId
        val uri = Uri.parse("content://" + InstrumentationRegistry.getInstrumentation().context.packageName +
            ".vehiclefixture/" + UUID.randomUUID() + ".png")
        val bitmap = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
        val bytes = ByteArrayOutputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it); it.toByteArray() }
        bitmap.recycle()
        context.contentResolver.openOutputStream(uri, "w")!!.use { it.write(bytes) }
        try { ok(m2.importDocument(v, uri.toString(), DocumentCategory.REGISTRATION)) }
        finally { context.contentResolver.delete(uri, null, null) }
        ok(m2.saveReading(v, null, time(6), decimal("50")))
        ok(m2.saveFuel(v, null, fuel(5, "100", "10")))
        ok(m2.saveFuel(v, null, fuel(4, "300", "10")))
        val service = ServiceDraft(today.minusDays(3), ServiceCategory.GENERAL, null, null, decimal("300"),
            MoneyInput(decimal("12.50"), "INR"), today.plusDays(10), decimal("500"), null)
        ok(m3.saveService(v, null, UUID.randomUUID().toString(), service))
        ok(m3.saveExpense(v, null, UUID.randomUUID().toString(), ExpenseDraft(today, MaintenanceCategory.PARTS,
            "Acceptance", MoneyInput(decimal("2.25"), "USD"), null, null)))
        val doc = requireNotNull(m2.observe(v).first { it != null }).documents.single()
        prefs.edit().putString(label + "Vehicle", v).putString(label + "Document", doc.id).commit()
        verifyData(label)
    }
    private suspend fun verifyData(label: String) {
        val v = secret(label + "Vehicle")
        val source = (withTimeout(10000) { history.observe(v).first { it is VehicleHistoryAccess.Available } }
            as VehicleHistoryAccess.Available).source
        val stats = VehicleHistoryCalculator.calculate(source, HistoryPeriod.AllTime, ZoneId.systemDefault(), today)
        assertTrue("Owner matches Firebase", auth.currentUser()?.uid == uid(label))
        assertTrue("Mileage correct", stats.averages.single().value.compareTo(decimal("20")) == 0)
        assertTrue("Distance correct", stats.distance?.compareTo(decimal("250")) == 0)
        assertTrue("Maintenance and reminders present", source.services.size == 1 && source.expenses.size == 2 && source.reminders.size == 3)
        assertTrue("History present", stats.history.isNotEmpty())
        assertTrue("Private document readable", m2.render(v, secret(label + "Document"), 0) is M2Result.Ok)
    }
    private suspend fun rejectOther(label: String) {
        val v = secret(label + "Vehicle")
        val state = withTimeout(10000) { history.observe(v).first { it != VehicleHistoryAccess.Loading } }
        assertTrue("Foreign history unavailable", state == VehicleHistoryAccess.Unavailable)
        assertTrue("Foreign vehicle unavailable", vehicles.observeVehicle(v).first() == null)
        assertTrue("Foreign detail unavailable", m2.observe(v).first() == null && m3.observe(v).first() == null)
        assertTrue("Foreign document denied", m2.render(v, secret(label + "Document"), 0) is M2Result.Failed)
        assertTrue("Foreign write denied", m2.saveReading(v, null, time(2), decimal("400")) is M2Result.Failed)
    }
    @Test fun registerAndVerify() = runBlocking {
        guard()
        check(prefs.all.isEmpty())
        for (label in listOf("A", "B")) {
            val email = "driveverse-" + UUID.randomUUID() + "@example.test"
            val password = UUID.randomUUID().toString() + "A1"
            val result = auth.registerWithEmail(email, password, "Acceptance")
            assertTrue("Firebase registration succeeded", result is AuthResult.Success)
            val owner = requireNotNull(auth.currentUser()).uid
            prefs.edit().putString(label + "Email", email).putString(label + "Password", password)
                .putString(label + "Uid", owner).commit()
            verifyEmail(email)
            assertTrue("Verified email reloaded", auth.reloadCurrentUser().let { it is AuthResult.Success && it.value.emailVerified })
            signOut()
        }
        assertTrue("Distinct authenticated owners", uid("A") != uid("B"))
    }
    @Test fun ownershipAndSwitching() = runBlocking {
        guard()
        signIn("A")
        createData("A")
        val accounts = RoomUserAccountRepository(auth, db.userAccountDao())
        assertTrue("Notification preference saved", accounts.setNotificationPreference(NotificationCategory.VEHICLE_MAINTENANCE.name, true)
            is com.driveverse.app.core.domain.account.AccountDataResult.Success)
        reminders.refreshAfterSystemChange()
        val scheduler = context.getSystemService(JobScheduler::class.java)
        assertTrue("Eligible reminder job scheduled", scheduler.getPendingJob(VehicleReminderCoordinator.JOB_ID) != null)
        val manager = context.getSystemService(NotificationManager::class.java)
        assertTrue("Notification available", notices.available())
        assertTrue("Notification posted", notices.show(uid("A"), secret("AVehicle"), "acceptance", 1, "due"))
        signOut()
        rejectOther("A")
        repeat(50) { if (scheduler.getPendingJob(VehicleReminderCoordinator.JOB_ID) != null) delay(100) }
        assertTrue("Signed-out reminder job cancelled", scheduler.getPendingJob(VehicleReminderCoordinator.JOB_ID) == null)
        assertTrue("Sign-out preserves private files", ownerFiles("A").walkTopDown().any { it.isFile })
        repeat(50) { if (manager.activeNotifications.any { it.tag?.startsWith("dv-maint|") == true }) delay(100) }
        assertTrue("Sign-out dismisses vehicle notifications", manager.activeNotifications.none { it.tag?.startsWith("dv-maint|") == true })
        signIn("B")
        rejectOther("A")
        createData("B")
        signOut()
        signIn("A")
        verifyData("A")
        reminders.refreshAfterSystemChange()
        assertTrue("Eligible reminder job restored", scheduler.getPendingJob(VehicleReminderCoordinator.JOB_ID) != null)
        rejectOther("B")
        db.close()
    }
    @Test fun offlineSession() = runBlocking {
        guard()
        assertTrue("Restored Firebase session", auth.currentUser()?.uid == uid("A"))
        verifyData("A")
        val v = secret("AVehicle")
        ok(m2.saveReading(v, null, time(2), decimal("400")))
        val reading = requireNotNull(m2.observe(v).first { it != null }).readings.last()
        ok(m2.deleteReading(v, reading.id))
        verifyData("A")
        db.close()
    }
    @Test fun deleteWithInterruptedCleanup() = runBlocking {
        guard()
        check(auth.currentUser()?.uid == uid("A"))
        assertTrue("Reauthentication succeeded", auth.reauthenticateWithPassword(secret("APassword")) is AuthResult.Success)
        val interrupted = object : AccountDeletionConfirmationJournal by journal {
            override suspend fun recordConfirmedDeletion(ownerUid: String): Boolean {
                check(journal.recordConfirmedDeletion(ownerUid))
                throw IllegalStateException("Controlled interruption after durable confirmation")
            }
        }
        val result = coordinator(interrupted).deleteCurrentAccount()
        assertTrue("Cleanup interruption recorded", result is AccountDeletionResult.Failure &&
            result.code == AccountDeletionFailureCode.LOCAL_CLEANUP_PENDING)
        assertTrue("Identity deleted", auth.currentUser() == null)
        assertTrue("Durable confirmation present", journal.hasConfirmedDeletion(uid("A")))
        assertTrue("Pending job retained", db.userAccountDao().getDeletionJob(uid("A")) != null)
        assertTrue("Local data retained until recovery", db.userAccountDao().getProfile(uid("A")) != null)
        db.close()
    }
    @Test fun recoverAndPreserveOtherOwner() = runBlocking {
        guard()
        assertTrue("Recovery receipt survived restart", journal.hasConfirmedDeletion(uid("A")))
        ActivityScenario.launch(MainActivity::class.java).use {
            withTimeout(15000) {
                while (db.userAccountDao().getDeletionJob(uid("A")) != null) delay(100)
            }
        }
        assertTrue("Application startup recovered pending deletion", db.userAccountDao().getDeletionJob(uid("A")) == null)
        coordinator().recoverCompletedDeletions()
        coordinator().recoverCompletedDeletions()
        assertTrue("Deletion job cleared", db.userAccountDao().getDeletionJob(uid("A")) == null)
        assertTrue("Profile removed", db.userAccountDao().getProfile(uid("A")) == null)
        assertTrue("All owner rows removed", ownerRowCount("A") == 0)
        assertTrue("Private files removed", !ownerFiles("A").exists())
        assertTrue("Other owner rows retained", ownerRowCount("B") > 0)
        assertTrue("Other owner files retained", ownerFiles("B").walkTopDown().any { it.isFile })
        assertTrue("Receipt cleared", !journal.hasConfirmedDeletion(uid("A")))
        val failed = auth.signInWithEmail(secret("AEmail"), secret("APassword"))
        assertTrue("Deleted identity cannot sign in", failed is AuthResult.Failure)
        signIn("B")
        verifyData("B")
        rejectOther("A")
        reminders.deliver()
        val manager = context.getSystemService(NotificationManager::class.java)
        assertTrue("No stale vehicle notifications", manager.activeNotifications.none { it.tag?.startsWith("dv-maint|") == true })
        assertTrue("No deleted-owner reminder job", context.getSystemService(JobScheduler::class.java)
            .getPendingJob(VehicleReminderCoordinator.JOB_ID) == null)
        assertTrue("Disposable B reauthenticated", auth.reauthenticateWithPassword(secret("BPassword")) is AuthResult.Success)
        assertEquals(AccountDeletionResult.Deleted, coordinator().deleteCurrentAccount())
        assertTrue("B identity deleted during cleanup", auth.currentUser() == null)
        db.close()
        prefs.edit().clear().commit()
        Unit
    }
}
