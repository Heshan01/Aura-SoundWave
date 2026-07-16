import re

with open('app/src/main/java/com/example/media/EqualizerManager.kt', 'r') as f:
    content = f.read()

apply_all_regex = re.compile(r'    private fun applyAll\(\) \{.*?\n    fun setEqEnabled', re.DOTALL)

new_apply_all = '''    private fun applyAll() {
        try {
            equalizer?.let { eq ->
                eq.enabled = _isEqEnabled.value

                // Apply band levels if not Flat or Custom, otherwise load corresponding preset
                if (_selectedPreset.value != "Custom") {
                    val presetBands = presetBandsMap[_selectedPreset.value] ?: listOf(0f, 0f, 0f, 0f, 0f)
                    _bandLevels.value = presetBands
                }
                
                // Apply levels to actual equalizer bands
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
            } // close equalizer?.let
        } catch (e: Exception) {
            Log.e(TAG, "Error applying Equalizer", e)
        }

        try {
            bassBoost?.apply {
                enabled = _isEqEnabled.value
                if (strengthSupported) {
                    setStrength((_bassStrength.value * 1000).toInt().toShort())
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error applying BassBoost", e)
        }

        try {
            virtualizer?.apply {
                enabled = _isEqEnabled.value
                if (strengthSupported) {
                    setStrength((_virtualizerStrength.value * 1000).toInt().toShort())
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error applying Virtualizer", e)
        }
    }
    fun setEqEnabled'''

content = apply_all_regex.sub(new_apply_all, content)

with open('app/src/main/java/com/example/media/EqualizerManager.kt', 'w') as f:
    f.write(content)

