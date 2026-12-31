package com.example.cmu_8230289_8230125_8230178.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import androidx.datastore.preferences.core.intPreferencesKey
import com.example.cmu_8230289_8230125_8230178.data.remote.ipma.model.IpmaLocation

private val Context.dataStore by preferencesDataStore(name = "user_preferences")
private val LAST_RAIN_NOTIFICATION_KEY = stringPreferencesKey("last_rain_notification_date")

class UserPreferences(private val context: Context) {

    companion object {
        private val USER_ID_KEY = stringPreferencesKey("logged_in_user_id")
        private val LANGUAGE_KEY = stringPreferencesKey("selected_language")
        private val DARK_THEME_KEY = booleanPreferencesKey("is_dark_theme")
        private val WEATHER_LOCATION_ID_KEY = intPreferencesKey("weather_location_id")
        private val WEATHER_LOCATION_NAME_KEY = stringPreferencesKey("weather_location_name")
    }

    val userIdFlow: Flow<String?> = context.dataStore.data
        .map { preferences ->
            preferences[USER_ID_KEY]
        }

    val languageFlow: Flow<String> = context.dataStore.data
        .map { preferences ->
            preferences[LANGUAGE_KEY] ?: "pt"
        }

    val isDarkThemeFlow: Flow<Boolean> = context.dataStore.data
        .map { preferences ->
            preferences[DARK_THEME_KEY] ?: false
        }

    val weatherLocationFlow: Flow<IpmaLocation?> = context.dataStore.data
        .map { preferences ->
            val id = preferences[WEATHER_LOCATION_ID_KEY]
            val name = preferences[WEATHER_LOCATION_NAME_KEY]
            if (id != null && !name.isNullOrBlank()) IpmaLocation(local = name, globalIdLocal = id) else null
        }

    suspend fun saveWeatherLocation(location: IpmaLocation) {
        context.dataStore.edit { preferences ->
            preferences[WEATHER_LOCATION_ID_KEY] = location.globalIdLocal
            preferences[WEATHER_LOCATION_NAME_KEY] = location.local
        }
    }

    val lastRainNotificationDateFlow: Flow<String?> = context.dataStore.data
        .map { preferences -> preferences[LAST_RAIN_NOTIFICATION_KEY] }

    suspend fun saveLastRainNotificationDate(date: String) {
        context.dataStore.edit { preferences ->
            preferences[LAST_RAIN_NOTIFICATION_KEY] = date
        }
    }

    suspend fun saveUserId(userId: String) {
        context.dataStore.edit { preferences ->
            preferences[USER_ID_KEY] = userId
        }
    }

    suspend fun saveLanguage(language: String) {
        context.dataStore.edit { preferences ->
            preferences[LANGUAGE_KEY] = language
        }
    }

    suspend fun saveDarkTheme(isDark: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[DARK_THEME_KEY] = isDark
        }
    }

    suspend fun clearUserId() {
        context.dataStore.edit { preferences ->
            preferences.remove(USER_ID_KEY)
        }
    }
}
