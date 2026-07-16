import re

with open('app/src/main/java/com/example/media/EqualizerManager.kt', 'r') as f:
    content = f.read()

old_dp_loop = '''                            for (i in 0 until 10) {
                                val band = preEq.getBand(i)
                                if (band != null) {
                                    band.cutoffFrequency = frequencies[i]
                                    band.gain = levels[i]
                                    preEq.setBand(i, band)
                                }
                            }'''

new_dp_loop = '''                            for (i in 0 until 10) {
                                val band = preEq.getBand(i)
                                if (band != null) {
                                    band.isEnabled = true
                                    band.cutoffFrequency = frequencies[i]
                                    band.gain = levels[i]
                                    preEq.setBand(i, band)
                                }
                            }'''

content = content.replace(old_dp_loop, new_dp_loop)

with open('app/src/main/java/com/example/media/EqualizerManager.kt', 'w') as f:
    f.write(content)
