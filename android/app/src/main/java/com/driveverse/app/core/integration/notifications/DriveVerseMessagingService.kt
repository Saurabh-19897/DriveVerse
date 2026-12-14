package com.driveverse.app.core.integration.notifications

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.driveverse.app.R
import com.driveverse.app.BuildConfig
import com.driveverse.app.core.data.notifications.DeviceTokenRepository
import com.driveverse.app.core.domain.auth.AuthRepository
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class DriveVerseMessagingService : FirebaseMessagingService() {
    @Inject lateinit var deviceTokenRepository: DeviceTokenRepository
    @Inject lateinit var notificationDeduplicator: NotificationDeduplicator
    @Inject lateinit var notificationRouter: NotificationRouter
    @Inject lateinit var notificationPreferences: NotificationPreferences
    @Inject lateinit var authRepository: AuthRepository

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        if (BuildConfig.FIREBASE_USE_EMULATORS) return
        serviceScope.launch { deviceTokenRepository.registerRefreshedToken(token) }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val payload = NotificationPayloadParser.parse(message.data) ?: return
        serviceScope.launch {
            val uid = authRepository.currentUser()?.uid ?: return@launch
            if (!notificationPreferences.isEnabled(uid, payload.category)) return@launch
            if (!notificationDeduplicator.markIfNew(payload.eventId)) return@launch
            showNotification(payload)
        }
    }

    private fun showNotification(payload: SafePushPayload) {
        val notificationManager = NotificationManagerCompat.from(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        if (!notificationManager.areNotificationsEnabled()) return
        NotificationChannels.create(this)
        val notification = NotificationCompat.Builder(this, payload.category.channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(getString(payload.category.titleResource))
            .setContentText(getString(R.string.notification_generic_body))
            .setContentIntent(notificationRouter.createPendingIntent(this, payload.destination, payload.eventId.hashCode()))
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setPriority(if (payload.category == NotificationCategory.EMERGENCY) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .build()
        try {
            notificationManager.notify(payload.eventId.hashCode(), notification)
        } catch (_: SecurityException) {
            // Permission can change after the explicit check above.
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_DESTINATION = "com.driveverse.app.notification.DESTINATION"
    }
}
