package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.data.datastore.EqualizerPrefs
import com.example.media.EqualizerManager
import kotlinx.coroutines.flow.StateFlow

class EqualizerViewModel(application: Application) : AndroidViewModel(application) {

    // Expose EqualizerManager states to the Compose UI
    val isEqEnabled: StateFlow<Boolean> = EqualizerManager.isEqEnabled
    val selectedPreset: StateFlow<String> = EqualizerManager.selectedPreset
    val bandLevels: StateFlow<List<Float>> = EqualizerManager.bandLevels
    val bassStrength: StateFlow<Float> = EqualizerManager.bassStrength
    val virtualizerStrength: StateFlow<Float> = EqualizerManager.virtualizerStrength
    
    val presets: List<String> = EqualizerManager.presets

    init {
        // Automatically initialize Equalizer Preferences if not already done
        val prefs = EqualizerPrefs(application)
        EqualizerManager.initPrefs(prefs)
    }

    fun setEqEnabled(enabled: Boolean) {
        EqualizerManager.setEqEnabled(enabled)
    }

    fun selectPreset(preset: String) {
        EqualizerManager.selectPreset(preset)
    }

    fun updateBandLevel(bandIndex: Int, value: Float) {
        EqualizerManager.updateBandLevel(bandIndex, value)
    }

    fun updateBassStrength(value: Float) {
        EqualizerManager.updateBassStrength(value)
    }

    fun updateVirtualizerStrength(value: Float) {
        EqualizerManager.updateVirtualizerStrength(value)
    }
}
