package com.example.data.repository

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import com.example.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MediaRepository(private val context: Context) {

    // Beautiful high-quality demo streams with Unsplash abstract designs so the player works instantly
    val demoSongs = listOf(
        Song(
            id = "demo_1",
            title = "Midnight Horizon",
            artist = "Neon Pulse",
            album = "Retro Future",
            duration = 372000L, // ~6:12
            uri = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3",
            albumArtUri = "https://images.unsplash.com/photo-1618005182384-a83a8bd57fbe?w=400"
        ),
        Song(
            id = "demo_2",
            title = "Aether Breeze",
            artist = "Solaris",
            album = "Nebula Dreams",
            duration = 423000L, // ~7:03
            uri = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3",
            albumArtUri = "https://images.unsplash.com/photo-1514525253161-7a46d19cd819?w=400"
        ),
        Song(
            id = "demo_3",
            title = "Velvet Dreams",
            artist = "Aura Echo",
            album = "Luminescence",
            duration = 324000L, // ~5:24
            uri = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-3.mp3",
            albumArtUri = "https://images.unsplash.com/photo-1508700115892-45ecd05ae2ad?w=400"
        ),
        Song(
            id = "demo_4",
            title = "Golden Echoes",
            artist = "Sun Drift",
            album = "Solstice Sessions",
            duration = 302000L, // ~5:02
            uri = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-4.mp3",
            albumArtUri = "https://images.unsplash.com/photo-1470225620780-dba8ba36b745?w=400"
        ),
        Song(
            id = "demo_5",
            title = "Neural Focus",
            artist = "Cognitive Waves",
            album = "Deep State",
            duration = 354000L, // ~5:54
            uri = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-5.mp3",
            albumArtUri = "https://images.unsplash.com/photo-1511671782779-c97d3d27a1d4?w=400"
        )
    )

    suspend fun getLocalSongs(): List<Song> = withContext(Dispatchers.IO) {
        val songsList = mutableListOf<Song>()
        
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.ALBUM_ID
        )

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

        try {
            val query = context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
                sortOrder
            )

            query?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val albumIdColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idColumn)
                    val title = cursor.getString(titleColumn) ?: "Unknown Title"
                    val artist = cursor.getString(artistColumn) ?: "Unknown Artist"
                    val album = cursor.getString(albumColumn) ?: "Unknown Album"
                    val duration = cursor.getLong(durationColumn)
                    val albumId = cursor.getLong(albumIdColumn)

                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        id
                    ).toString()

                    val albumArtUri = Uri.parse("content://media/external/audio/albumart/$albumId").toString()

                    songsList.add(
                        Song(
                            id = id.toString(),
                            title = title,
                            artist = artist,
                            album = album,
                            duration = duration,
                            uri = contentUri,
                            albumArtUri = albumArtUri
                        )
                    )
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // Return combined list, fallback to demo songs if no local songs are found
        if (songsList.isEmpty()) {
            demoSongs
        } else {
            songsList
        }
    }
}
