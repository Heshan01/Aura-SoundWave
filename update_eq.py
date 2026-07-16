import re

with open('app/src/main/java/com/example/media/EqualizerManager.kt', 'r') as f:
    content = f.read()

# Let's replace setAudioSessionId implementation
old_func = re.compile(r'    fun setAudioSessionId\(audioSessionId: Int\) \{.*?    private fun applyAll\(\) \{', re.DOTALL)

new_func = '''    fun setAudioSessionId(audioSessionId: Int) {
        if (currentSessionId == audioSessionId) return
        currentSessionId = audioSessionId
        Log.d(TAG, "Initializing equalizer on audio session ID: $audioSessionId")

        // Release old effects
        release()

        try {
            equalizer = Equalizer(0, audioSessionId).apply {
                enabled = _isEqEnabled.value
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize Equalizer", e)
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
                if (strengthSupported) {
                    setStrength((_virtualizerStrength.value * 1000).toInt().toShort())
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize Virtualizer", e)
        }

        applyAll()
    }

    private fun applyAll() {'''

content = old_func.sub(new_func, content)

# Also fix applyAll to not return early if equalizer is null, so bass boost can still work
old_apply_all = re.compile(r'    private fun applyAll\(\) \{.*?        val eq = equalizer \?: return.*?        try \{.*?            eq\.enabled = _isEqEnabled\.value', re.DOTALL)

new_apply_all = '''    private fun applyAll() {
        try {
            equalizer?.let { eq ->
                eq.enabled = _isEqEnabled.value'''

content = old_apply_all.sub(new_apply_all, content)

content = content.replace('            if (_selectedPreset.value != "Custom") {', '                if (_selectedPreset.value != "Custom") {')
content = content.replace('                val presetBands = presetBandsMap[_selectedPreset.value] ?: listOf(0f, 0f, 0f, 0f, 0f)', '                    val presetBands = presetBandsMap[_selectedPreset.value] ?: listOf(0f, 0f, 0f, 0f, 0f)')
content = content.replace('                _bandLevels.value = presetBands', '                    _bandLevels.value = presetBands')
content = content.replace('            }', '                }')

content = content.replace('''            // Apply levels to actual equalizer bands
            val numBands = eq.numberOfBands.toInt()
            val levels = _bandLevels.value
            for (i in 0 until numBands) {
                if (i < levels.size) {
                    val bandLevelMillibels = (levels[i] * 100).toInt().toShort() // float dB to millibels
                    // Clamp to min/max of band
                    val range = eq.getBandLevelRange()
                    val min = range[0]
                    val max = range[1]
                    val clamped = bandLevelMillibels.coerceIn(min, max)
                    eq.setBandLevel(i.toShort(), clamped)
                }
            }''', '''                // Apply levels to actual equalizer bands
                val numBands = eq.numberOfBands.toInt()
                val levels = _bandLevels.value
                for (i in 0 until numBands) {
                    if (i < levels.size) {
                        val bandLevelMillibels = (levels[i] * 100).toInt().toShort() // float dB to millibels
                        // Clamp to min/max of band
                        val range = eq.getBandLevelRange()
                        val min = range[0]
                        val max = range[1]
                        val clamped = bandLevelMillibels.coerceIn(min, max)
                        eq.setBandLevel(i.toShort(), clamped)
                    }
                }
            }''')

with open('app/src/main/java/com/example/media/EqualizerManager.kt', 'w') as f:
    f.write(content)

