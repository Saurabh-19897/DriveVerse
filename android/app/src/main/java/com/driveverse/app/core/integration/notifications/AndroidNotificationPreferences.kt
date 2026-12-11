package com.driveverse.app.core.integration.notifications

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AndroidNotificationPreferences @Inject constructor(
    @ApplicationContext context: Context,
) : NotificationPreferences {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    override fun isEnabled(category: NotificationCategory): Boolean =
        preferences.getBoolean(category.name, false)

    override fun setEnabled(category: NotificationCategory, enabled: Boolean) {
        preferences.edit().putBoolean(category.name, enabled).apply()
    }

    private companion object {
        const val PREFERENCES_NAME = "driveverse_notification_preferences"
    }
}
