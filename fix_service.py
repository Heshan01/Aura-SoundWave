import re

with open('app/src/main/java/com/example/media/MediaPlaybackService.kt', 'r') as f:
    content = f.read()

content = content.replace('val context = this', '''val context = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            createAttributionContext("mediaPlayback")
        } else {
            this
        }''')

with open('app/src/main/java/com/example/media/MediaPlaybackService.kt', 'w') as f:
    f.write(content)
