package com.driveverse.app.core.integration.notifications

import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import androidx.room.withTransaction
import com.driveverse.app.core.database.DriveVerseDatabase
import com.driveverse.app.core.database.ReminderDeliveryEntity
import com.driveverse.app.core.database.ReminderSnapshot
import com.driveverse.app.core.domain.auth.AuthRepository
import com.driveverse.app.core.domain.vehicle.MaintenanceRules
import com.driveverse.app.core.domain.vehicle.PlannedReminder
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Room is authoritative. One persisted system job wakes for the earliest eligible occurrence. */
@Singleton
class VehicleReminderCoordinator @Inject constructor(
    @ApplicationContext private val context: Context,
    private val auth: AuthRepository,
    private val db: DriveVerseDatabase,
    private val preferences: NotificationPreferences,
    private val notices: LocalVehicleNotifications,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()
    private var retryNotBefore = 0L
    private val dao get() = db.vehicleMaintenanceDao()
    private val scheduler get() = context.getSystemService(JobScheduler::class.java)

    @OptIn(ExperimentalCoroutinesApi::class)
    fun start() {
        scope.launch {
            auth.authState.flatMapLatest { user ->
                if (user == null) flowOf(Unit) else combine(dao.observeActive(user.uid),
                    db.userAccountDao().observeNotificationPreferences(user.uid)) { _, _ -> Unit }
            }.collect { safelyRefresh() }
        }
    }

    fun requestRefresh(force: Boolean = false) { scope.launch { safelyRefresh(force) } }

    suspend fun refreshAfterSystemChange() = safelyRefresh(force = true)

    suspend fun deferRetry() = mutex.withLock { retryNotBefore = System.currentTimeMillis() + RETRY_DELAY }

    private suspend fun safelyRefresh(force: Boolean = false) {
        try { refresh(force) } catch (e: CancellationException) { throw e } catch (_: Exception) { /* retry on next lifecycle change */ }
    }

    private suspend fun refresh(force: Boolean) = mutex.withLock {
        val uid = auth.currentUser()?.uid
        if (uid == null || !allowed(uid)) {
            notices.prune(emptySet())
            scheduler.cancel(JOB_ID)
            return@withLock
        }
        val rows = dao.active(uid)
        notices.prune(rows.map { notices.prefix(uid, it.reminder.vehicle, it.reminder.id, it.reminder.revision) }.toSet())
        val now = System.currentTimeMillis()
        val zone = ZoneId.systemDefault()
        val next = rows.flatMap { plan(it, now, zone) }.minOfOrNull { it.at }?.let { maxOf(it, retryNotBefore) }
        if (auth.currentUser()?.uid != uid) { scheduler.cancel(JOB_ID); notices.prune(emptySet()); return@withLock }
        if (next == null) scheduler.cancel(JOB_ID) else {
            val existing = scheduler.getPendingJob(JOB_ID)
            if (!force && existing?.extras?.getLong("target", -1) == next) return@withLock
            val extras = android.os.PersistableBundle().apply { putLong("target", next) }
            val job = JobInfo.Builder(JOB_ID, ComponentName(context, VehicleReminderJobService::class.java))
                .setPersisted(true).setMinimumLatency(maxOf(0, next - now)).setExtras(extras).build()
            scheduler.schedule(job)
        }
    }

    suspend fun deliver() {
        mutex.withLock {
            val uid = auth.currentUser()?.uid ?: return@withLock
            if (!allowed(uid)) return@withLock
            if (System.currentTimeMillis() < retryNotBefore) return@withLock
            retryNotBefore = 0
            val now = System.currentTimeMillis()
            val zone = ZoneId.systemDefault()
            for (row in dao.active(uid)) {
                val occurrence = plan(row, now, zone).firstOrNull { it.at <= now } ?: continue
                // Re-read current state, revision, ownership and gates immediately before posting.
                val r = row.reminder
                try {
                    db.withTransaction {
                        val fresh = dao.active(uid).firstOrNull { it.reminder.id == r.id && it.reminder.vehicle == r.vehicle && it.reminder.revision == r.revision }
                            ?: return@withTransaction
                        val permitted = notices.available()
                        val preference = preferences.isEnabled(uid, NotificationCategory.VEHICLE_MAINTENANCE)
                        if (!MaintenanceRules.authorized(auth.currentUser()?.uid, r.owner, r.revision, fresh.reminder.revision,
                                fresh.reminder.status == "ACTIVE", preference, permitted) ||
                            plan(fresh, now, zone).none { it.offset == occurrence.offset && it.at <= now }) return@withTransaction
                        if (notices.show(uid, r.vehicle, r.id, r.revision, occurrence.offset)) {
                            if (!allowed(uid)) notices.cancelOccurrence(uid, r.vehicle, r.id, r.revision, occurrence.offset)
                            else dao.insertDelivery(ReminderDeliveryEntity(uid, r.vehicle, r.id, r.revision, occurrence.offset, now))
                        } else retryNotBefore = now + RETRY_DELAY
                    }
                } catch (e: CancellationException) { throw e }
                catch (_: Exception) {
                    notices.cancelOccurrence(uid, r.vehicle, r.id, r.revision, occurrence.offset)
                    retryNotBefore = now + RETRY_DELAY
                }
            }
        }
    }

    private suspend fun plan(row: ReminderSnapshot, now: Long, zone: ZoneId): List<PlannedReminder> {
        val r = row.reminder
        val delivered = dao.deliveries(r.owner, r.vehicle, r.id, r.revision).map { it.offset }.toSet()
        return MaintenanceRules.pending(r.date?.let(LocalDate::parse), r.tenthsKm, row.latest, delivered, now, zone)
    }
    private suspend fun allowed(uid: String) = auth.currentUser()?.uid == uid && notices.available() &&
        preferences.isEnabled(uid, NotificationCategory.VEHICLE_MAINTENANCE) && auth.currentUser()?.uid == uid

    companion object {
        const val JOB_ID = 50705
        private const val RETRY_DELAY = 15 * 60 * 1000L
    }
}
