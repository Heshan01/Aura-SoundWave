content = """package com.example.media

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import android.media.audiofx.DynamicsProcessing
import android.os.Build
import android.util.Log
import com.example.data.datastore.EqualizerPrefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

object EqualizerManager {
    private const val TAG = "EqualizerManager"

    private var equalizer: Equalizer? = null
    private var dynamicsProcessing: DynamicsProcessing? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null

    private var currentSessionId: Int? = null

    private val _isEqEnabled = MutableStateFlow(false)
    val isEqEnabled: StateFlow<Boolean> = _isEqEnabled

    private val _selectedPreset = MutableStateFlow("Flat")
    val selectedPreset: StateFlow<String> = _selectedPreset

    // 10 bands: 32Hz, 64Hz, 125Hz, 250Hz, 500Hz, 1kHz, 2kHz, 4kHz, 8kHz, 16kHz
    private val _bandLevels = MutableStateFlow<List<Float>>(List(10) { 0f })
    val bandLevels: StateFlow<List<Float>> = _bandLevels

    private val _bassStrength = MutableStateFlow(0f) // 0.0 to 1.0
    val bassStrength: StateFlow<Float> = _bassStrength

    private val _virtualizerStrength = MutableStateFlow(0f) // 0.0 to 1.0
    val virtualizerStrength: StateFlow<Float> = _virtualizerStrength

    val presets = listOf(
        "Flat", "Rock", "Pop", "Jazz", "Classical", 
        "Bass Booster", "Bass Reducer", "Treble Booster", "Treble Reducer", 
        "Vocal Booster", "Loudness", "Custom"
    )

    private val presetBandsMap = mapOf(
        "Flat" to List(10) { 0f },
        "Rock" to listOf(5f, 4f, 2f, 0f, -1f, -2f, 0f, 2f, 4f, 5f),
        "Pop" to listOf(-2f, -1f, 0f, 2f, 4f, 4f, 2f, 0f, -1f, -2f),
        "Jazz" to listOf(4f, 3f, 1f, 2f, -2f, -2f, 0f, 1f, 3f, 4f),
        "Classical" to listOf(5f, 4f, 3f, 2f, 0f, -1f, 0f, 2f, 3f, 4f),
        "Bass Booster" to listOf(6f, 5f, 4f, 2f, 0f, 0f, 0f, 0f, 0f, 0f),
        "Bass Reducer" to listOf(-6f, -5f, -4f, -2f, 0f, 0f, 0f, 0f, 0f, 0f),
        "Treble Booster" to listOf(0f, 0f, 0f, 0f, 0f, 1f, 2f, 4f, 5f, 6f),
        "Treble Reducer" to listOf(0f, 0f, 0f, 0f, 0f, -1f, -2f, -4f, -5f, -6f),
        "Vocal Booster" to listOf(-2f, -2f, -1f, 1f, 4f, 4f, 3f, 1f, -1f, -2f),
        "Loudness" to listOf(6f, 5f, 2f, 0f, -2f, -2f, 0f, 2f, 5f, 6f)
    )

    private val frequencies = floatArrayOf(32f, 64f, 125f, 250f, 500f, 1000f, 2000f, 4000f, 8000f, 16000f)

    private val scope = CoroutineScope(Dispatchers.IO)
    private var prefs: EqualizerPrefs? = null

    fun initPrefs(equalizerPrefs: EqualizerPrefs) {
        prefs = equalizerPrefs
        // Load initial values from Datastore
        scope.launch {
            try {
                val enabled = equalizerPrefs.isEqEnabled.first()
                val preset = equalizerPrefs.selectedPreset.first()
                val bandsStr = equalizerPrefs.bandValues.first()
                val bass = equalizerPrefs.bassBoost.first()
                val virt = equalizerPrefs.virtualizer.first()

                _isEqEnabled.value = enabled
                _selectedPreset.value = preset
                _bassStrength.value = bass
                _virtualizerStrength.value = virt

                val bands = bandsStr.split(",").mapNotNull { it.toFloatOrNull() }
                if (bands.isNotEmpty()) {
                    _bandLevels.value = if (bands.size == 10) bands else List(10) { 0f }
                }

                // If active session exists, apply loaded values
                applyAll()
            } catch (e: Exception) {
                Log.e(TAG, "Error loading equalizer preferences", e)
            }
        }
    }

    fun setAudioSessionId(audioSessionId: Int) {
        if (currentSessionId == audioSessionId) return
        currentSessionId = audioSessionId
        Log.d(TAG, "Initializing equalizer on audio session ID: $audioSessionId")

        // Release old effects
        release()

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val config = DynamicsProcessing.Config.Builder(
                    DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                    2, // channels
                    true, 10, // preEqInUse, preEqBandCount
                    false, 0, // mbc
                    false, 0, // postEq
                    false // limiter
                ).build()
                dynamicsProcessing = DynamicsProcessing(0, audioSessionId, config).apply {
                    enabled = _isEqEnabled.value
                }
            } else {
                equalizer = Equalizer(0, audioSessionId).apply {
                    enabled = _isEqEnabled.value
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize EQ/DynamicsProcessing", e)
        }

        try {
            bassBoost = BassBoost(0, audioSessionId).apply {
                enabled = _isEqEnabled.value
                if (strengthSupported) {
                    setStrength((_bassStrength.value * 1000).toInt().toShort())
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize BassBoost", e)
        }

        try {
            virtualizer = Virtualizer(0, audioSessionId).apply {
                enabled = _isEqEnabled.value
                try {
                    setStrength((_virtualizerStrength.value * 1000).toInt().toShort())
                } catch (e: Exception) {
                    Log.e(TAG, "Error setting virtualizer strength", e)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize Virtualizer", e)
        }

        applyAll()
    }

    private fun applyAll() {
        try {
            // Apply band levels if not Flat or Custom, otherwise load corresponding preset
            if (_selectedPreset.value != "Custom") {
                val presetBands = presetBandsMap[_selectedPreset.value] ?: List(10) { 0f }
                _bandLevels.value = presetBands
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && dynamicsProcessing != null) {
                dynamicsProcessing?.let { dp ->
                    dp.enabled = _isEqEnabled.value
                    val levels = _bandLevels.value
                    for (ch in 0 until 2) {
                        val preEq = dp.getPreEqByChannelIndex(ch)
                        if (preEq != null) {
                            for (i in 0 until 10) {
                                val band = preEq.getBand(i)
                                if (band != null) {
                                    band.cutoffFrequency = frequencies[i]
                                    band.gain = levels[i]
                                    preEq.setBand(i, band)
                                }
                            }
                            dp.setPreEqAllChannelsTo(preEq)
                        }
                    }
                }
            } else {
                equalizer?.let { eq ->
                    eq.enabled = _isEqEnabled.value
                    
                    // Fallback interpolation for 5-band Equalizer
                    val numBands = eq.numberOfBands.toInt()
                    val levels = _bandLevels.value
                    for (i in 0 until numBands) {
                        // Map 10 bands to device bands (approximately)
                        val mappedIndex = (i * 10) / numBands
                        if (mappedIndex < levels.size) {
                            val bandLevelMillibels = (levels[mappedIndex] * 100).toInt().toShort() // float dB to millibels
                            // Clamp to min/max of band
                            val range = eq.getBandLevelRange()
                            val min = range[0]
                            val max = range[1]
                            val clamped = bandLevelMillibels.coerceIn(min, max)
                            eq.setBandLevel(i.toShort(), clamped)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error applying Equalizer", e)
        }

        try {
            bassBoost?.apply {
                enabled = _isEqEnabled.value
                try {
                    setStrength((_bassStrength.value * 1000).toInt().toShort())
                } catch (e: Exception) {
                    Log.e(TAG, "Error applying BassBoost strength", e)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error applying BassBoost", e)
        }

        try {
            virtualizer?.apply {
                enabled = _isEqEnabled.value
                try {
                    setStrength((_virtualizerStrength.value * 1000).toInt().toShort())
                } catch (e: Exception) {
                    Log.e(TAG, "Error applying Virtualizer strength", e)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error applying Virtualizer", e)
        }
    }

    fun setEqEnabled(enabled: Boolean) {
        _isEqEnabled.value = enabled
        applyAll()
        scope.launch { prefs?.setEqEnabled(enabled) }
    }

    fun selectPreset(preset: String) {
        _selectedPreset.value = preset
        if (preset != "Custom") {
            _bandLevels.value = presetBandsMap[preset] ?: List(10) { 0f }
        }
        applyAll()
        scope.launch {
            prefs?.setSelectedPreset(preset)
            prefs?.setBandValues(_bandLevels.value.joinToString(","))
        }
    }

    fun updateBandLevel(bandIndex: Int, value: Float) {
        val currentLevels = _bandLevels.value.toMutableList()
        if (bandIndex in currentLevels.indices) {
            currentLevels[bandIndex] = value
            _bandLevels.value = currentLevels
            _selectedPreset.value = "Custom"
            applyAll()
            scope.launch {
                prefs?.setSelectedPreset("Custom")
                prefs?.setBandValues(currentLevels.joinToString(","))
            }
        }
    }

    fun updateBassStrength(value: Float) {
        _bassStrength.value = value
        applyAll()
        scope.launch { prefs?.setBassBoost(value) }
    }

    fun updateVirtualizerStrength(value: Float) {
        _virtualizerStrength.value = value
        applyAll()
        scope.launch { prefs?.setVirtualizer(value) }
    }

    fun release() {
        try {
            dynamicsProcessing?.release()
            equalizer?.release()
            bassBoost?.release()
            virtualizer?.release()
        } catch (e: Exception) {
            Log.e(TAG, "Error releasing audio effects", e)
        } finally {
            dynamicsProcessing = null
            equalizer = null
            bassBoost = null
            virtualizer = null
        }
    }
}
"""
with open('app/src/main/java/com/example/media/EqualizerManager.kt', 'w') as f:
    f.write(content)
