package com.sameer.deletedmessageviewer.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.sameer.deletedmessageviewer.data.model.ThemeMode
import com.sameer.deletedmessageviewer.data.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.appDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "dmv_preferences"
)

class AppPreferences(private val context: Context) {

    private object Keys {
        val MONITORING_ENABLED = booleanPreferencesKey("monitoring_enabled")
        val WHATSAPP_ENABLED = booleanPreferencesKey("whatsapp_enabled")
        val WHATSAPP_BUSINESS_ENABLED = booleanPreferencesKey("whatsapp_business_enabled")
        val THEME_MODE = stringPreferencesKey("theme_mode")
    }

    val preferencesFlow: Flow<UserPreferences> = context.appDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val themeName = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
            val themeMode = runCatching { ThemeMode.valueOf(themeName) }.getOrDefault(ThemeMode.SYSTEM)
            UserPreferences(
                monitoringEnabled = prefs[Keys.MONITORING_ENABLED] ?: true,
                whatsappEnabled = prefs[Keys.WHATSAPP_ENABLED] ?: true,
                whatsappBusinessEnabled = prefs[Keys.WHATSAPP_BUSINESS_ENABLED] ?: true,
                themeMode = themeMode
            )
        }

    suspend fun setMonitoringEnabled(enabled: Boolean) {
        context.appDataStore.edit { it[Keys.MONITORING_ENABLED] = enabled }
    }

    suspend fun setWhatsappEnabled(enabled: Boolean) {
        context.appDataStore.edit { it[Keys.WHATSAPP_ENABLED] = enabled }
    }

    suspend fun setWhatsappBusinessEnabled(enabled: Boolean) {
        context.appDataStore.edit { it[Keys.WHATSAPP_BUSINESS_ENABLED] = enabled }
    }

    suspend fun setThemeMode(themeMode: ThemeMode) {
        context.appDataStore.edit { it[Keys.THEME_MODE] = themeMode.name }
    }
}
