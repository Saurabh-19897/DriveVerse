package com.driveverse.app.core.integration.notifications

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.driveverse.app.MainActivity
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AndroidNotificationRouter @Inject constructor() : NotificationRouter {
    override fun createPendingIntent(
        context: Context,
        destination: NotificationDestination,
        requestCode: Int,
    ): PendingIntent = PendingIntent.getActivity(
        context,
        requestCode,
        Intent(context, MainActivity::class.java).apply {
            putExtra(DriveVerseMessagingService.EXTRA_DESTINATION, destination.name)
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}
