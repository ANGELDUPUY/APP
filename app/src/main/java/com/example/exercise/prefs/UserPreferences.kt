package com.example.exercise.prefs

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore by preferencesDataStore(name = "user_prefs")

object PrefKeys {
    val UNIT_SYSTEM = stringPreferencesKey("unit_system") // "metric" or "imperial"
    val AUTO_PAUSE = booleanPreferencesKey("auto_pause")
    val AUTO_PAUSE_SPEED_MS = doublePreferencesKey("auto_pause_speed_ms")
}

data class UserPrefs(
    val unitSystem: String = "metric",
    val autoPause: Boolean = true,
    val autoPauseSpeedMs: Double = 0.6, // m/s below which we auto-pause
)

class UserPreferences(private val context: Context) {
    val flow: Flow<UserPrefs> = context.dataStore.data.map { prefs ->
        UserPrefs(
            unitSystem = prefs[PrefKeys.UNIT_SYSTEM] ?: "metric",
            autoPause = prefs[PrefKeys.AUTO_PAUSE] ?: true,
            autoPauseSpeedMs = prefs[PrefKeys.AUTO_PAUSE_SPEED_MS] ?: 0.6,
        )
    }

    suspend fun setUnitSystem(value: String) {
        context.dataStore.edit { it[PrefKeys.UNIT_SYSTEM] = value }
    }

    suspend fun setAutoPause(enabled: Boolean) {
        context.dataStore.edit { it[PrefKeys.AUTO_PAUSE] = enabled }
    }

    suspend fun setAutoPauseSpeed(ms: Double) {
        context.dataStore.edit { it[PrefKeys.AUTO_PAUSE_SPEED_MS] = ms }
    }
}

