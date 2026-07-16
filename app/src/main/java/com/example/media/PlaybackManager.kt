package com.example.media

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import android.content.ComponentName
import androidx.core.content.ContextCompat
import com.google.common.util.concurrent.ListenableFuture
import com.example.data.model.Song
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

object PlaybackManager {
    private const val TAG = "PlaybackManager"

    private var exoPlayer: Player? = null
    private var appContext: Context? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var progressJob: Job? = null

    // State flows for Compose UI
    private val _currentSong = MutableStateFlow<Song?>(null)
    val currentSong: StateFlow<Song?> = _currentSong

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying

    private val _playbackPosition = MutableStateFlow(0L)
    val playbackPosition: StateFlow<Long> = _playbackPosition

    private val _duration = MutableStateFlow(0L)
    val duration: StateFlow<Long> = _duration

    private val _queue = MutableStateFlow<List<Song>>(emptyList())
    val queue: StateFlow<List<Song>> = _queue

    private val _shuffleEnabled = MutableStateFlow(false)
    val shuffleEnabled: StateFlow<Boolean> = _shuffleEnabled

    private val _repeatMode = MutableStateFlow(Player.REPEAT_MODE_OFF)
    val repeatMode: StateFlow<Int> = _repeatMode

    private val _volume = MutableStateFlow(1.0f)
    val volume: StateFlow<Float> = _volume

    private var originalQueue: List<Song> = emptyList()

    fun initPlayer(context: Context) {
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
        controllerFuture = MediaController.Builder(attributionContext, sessionToken).buildAsync()
        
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
    }

    fun getPlayer(): Player? = exoPlayer

    fun playSong(song: Song, songsList: List<Song>) {
        val player = exoPlayer
        if (player == null) {
            controllerFuture?.addListener({
                playSong(song, songsList)
            }, ContextCompat.getMainExecutor(appContext ?: return))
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
    }

    fun playPause() {
        val player = exoPlayer ?: return
        if (player.isPlaying) {
            player.pause()
        } else {
            if (player.playbackState == Player.STATE_ENDED) {
                player.seekTo(0, 0L)
            }
            player.prepare()
            player.play()
        }
    }

    fun next() {
        val player = exoPlayer ?: return
        if (player.hasNextMediaItem()) {
            player.seekToNextMediaItem()
        }
    }

    fun previous() {
        val player = exoPlayer ?: return
        if (player.hasPreviousMediaItem()) {
            player.seekToPreviousMediaItem()
        } else {
            player.seekTo(0L)
        }
    }

    fun seekTo(positionMs: Long) {
        val player = exoPlayer ?: return
        player.seekTo(positionMs)
        _playbackPosition.value = positionMs
    }

    fun setVolume(vol: Float) {
        val player = exoPlayer ?: return
        val clamped = vol.coerceIn(0.0f, 1.0f)
        player.volume = clamped
        _volume.value = clamped
    }

    fun toggleShuffle() {
        val player = exoPlayer ?: return
        val isShuffle = !player.shuffleModeEnabled
        player.shuffleModeEnabled = isShuffle
        _shuffleEnabled.value = isShuffle
        
        // Synchronize our queue flow
        if (isShuffle) {
            val current = _currentSong.value
            val list = _queue.value.toMutableList()
            if (current != null) {
                list.remove(current)
                list.shuffle()
                list.add(0, current)
            } else {
                list.shuffle()
            }
            _queue.value = list
        } else {
            _queue.value = originalQueue
        }
    }

    fun toggleRepeat() {
        val player = exoPlayer ?: return
        val nextMode = when (player.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        player.repeatMode = nextMode
        _repeatMode.value = nextMode
    }

    fun addToQueue(song: Song) {
        val player = exoPlayer ?: return
        val currentList = _queue.value.toMutableList()
        currentList.add(song)
        _queue.value = currentList

        val mediaItem = MediaItem.Builder()
            .setMediaId(song.id)
            .setUri(song.uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(song.title)
                    .setArtist(song.artist)
                    .setAlbumTitle(song.album)
                    .setArtworkUri(song.albumArtUri?.let { Uri.parse(it) })
                    .build()
            )
            .build()
        player.addMediaItem(mediaItem)
    }

    fun playNext(song: Song) {
        val player = exoPlayer ?: return
        val currentList = _queue.value.toMutableList()
        val currentIndex = player.currentMediaItemIndex
        
        val insertIndex = if (currentIndex != -1) currentIndex + 1 else 0
        if (insertIndex <= currentList.size) {
            currentList.add(insertIndex, song)
        } else {
            currentList.add(song)
        }
        _queue.value = currentList

        val mediaItem = MediaItem.Builder()
            .setMediaId(song.id)
            .setUri(song.uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(song.title)
                    .setArtist(song.artist)
                    .setAlbumTitle(song.album)
                    .setArtworkUri(song.albumArtUri?.let { Uri.parse(it) })
                    .build()
            )
            .build()
        player.addMediaItem(insertIndex, mediaItem)
    }

    fun reorderQueue(fromIndex: Int, toIndex: Int) {
        val player = exoPlayer ?: return
        if (fromIndex in _queue.value.indices && toIndex in _queue.value.indices) {
            val currentList = _queue.value.toMutableList()
            val item = currentList.removeAt(fromIndex)
            currentList.add(toIndex, item)
            _queue.value = currentList
            
            player.moveMediaItem(fromIndex, toIndex)
        }
    }

    fun removeFromQueue(index: Int) {
        val player = exoPlayer ?: return
        if (index in _queue.value.indices) {
            val currentList = _queue.value.toMutableList()
            currentList.removeAt(index)
            _queue.value = currentList
            
            player.removeMediaItem(index)
        }
    }

    private fun startPositionUpdates() {
        stopPositionUpdates()
        progressJob = scope.launch {
            while (isActive) {
                exoPlayer?.let {
                    _playbackPosition.value = it.currentPosition
                }
                delay(250)
            }
        }
    }

    private fun stopPositionUpdates() {
        progressJob?.cancel()
        progressJob = null
    }
}
