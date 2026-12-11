package com.driveverse.app.core.common

import com.driveverse.app.BuildConfig
import javax.inject.Inject
import javax.inject.Singleton

data class CloudConfiguration(
    val firebaseConfigured: Boolean,
    val firebaseProjectId: String,
    val firebaseProjectNumber: String,
    val firebaseDatabaseUrl: String,
    val useFirebaseEmulators: Boolean,
    val firebaseAuthEmulatorHost: String,
    val firebaseAuthEmulatorPort: Int,
    val firebaseDatabaseEmulatorHost: String,
    val firebaseDatabaseEmulatorPort: Int,
    val supabaseConfigured: Boolean,
    val supabaseUrl: String,
    val supabaseProjectRef: String,
    val supabasePublishableKey: String,
    val mapStyleUrl: String,
    val crashlyticsEnabled: Boolean,
)

@Singleton
class CloudConfigurationProvider @Inject constructor() {
    val value = CloudConfiguration(
        firebaseConfigured = BuildConfig.FIREBASE_CONFIGURED,
        firebaseProjectId = BuildConfig.FIREBASE_PROJECT_ID,
        firebaseProjectNumber = BuildConfig.FIREBASE_PROJECT_NUMBER,
        firebaseDatabaseUrl = BuildConfig.FIREBASE_DATABASE_URL,
        useFirebaseEmulators = BuildConfig.FIREBASE_USE_EMULATORS,
        firebaseAuthEmulatorHost = BuildConfig.FIREBASE_AUTH_EMULATOR_HOST,
        firebaseAuthEmulatorPort = BuildConfig.FIREBASE_AUTH_EMULATOR_PORT,
        firebaseDatabaseEmulatorHost = BuildConfig.FIREBASE_DATABASE_EMULATOR_HOST,
        firebaseDatabaseEmulatorPort = BuildConfig.FIREBASE_DATABASE_EMULATOR_PORT,
        supabaseConfigured = BuildConfig.SUPABASE_CONFIGURED,
        supabaseUrl = BuildConfig.SUPABASE_URL,
        supabaseProjectRef = BuildConfig.SUPABASE_PROJECT_REF,
        supabasePublishableKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY,
        mapStyleUrl = BuildConfig.MAP_STYLE_URL,
        crashlyticsEnabled = BuildConfig.CRASHLYTICS_ENABLED,
    )
}
