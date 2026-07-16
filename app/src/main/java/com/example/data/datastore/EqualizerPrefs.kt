package com.example.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "equalizer_settings")

class EqualizerPrefs(private val context: Context) {
    companion object {
        val KEY_EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val KEY_SELECTED_PRESET = stringPreferencesKey("selected_preset")
        val KEY_BAND_VALUES = stringPreferencesKey("band_values")
        val KEY_BASS_BOOST = floatPreferencesKey("bass_boost")
        val KEY_VIRTUALIZER = floatPreferencesKey("virtualizer")
    }

    val isEqEnabled: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_EQ_ENABLED] ?: false
    }

    val selectedPreset: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[KEY_SELECTED_PRESET] ?: "Flat"
    }

    val bandValues: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[KEY_BAND_VALUES] ?: "0.0,0.0,0.0,0.0,0.0"
    }

    val bassBoost: Flow<Float> = context.dataStore.data.map { preferences ->
        preferences[KEY_BASS_BOOST] ?: 0.0f
    }

    val virtualizer: Flow<Float> = context.dataStore.data.map { preferences ->
        preferences[KEY_VIRTUALIZER] ?: 0.0f
    }

    suspend fun setEqEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_EQ_ENABLED] = enabled
        }
    }

    suspend fun setSelectedPreset(preset: String) {
        context.dataStore.edit { preferences ->
            preferences[KEY_SELECTED_PRESET] = preset
        }
    }

    suspend fun setBandValues(values: String) {
        context.dataStore.edit { preferences ->
            preferences[KEY_BAND_VALUES] = values
        }
    }

    suspend fun setBassBoost(value: Float) {
        context.dataStore.edit { preferences ->
            preferences[KEY_BASS_BOOST] = value
        }
    }

    suspend fun setVirtualizer(value: Float) {
        context.dataStore.edit { preferences ->
            preferences[KEY_VIRTUALIZER] = value
        }
    }
}
