import re

with open('app/src/main/java/com/example/media/EqualizerManager.kt', 'r') as f:
    content = f.read()

# Replace strengthSupported checks with try-catch
old_bass_init = '''            bassBoost = BassBoost(0, audioSessionId).apply {
                enabled = _isEqEnabled.value
                if (strengthSupported) {
                    setStrength((_bassStrength.value * 1000).toInt().toShort())
                }
            }'''

new_bass_init = '''            bassBoost = BassBoost(0, audioSessionId).apply {
                enabled = _isEqEnabled.value
                try {
                    setStrength((_bassStrength.value * 1000).toInt().toShort())
                } catch (e: Exception) {
                    Log.e(TAG, "Error setting bass boost strength", e)
                }
            }'''
content = content.replace(old_bass_init, new_bass_init)

old_virt_init = '''            virtualizer = Virtualizer(0, audioSessionId).apply {
                enabled = _isEqEnabled.value
                if (strengthSupported) {
                    setStrength((_virtualizerStrength.value * 1000).toInt().toShort())
                }
            }'''

new_virt_init = '''            virtualizer = Virtualizer(0, audioSessionId).apply {
                enabled = _isEqEnabled.value
                try {
                    setStrength((_virtualizerStrength.value * 1000).toInt().toShort())
                } catch (e: Exception) {
                    Log.e(TAG, "Error setting virtualizer strength", e)
                }
            }'''
content = content.replace(old_virt_init, new_virt_init)

old_bass_apply = '''            bassBoost?.apply {
                enabled = _isEqEnabled.value
                if (strengthSupported) {
                    setStrength((_bassStrength.value * 1000).toInt().toShort())
                }
            }'''
new_bass_apply = '''            bassBoost?.apply {
                enabled = _isEqEnabled.value
                try {
                    setStrength((_bassStrength.value * 1000).toInt().toShort())
                } catch (e: Exception) {
                    Log.e(TAG, "Error applying BassBoost strength", e)
                }
            }'''
content = content.replace(old_bass_apply, new_bass_apply)

old_virt_apply = '''            virtualizer?.apply {
                enabled = _isEqEnabled.value
                if (strengthSupported) {
                    setStrength((_virtualizerStrength.value * 1000).toInt().toShort())
                }
            }'''
new_virt_apply = '''            virtualizer?.apply {
                enabled = _isEqEnabled.value
                try {
                    setStrength((_virtualizerStrength.value * 1000).toInt().toShort())
                } catch (e: Exception) {
                    Log.e(TAG, "Error applying Virtualizer strength", e)
                }
            }'''
content = content.replace(old_virt_apply, new_virt_apply)

with open('app/src/main/java/com/example/media/EqualizerManager.kt', 'w') as f:
    f.write(content)

