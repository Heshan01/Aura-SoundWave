import re

with open('app/src/main/java/com/example/media/PlaybackManager.kt', 'r') as f:
    content = f.read()

new_init = '''    fun initPlayer(context: Context) {
        if (controllerFuture != null) return

        val appContext = context.applicationContext
        val attributionContext = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            appContext.createAttributionContext("mediaPlayback")
        } else {
            appContext
        }
        this.appContext = attributionContext

        Log.d(TAG, "Initializing MediaController")
        val sessionToken = SessionToken(attributionContext, ComponentName(attributionContext, MediaPlaybackService::class.java))
        controllerFuture = MediaController.Builder(attributionContext, sessionToken).buildAsync()'''

old_init = re.compile(r'    fun initPlayer\(context: Context\) \{.*?controllerFuture = MediaController\.Builder\(context, sessionToken\)\.buildAsync\(\)', re.DOTALL)

content = old_init.sub(new_init, content)

with open('app/src/main/java/com/example/media/PlaybackManager.kt', 'w') as f:
    f.write(content)
