package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.database.Playlist
import com.example.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LibraryViewModel(application: Application) : AndroidViewModel(application) {

    private val playlistDao = AppDatabase.getDatabase(application).playlistDao()

    // Expose all playlists reactively
    val playlists: StateFlow<List<Playlist>> = playlistDao.getAllPlaylists()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun createPlaylist(name: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val newPlaylist = Playlist(name = name, songIdsJson = "")
            playlistDao.insertPlaylist(newPlaylist)
        }
    }

    fun deletePlaylist(playlist: Playlist) {
        viewModelScope.launch(Dispatchers.IO) {
            playlistDao.deletePlaylist(playlist)
        }
    }

    fun addSongToPlaylist(playlist: Playlist, songId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val ids = getSongIdsFromPlaylist(playlist).toMutableList()
            if (!ids.contains(songId)) {
                ids.add(songId)
                val updated = playlist.copy(songIdsJson = ids.joinToString(","))
                playlistDao.updatePlaylist(updated)
            }
        }
    }

    fun removeSongFromPlaylist(playlist: Playlist, songId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val ids = getSongIdsFromPlaylist(playlist).toMutableList()
            if (ids.remove(songId)) {
                val updated = playlist.copy(songIdsJson = ids.joinToString(","))
                playlistDao.updatePlaylist(updated)
            }
        }
    }

    // Helper to extract list of song IDs
    fun getSongIdsFromPlaylist(playlist: Playlist): List<String> {
        val raw = playlist.songIdsJson.trim()
        if (raw.isEmpty() || raw == "[]") return emptyList()
        return raw.split(",")
    }

    // Map playlist IDs to actual song objects
    fun getSongsInPlaylist(playlist: Playlist, allSongs: List<Song>): List<Song> {
        val ids = getSongIdsFromPlaylist(playlist)
        return ids.mapNotNull { id -> allSongs.find { it.id == id } }
    }
}
