import re

with open('app/src/main/java/com/example/media/PlaybackManager.kt', 'r') as f:
    content = f.read()

# Replace ExoPlayer imports and usages with Player/MediaController
content = content.replace('import androidx.media3.exoplayer.ExoPlayer', 'import androidx.media3.common.Player\nimport androidx.media3.session.MediaController\nimport androidx.media3.session.SessionToken\nimport android.content.ComponentName\nimport androidx.core.content.ContextCompat\nimport com.google.common.util.concurrent.ListenableFuture')

content = content.replace('private var exoPlayer: ExoPlayer? = null', 'private var exoPlayer: Player? = null\n    private var controllerFuture: ListenableFuture<MediaController>? = null')

content = content.replace('fun getPlayer(): ExoPlayer? = exoPlayer', 'fun getPlayer(): Player? = exoPlayer')

init_player_regex = re.compile(r'fun initPlayer\(context: Context\): ExoPlayer \{.*?\n    \}', re.DOTALL)

new_init_player = '''fun initPlayer(context: Context) {
        if (controllerFuture != null) return

        Log.d(TAG, "Initializing MediaController")
        val sessionToken = SessionToken(context, ComponentName(context, MediaPlaybackService::class.java))
        controllerFuture = MediaController.Builder(context, sessionToken).buildAsync()
        
        controllerFuture?.addListener({
            val player = controllerFuture?.get() ?: return@addListener
            exoPlayer = player
            _volume.value = player.volume
            
            player.addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(state: Int) {
                    if (state == Player.STATE_READY) {
                        _duration.value = player.duration.coerceAtLeast(0L)
                        startPositionUpdates()
                    } else if (state == Player.STATE_ENDED) {
                        _playbackPosition.value = _duration.value
                        stopPositionUpdates()
                        _isPlaying.value = false
                    }
                }

                override fun onIsPlayingChanged(playing: Boolean) {
                    _isPlaying.value = playing
                    if (playing) {
                        startPositionUpdates()
                    } else {
                        stopPositionUpdates()
                    }
                }

                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    val mediaId = mediaItem?.mediaId ?: return
                    val currentTrack = _queue.value.find { it.id == mediaId }
                    if (currentTrack != null) {
                        _currentSong.value = currentTrack
                        _duration.value = currentTrack.duration
                    }
                }

                override fun onAudioSessionIdChanged(audioSessionId: Int) {
                    if (audioSessionId != C.AUDIO_SESSION_ID_UNSET) {
                        EqualizerManager.setAudioSessionId(audioSessionId)
                    }
                }
            })
        }, ContextCompat.getMainExecutor(context))
    }'''

content = init_player_regex.sub(new_init_player, content)

with open('app/src/main/java/com/example/media/PlaybackManager.kt', 'w') as f:
    f.write(content)
