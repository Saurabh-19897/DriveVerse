package com.driveverse.app.core.integration.firebase

import android.content.Context
import com.driveverse.app.core.common.CloudConfigurationProvider
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.driveverse.app.BuildConfig
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object FirebaseModule {
    @Provides
    @Singleton
    fun provideFirebaseApp(
        @ApplicationContext context: Context,
        cloudConfigurationProvider: CloudConfigurationProvider,
    ): FirebaseApp? {
        if (!BuildConfig.FIREBASE_CONFIGURED) return null
        val defaultApp = FirebaseApp.getApps(context).firstOrNull() ?: return null
        val config = cloudConfigurationProvider.value
        if (!config.useFirebaseEmulators) return defaultApp
        val emulatorApp = FirebaseApp.getApps(context).firstOrNull { it.name == EMULATOR_APP_NAME }
        if (emulatorApp != null) return emulatorApp
        val options = com.google.firebase.FirebaseOptions.Builder()
            .setApplicationId(defaultApp.options.applicationId)
            .setApiKey(defaultApp.options.apiKey)
            .setProjectId(config.firebaseProjectId.ifBlank { "demo-driveverse" })
            .setDatabaseUrl(config.firebaseDatabaseUrl.ifBlank { "https://demo-driveverse-default-rtdb.firebaseio.com" })
            .build()
        return FirebaseApp.initializeApp(context, options, EMULATOR_APP_NAME)
    }

    @Provides
    @Singleton
    fun provideFirebaseAuth(
        firebaseApp: FirebaseApp?,
        cloudConfigurationProvider: CloudConfigurationProvider,
    ): FirebaseAuth? {
        val app = firebaseApp ?: return null
        val config = cloudConfigurationProvider.value
        return FirebaseAuth.getInstance(app).also { auth ->
            if (config.useFirebaseEmulators) {
                auth.useEmulator(config.firebaseAuthEmulatorHost, config.firebaseAuthEmulatorPort)
            }
        }
    }

    @Provides
    @Singleton
    fun provideFirebaseDatabase(
        firebaseApp: FirebaseApp?,
        cloudConfigurationProvider: CloudConfigurationProvider,
    ): FirebaseDatabase? {
        val app = firebaseApp ?: return null
        val config = cloudConfigurationProvider.value
        return runCatching {
            val database = if (config.firebaseDatabaseUrl.isNotBlank()) {
                FirebaseDatabase.getInstance(app, config.firebaseDatabaseUrl)
            } else {
                FirebaseDatabase.getInstance(app)
            }
            if (config.useFirebaseEmulators) {
                database.useEmulator(config.firebaseDatabaseEmulatorHost, config.firebaseDatabaseEmulatorPort)
            }
            database.setPersistenceEnabled(true)
            database
        }.getOrNull()
    }

    private const val EMULATOR_APP_NAME = "driveverse-emulator"
}
