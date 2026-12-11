package com.driveverse.app.core.integration.notifications

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationDeduplicator @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val preferences = context.getSharedPreferences("notification_delivery", Context.MODE_PRIVATE)

    @Synchronized
    fun markIfNew(eventId: String): Boolean {
        val existing = preferences.getString(KEY_EVENT_IDS, "")
            .orEmpty().split(',').filter(String::isNotBlank).toMutableList()
        if (eventId in existing) return false
        existing += eventId
        preferences.edit().putString(KEY_EVENT_IDS, existing.takeLast(MAX_REMEMBERED_EVENTS).joinToString(",")).apply()
        return true
    }

    private companion object {
        const val KEY_EVENT_IDS = "event_ids"
        const val MAX_REMEMBERED_EVENTS = 100
    }
}
