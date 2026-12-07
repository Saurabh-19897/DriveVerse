package com.driveverse.app.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.driveVerseDataStore: DataStore<Preferences> by preferencesDataStore(name = "driveverse_preferences")

enum class AppThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

interface UserPreferencesRepository {
    val themeMode: Flow<AppThemeMode>
    val onboardingComplete: Flow<Boolean>
    suspend fun setThemeMode(mode: AppThemeMode)
    suspend fun setOnboardingComplete(complete: Boolean)
}

@Singleton
class DataStoreUserPreferencesRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : UserPreferencesRepository {
    override val themeMode: Flow<AppThemeMode> = dataStore.data.map { preferences ->
        preferences[THEME_MODE]
            ?.let { saved -> AppThemeMode.entries.firstOrNull { it.name == saved } }
            ?: AppThemeMode.SYSTEM
    }

    override val onboardingComplete: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[ONBOARDING_COMPLETE] ?: false
    }

    override suspend fun setThemeMode(mode: AppThemeMode) {
        dataStore.edit { it[THEME_MODE] = mode.name }
    }

    override suspend fun setOnboardingComplete(complete: Boolean) {
        dataStore.edit { it[ONBOARDING_COMPLETE] = complete }
    }

    private companion object {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class PreferencesBindings {
    @Binds
    @Singleton
    abstract fun bindUserPreferencesRepository(
        repository: DataStoreUserPreferencesRepository,
    ): UserPreferencesRepository
}

@Module
@InstallIn(SingletonComponent::class)
object PreferencesProviders {
    @Provides
    @Singleton
    fun providePreferencesDataStore(
        @ApplicationContext context: Context,
    ): DataStore<Preferences> = context.driveVerseDataStore
}
