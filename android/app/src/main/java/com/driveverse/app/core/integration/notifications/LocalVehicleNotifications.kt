package com.driveverse.app.core.integration.notifications

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.driveverse.app.MainActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

/** Notification tags contain only hashes of opaque identifiers. Content is safe on the lock screen. */
@Singleton
class LocalVehicleNotifications @Inject constructor(@ApplicationContext private val context: Context) {
    private val manager get() = context.getSystemService(NotificationManager::class.java)
    fun prefix(owner: String, vehicle: String, reminder: String, revision: Long) =
        "$PREFIX${hash(owner)}|${hash(vehicle)}|${hash(reminder)}|$revision|"

    fun available(): Boolean {
        if (!notificationsEnabled(context)) return false
        NotificationChannels.create(context)
        return manager.getNotificationChannel(NotificationCategory.VEHICLE_MAINTENANCE.channelId)?.importance != NotificationManager.IMPORTANCE_NONE
    }

    @SuppressLint("MissingPermission")
    fun show(owner: String, vehicle: String, reminder: String, revision: Long, offset: String): Boolean {
        if (!available()) return false
        val intent = Intent(context, MainActivity::class.java)
            .putExtra(DriveVerseMessagingService.EXTRA_DESTINATION, NotificationDestination.VEHICLES.name)
            .putExtra("vehicle_reminder_id", vehicle)
            .setData(android.net.Uri.parse("driveverse-internal://vehicle-reminder/$vehicle"))
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val tap = PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = Notification.Builder(context, NotificationCategory.VEHICLE_MAINTENANCE.channelId)
            .setSmallIcon(com.driveverse.app.R.drawable.ic_driveverse_mark)
            .setContentTitle("Vehicle reminder")
            .setContentText("A vehicle maintenance or renewal reminder is ready to review.")
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setAutoCancel(true).setContentIntent(tap).build()
        return try {
            manager.notify(prefix(owner, vehicle, reminder, revision) + offset, 0, notification)
            true
        } catch (_: SecurityException) { false }
    }

    fun cancelOwner(owner: String) = cancelMatching("$PREFIX${hash(owner)}|")
    fun cancelVehicle(owner: String, vehicle: String) = cancelMatching("$PREFIX${hash(owner)}|${hash(vehicle)}|")
    fun cancelOccurrence(owner: String, vehicle: String, reminder: String, revision: Long, offset: String) =
        manager.cancel(prefix(owner, vehicle, reminder, revision) + offset, 0)
    fun prune(allowedPrefixes: Set<String>) {
        manager.activeNotifications.filter { it.tag?.startsWith(PREFIX) == true && allowedPrefixes.none { p -> it.tag.startsWith(p) } }
            .forEach { manager.cancel(it.tag, it.id) }
    }
    private fun cancelMatching(prefix: String) {
        manager.activeNotifications.filter { it.tag?.startsWith(prefix) == true }.forEach { manager.cancel(it.tag, it.id) }
    }
    private fun hash(value: String) = MessageDigest.getInstance("SHA-256").digest(value.toByteArray())
        .take(16).joinToString("") { "%02x".format(it.toInt() and 255) }
    private companion object { const val PREFIX = "dv-maint|" }
}
