package com.muslimplanner.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.muslimplanner.domain.model.AppPreferences
import com.muslimplanner.domain.model.ThemePreference
import com.muslimplanner.domain.repository.AppPreferencesRepository
import java.io.IOException
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

/**
 * This DataStore is intentionally narrow.  It must not become a second source of
 * truth for records, prayer settings, purchases, authentication, or entitlement.
 */
val Context.plannerPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "planner_local_preferences",
)

@Singleton
class DataStoreAppPreferencesRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : AppPreferencesRepository {
    override val preferences: Flow<AppPreferences> = dataStore.data
        .catch { error ->
            if (error is IOException) {
                emit(emptyPreferences())
            } else {
                throw error
            }
        }
        .map { preferences ->
            AppPreferences(
                onboardingCompleted = preferences[Keys.ONBOARDING_COMPLETED] ?: false,
                themePreference = preferences[Keys.THEME_PREFERENCE]
                    ?.let { raw -> runCatching { ThemePreference.valueOf(raw) }.getOrNull() }
                    ?: ThemePreference.SYSTEM,
                lastBackupAt = preferences[Keys.LAST_BACKUP_AT_EPOCH_MILLIS]
                    ?.let(Instant::ofEpochMilli),
            )
        }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { preferences ->
            preferences[Keys.ONBOARDING_COMPLETED] = completed
        }
    }

    override suspend fun setThemePreference(preference: ThemePreference) {
        dataStore.edit { preferences ->
            preferences[Keys.THEME_PREFERENCE] = preference.name
        }
    }

    override suspend fun recordSuccessfulBackup(at: Instant) {
        dataStore.edit { preferences ->
            preferences[Keys.LAST_BACKUP_AT_EPOCH_MILLIS] = at.toEpochMilli()
        }
    }

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val THEME_PREFERENCE = stringPreferencesKey("theme_preference")
        val LAST_BACKUP_AT_EPOCH_MILLIS = longPreferencesKey("last_successful_backup_epoch_millis")
    }
}
