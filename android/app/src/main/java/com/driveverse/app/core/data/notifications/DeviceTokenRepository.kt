package com.driveverse.app.core.data.notifications

import android.content.Context
import android.util.Base64
import com.driveverse.app.BuildConfig
import com.driveverse.app.core.integration.notifications.notificationsEnabled
import com.driveverse.app.core.integration.notifications.NotificationCategory
import com.driveverse.app.core.integration.notifications.NotificationPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.messaging.FirebaseMessaging
import com.driveverse.app.core.integration.firebase.RealtimeDatabaseDataSource
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

enum class DeviceTokenRegistrationResult {
    REGISTERED,
    NO_AUTHENTICATED_USER,
    CLOUD_UNAVAILABLE,
}

interface DeviceTokenRepository {
    suspend fun refreshCurrentDeviceToken(): DeviceTokenRegistrationResult
    suspend fun registerRefreshedToken(token: String): DeviceTokenRegistrationResult
    suspend fun unregisterCurrentDeviceToken()
}

@Singleton
class FirebaseDeviceTokenRepository @Inject constructor(
    private val auth: FirebaseAuth?,
    private val database: RealtimeDatabaseDataSource,
    private val notificationPreferences: NotificationPreferences,
    @ApplicationContext private val context: Context,
) : DeviceTokenRepository {
    override suspend fun refreshCurrentDeviceToken(): DeviceTokenRegistrationResult {
        if (BuildConfig.FIREBASE_USE_EMULATORS) return DeviceTokenRegistrationResult.CLOUD_UNAVAILABLE
        return try {
            registerRefreshedToken(FirebaseMessaging.getInstance().token.await())
        } catch (_: Exception) {
            DeviceTokenRegistrationResult.CLOUD_UNAVAILABLE
        }
    }

    override suspend fun registerRefreshedToken(token: String): DeviceTokenRegistrationResult {
        if (BuildConfig.FIREBASE_USE_EMULATORS) return DeviceTokenRegistrationResult.CLOUD_UNAVAILABLE
        if (!notificationsEnabled(context) || !NotificationCategory.entries.any(notificationPreferences::isEnabled)) {
            return DeviceTokenRegistrationResult.CLOUD_UNAVAILABLE
        }
        val uid = auth?.currentUser?.uid ?: return DeviceTokenRegistrationResult.NO_AUTHENTICATED_USER
        if (token.isBlank()) return DeviceTokenRegistrationResult.CLOUD_UNAVAILABLE
        return try {
            val key = MessageDigest.getInstance("SHA-256").digest(token.toByteArray())
            val deviceKey = Base64.encodeToString(key, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
            database.upsertOwnDeviceToken(uid, deviceKey, token)
            DeviceTokenRegistrationResult.REGISTERED
        } catch (_: Exception) {
            DeviceTokenRegistrationResult.CLOUD_UNAVAILABLE
        }
    }

    override suspend fun unregisterCurrentDeviceToken() {
        if (BuildConfig.FIREBASE_USE_EMULATORS) return
        val uid = auth?.currentUser?.uid ?: return
        runCatching {
            val token = FirebaseMessaging.getInstance().token.await()
            val key = MessageDigest.getInstance("SHA-256").digest(token.toByteArray())
            val deviceKey = Base64.encodeToString(key, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
            database.removeOwnDeviceToken(uid, deviceKey)
        }
    }
}
