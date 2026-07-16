import re

with open('app/src/main/java/com/example/media/EqualizerManager.kt', 'r') as f:
    content = f.read()

old_block = '''                    eq.setBandLevel(i.toShort(), clamped)
                    }
                }
            bassBoost?.apply {'''

new_block = '''                    eq.setBandLevel(i.toShort(), clamped)
                }
            }
        } // close equalizer?.let

        try {
            bassBoost?.apply {'''

content = content.replace(old_block, new_block)

old_end_block = '''                    setStrength((_virtualizerStrength.value * 1000).toInt().toShort())
                    }
                }
        } catch (e: Exception) {'''

new_end_block = '''                    setStrength((_virtualizerStrength.value * 1000).toInt().toShort())
                }
            }
        } catch (e: Exception) {'''

content = content.replace(old_end_block, new_end_block)

with open('app/src/main/java/com/example/media/EqualizerManager.kt', 'w') as f:
    f.write(content)

