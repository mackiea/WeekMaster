package com.mackiea.weekmaster;

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

// Declare at the top level to ensure a single instance
private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "weekness_settings")

class SettingsRepository(private val context: Context) {

    // Define typed keys
    companion object {
        val AWESOME_MODE_KEY = booleanPreferencesKey("awesome_mode_key")
        val CALENDAR_KEY = stringPreferencesKey("calendar")
    }

    // Read data as a Flow
    val isAwesomeModeFlow: Flow<Boolean> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            val q = preferences[AWESOME_MODE_KEY]
            println("Getting AWESOME_MODE_KEY $AWESOME_MODE_KEY $preferences $q")
            preferences[AWESOME_MODE_KEY] ?: true
        }

    val calendarFlow: Flow<String> = context.dataStore.data
        .map { preferences ->
            preferences[CALENDAR_KEY] ?: "Daily Checklist"
        }

    // Write data inside a suspend function
    suspend fun saveSettings(isAwesomeMode: Boolean, calendar: String, closeDialog: () -> Unit) {
        println("Saving $isAwesomeMode and $calendar")
        context.dataStore.edit { preferences ->
            preferences[AWESOME_MODE_KEY] = isAwesomeMode
            preferences[CALENDAR_KEY] = calendar
        }
        println("Saved!")
        closeDialog()
    }

    // Clear all stored preferences
    suspend fun clearAll() {
        context.dataStore.edit { preferences ->
            preferences.clear()
        }
    }
}