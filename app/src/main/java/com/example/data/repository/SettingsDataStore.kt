package com.example.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ConnectionMode
import com.example.data.model.LocalSettings
import com.example.data.remote.CompanionScript
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.keyLinkDataStore by preferencesDataStore(name = "keylink_settings")

class SettingsDataStore(context: Context) {
    private val dataStore = context.applicationContext.keyLinkDataStore

    private object Keys {
        val WIFI_HOST = stringPreferencesKey("wifi_host")
        val WIFI_PORT = intPreferencesKey("wifi_port")
        val SENSITIVITY = floatPreferencesKey("touchpad_sensitivity")
        val HAPTIC = booleanPreferencesKey("haptic_enabled")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val PREFERRED_MODE = stringPreferencesKey("preferred_mode")
    }

    val settingsFlow: Flow<LocalSettings> = dataStore.data.map { prefs ->
        val rawMode = prefs[Keys.PREFERRED_MODE] ?: ConnectionMode.WIFI.name
        LocalSettings(
            wifiHost = prefs[Keys.WIFI_HOST] ?: "192.168.0.100",
            wifiPort = prefs[Keys.WIFI_PORT] ?: CompanionScript.DEFAULT_PORT,
            touchpadSensitivity = (prefs[Keys.SENSITIVITY] ?: 1.6f).coerceIn(0.6f, 3.5f),
            hapticEnabled = prefs[Keys.HAPTIC] ?: true,
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            preferredMode = ConnectionMode.entries.firstOrNull { it.name == rawMode }
                ?: ConnectionMode.WIFI
        )
    }

    suspend fun saveWifiEndpoint(host: String, port: Int) {
        dataStore.edit { prefs ->
            prefs[Keys.WIFI_HOST] = host.trim()
            prefs[Keys.WIFI_PORT] = port
            prefs[Keys.PREFERRED_MODE] = ConnectionMode.WIFI.name
        }
    }

    suspend fun saveSensitivity(value: Float) {
        dataStore.edit { prefs -> prefs[Keys.SENSITIVITY] = value.coerceIn(0.6f, 3.5f) }
    }

    suspend fun saveHaptic(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[Keys.HAPTIC] = enabled }
    }

    suspend fun saveDarkTheme(dark: Boolean) {
        dataStore.edit { prefs -> prefs[Keys.DARK_THEME] = dark }
    }

    suspend fun savePreferredMode(mode: ConnectionMode) {
        dataStore.edit { prefs -> prefs[Keys.PREFERRED_MODE] = mode.name }
    }
}
