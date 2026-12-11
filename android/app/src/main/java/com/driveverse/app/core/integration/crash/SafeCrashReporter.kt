package com.driveverse.app.core.integration.crash

import android.content.Context
import com.driveverse.app.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.crashlytics.FirebaseCrashlytics
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SafeCrashReporter @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun recordFailure(error: Throwable) {
        if (!BuildConfig.CRASHLYTICS_ENABLED || !BuildConfig.FIREBASE_CONFIGURED || FirebaseApp.getApps(context).isEmpty()) return
        runCatching {
            val safeError = IllegalStateException().apply { stackTrace = error.stackTrace }
            FirebaseCrashlytics.getInstance().recordException(safeError)
        }
    }

    fun setCollectionEnabled(enabled: Boolean) {
        if (!BuildConfig.FIREBASE_CONFIGURED || FirebaseApp.getApps(context).isEmpty()) return
        runCatching { FirebaseCrashlytics.getInstance().setCrashlyticsCollectionEnabled(enabled) }
    }
}
