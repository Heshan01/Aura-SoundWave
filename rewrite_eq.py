import re

# EqualizerManager.kt
with open('app/src/main/java/com/example/media/EqualizerManager.kt', 'r') as f:
    content = f.read()

# Add imports for DynamicsProcessing
content = content.replace('import android.media.audiofx.Equalizer', 'import android.media.audiofx.Equalizer\nimport android.media.audiofx.DynamicsProcessing\nimport android.os.Build')

# Change initial state to 10 bands
content = content.replace('listOf(0f, 0f, 0f, 0f, 0f)', 'List(10) { 0f }')

# Update presets to have 10 bands
presets_map_old = '''    private val presetBandsMap = mapOf(
        "Flat" to listOf(0f, 0f, 0f, 0f, 0f),
        "Rock" to listOf(4f, 2.5f, -1f, 3f, 5f),
        "Pop" to listOf(-1.5f, 2f, 4f, 1f, -2f),
        "Jazz" to listOf(3f, 2f, -1.5f, 2f, 4f),
        "Classical" to listOf(4f, 3f, 1f, 2f, 3f),
        "Bass Booster" to listOf(6f, 4.5f, 0f, 0f, 0f),
        "Bass Reducer" to listOf(-6f, -4.5f, 0f, 0f, 0f),
        "Treble Booster" to listOf(0f, 0f, 0f, 4f, 6f),
        "Treble Reducer" to listOf(0f, 0f, 0f, -4f, -6f),
        "Vocal Booster" to listOf(-2f, 1.5f, 4.5f, 3f, 1f),
        "Loudness" to listOf(5f, 1f, -1.5f, 2f, 4f)
    )'''

presets_map_new = '''    private val presetBandsMap = mapOf(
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
    )'''

content = content.replace(presets_map_old, presets_map_new)

# Add dynamicsProcessing variable
content = content.replace('private var equalizer: Equalizer? = null', 'private var dynamicsProcessing: DynamicsProcessing? = null\n    private var equalizer: Equalizer? = null')

# Release dynamicsProcessing
content = content.replace('equalizer?.release()', 'dynamicsProcessing?.release()\n            equalizer?.release()')
content = content.replace('equalizer = null', 'dynamicsProcessing = null\n            equalizer = null')

with open('app/src/main/java/com/example/media/EqualizerManager.kt', 'w') as f:
    f.write(content)
