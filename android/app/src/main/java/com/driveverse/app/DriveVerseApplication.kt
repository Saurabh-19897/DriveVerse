package com.driveverse.app

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import com.google.firebase.FirebaseApp
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.driveverse.app.BuildConfig

@HiltAndroidApp
class DriveVerseApplication : Application() {
    @javax.inject.Inject lateinit var vehicleReminders: com.driveverse.app.core.integration.notifications.VehicleReminderCoordinator
    override fun onCreate() {
        super.onCreate()
        vehicleReminders.start()
        if (BuildConfig.FIREBASE_CONFIGURED && FirebaseApp.getApps(this).isNotEmpty()) {
            FirebaseCrashlytics.getInstance().setCrashlyticsCollectionEnabled(BuildConfig.CRASHLYTICS_ENABLED)
        }
    }
}
