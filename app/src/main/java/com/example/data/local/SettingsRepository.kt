package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "mobilerepair_settings")

data class AppPreferences(
    val autoLogScans: Boolean = true,
    val requireConfirmationForPowerCommands: Boolean = true,
    val showSystemAppsByDefault: Boolean = false,
    val compactTelemetryCards: Boolean = false
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val AUTO_LOG_SCANS = booleanPreferencesKey("auto_log_scans")
        val REQUIRE_CONFIRMATION = booleanPreferencesKey("require_confirmation")
        val SHOW_SYSTEM_APPS = booleanPreferencesKey("show_system_apps")
        val COMPACT_CARDS = booleanPreferencesKey("compact_cards")
    }

    val preferences: Flow<AppPreferences> = context.settingsDataStore.data.map { prefs ->
        AppPreferences(
            autoLogScans = prefs[Keys.AUTO_LOG_SCANS] ?: true,
            requireConfirmationForPowerCommands = prefs[Keys.REQUIRE_CONFIRMATION] ?: true,
            showSystemAppsByDefault = prefs[Keys.SHOW_SYSTEM_APPS] ?: false,
            compactTelemetryCards = prefs[Keys.COMPACT_CARDS] ?: false
        )
    }

    suspend fun setAutoLogScans(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUTO_LOG_SCANS] = enabled }
    }

    suspend fun setRequireConfirmation(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.REQUIRE_CONFIRMATION] = enabled }
    }

    suspend fun setShowSystemApps(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.SHOW_SYSTEM_APPS] = enabled }
    }

    suspend fun setCompactCards(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.COMPACT_CARDS] = enabled }
    }
}
