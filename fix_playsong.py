import re

with open('app/src/main/java/com/example/media/PlaybackManager.kt', 'r') as f:
    content = f.read()

play_song_regex = re.compile(r'fun playSong\(song: Song, songsList: List<Song>\) \{.*?player\.play\(\)\n    \}', re.DOTALL)

new_play_song = '''fun playSong(song: Song, songsList: List<Song>) {
        val player = exoPlayer
        if (player == null) {
            controllerFuture?.addListener({
                playSong(song, songsList)
            }, ContextCompat.getMainExecutor(appContext ?: return@addListener))
            return
        }
        
        _queue.value = songsList
        originalQueue = songsList.toList()
        _currentSong.value = song

        player.clearMediaItems()
        val mediaItems = songsList.map { item ->
            androidx.media3.common.MediaItem.Builder()
                .setMediaId(item.id)
                .setUri(item.uri)
                .setMediaMetadata(
                    androidx.media3.common.MediaMetadata.Builder()
                        .setTitle(item.title)
                        .setArtist(item.artist)
                        .setAlbumTitle(item.album)
                        .setArtworkUri(item.albumArtUri?.let { android.net.Uri.parse(it) })
                        .build()
                )
                .build()
        }

        player.setMediaItems(mediaItems)
        val index = songsList.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
        player.seekTo(index, 0L)
        player.prepare()
        player.play()
    }'''

content = play_song_regex.sub(new_play_song, content)

# We also need to define `appContext` in PlaybackManager.
content = content.replace('private var exoPlayer: Player? = null', 'private var exoPlayer: Player? = null\n    private var appContext: Context? = null')
content = content.replace('if (controllerFuture != null) return', 'if (controllerFuture != null) return\n        appContext = context.applicationContext')

with open('app/src/main/java/com/example/media/PlaybackManager.kt', 'w') as f:
    f.write(content)
