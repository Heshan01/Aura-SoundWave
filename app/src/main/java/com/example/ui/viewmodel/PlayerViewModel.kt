package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Song
import com.example.data.repository.MediaRepository
import com.example.media.PlaybackManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PlayerViewModel(application: Application) : AndroidViewModel(application) {

    private val mediaRepository = MediaRepository(application)

    // Tracks if Now Playing screen is fully expanded or collapsed
    private val _isPlayerExpanded = MutableStateFlow(false)
    val isPlayerExpanded: StateFlow<Boolean> = _isPlayerExpanded.asStateFlow()

    // Loaded songs from MediaStore/demo
    private val _allSongs = MutableStateFlow<List<Song>>(emptyList())
    val allSongs: StateFlow<List<Song>> = _allSongs.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    // Search queries
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // Real-time filtered songs based on search
    val filteredSongs: StateFlow<List<Song>> = combine(_allSongs, _searchQuery) { songs, query ->
        if (query.isBlank()) {
            songs
        } else {
            songs.filter {
                it.title.contains(query, ignoreCase = true) ||
                it.artist.contains(query, ignoreCase = true) ||
                it.album.contains(query, ignoreCase = true)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Expose PlaybackManager streams directly to Compose
    val currentSong: StateFlow<Song?> = PlaybackManager.currentSong
    val isPlaying: StateFlow<Boolean> = PlaybackManager.isPlaying
    val playbackPosition: StateFlow<Long> = PlaybackManager.playbackPosition
    val duration: StateFlow<Long> = PlaybackManager.duration
    val queue: StateFlow<List<Song>> = PlaybackManager.queue
    val shuffleEnabled: StateFlow<Boolean> = PlaybackManager.shuffleEnabled
    val repeatMode: StateFlow<Int> = PlaybackManager.repeatMode
    val volume: StateFlow<Float> = PlaybackManager.volume

    init {
        // Initialize ExoPlayer
        PlaybackManager.initPlayer(application)
        loadSongs()
    }

    fun loadSongs() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val songs = mediaRepository.getLocalSongs()
                _allSongs.value = songs
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun setPlayerExpanded(expanded: Boolean) {
        _isPlayerExpanded.value = expanded
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun playSong(song: Song, customQueue: List<Song>? = null) {
        val q = customQueue ?: _allSongs.value
        PlaybackManager.playSong(song, q)
    }

    fun playPause() = PlaybackManager.playPause()

    fun next() = PlaybackManager.next()

    fun previous() = PlaybackManager.previous()

    fun seekTo(positionMs: Long) = PlaybackManager.seekTo(positionMs)

    override fun onCleared() {
        super.onCleared()
        // PlaybackManager is a process-level singleton, so we do not release here,
        // it remains playing in the background service!
    }
}
