package com.driveverse.app.core.integration.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import com.driveverse.app.R

object NotificationChannels {
    fun create(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)
        val categories = NotificationCategory.entries
        val channels = categories.map { category ->
            NotificationChannel(
                category.channelId,
                context.getString(category.titleResource),
                if (category == NotificationCategory.EMERGENCY) NotificationManager.IMPORTANCE_HIGH
                else NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.notification_channel_description)
                setShowBadge(true)
            }
        }
        manager.createNotificationChannels(channels)
    }
}
