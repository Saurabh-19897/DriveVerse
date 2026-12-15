package com.driveverse.app.core.integration.notifications

import android.app.job.JobParameters
import android.app.job.JobService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

@AndroidEntryPoint
class VehicleReminderJobService : JobService() {
    @Inject lateinit var coordinator: VehicleReminderCoordinator
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var work: Job? = null
    override fun onStartJob(params: JobParameters): Boolean {
        work = scope.launch {
            try { coordinator.deliver() } catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (_: Exception) { coordinator.deferRetry() }
            finally {
                jobFinished(params, false)
                coordinator.requestRefresh(force = true)
            }
        }
        return true
    }
    override fun onStopJob(params: JobParameters): Boolean { work?.cancel(); return true }
    override fun onDestroy() { scope.cancel(); super.onDestroy() }
}

@AndroidEntryPoint
class VehicleReminderTimeReceiver : BroadcastReceiver() {
    @Inject lateinit var coordinator: VehicleReminderCoordinator
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in setOf(Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_TIME_CHANGED,
                Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_MY_PACKAGE_REPLACED)) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try { coordinator.refreshAfterSystemChange() } finally { pending.finish() }
        }
    }
}
