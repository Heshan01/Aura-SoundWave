import re

with open('app/src/main/java/com/example/media/PlaybackManager.kt', 'r') as f:
    content = f.read()

# Fix double Player import
content = content.replace('import androidx.media3.common.Player\nimport androidx.media3.common.Player', 'import androidx.media3.common.Player')

# Fix unresolved label return@addListener
# 116 is around controllerFuture?.addListener({ ...
content = content.replace('ContextCompat.getMainExecutor(appContext ?: return@addListener))', 'ContextCompat.getMainExecutor(appContext ?: return))')

with open('app/src/main/java/com/example/media/PlaybackManager.kt', 'w') as f:
    f.write(content)
