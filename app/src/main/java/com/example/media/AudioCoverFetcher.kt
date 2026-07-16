package com.example.media

import android.content.ContentUris
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.MediaStore
import coil.ImageLoader
import coil.decode.DataSource
import coil.decode.ImageSource
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.fetch.SourceResult
import coil.request.Options
import okio.Buffer

class AudioCoverFetcher(
    private val context: Context,
    private val uri: Uri,
    private val options: Options
) : Fetcher {

    override suspend fun fetch(): FetchResult? {
        val retriever = MediaMetadataRetriever()
        try {
            var targetUri: Uri? = uri
            
            // Check if this is an album art content URI
            if (uri.toString().startsWith("content://media/external/audio/albumart")) {
                val albumId = uri.lastPathSegment?.toLongOrNull()
                if (albumId != null) {
                    val projection = arrayOf(MediaStore.Audio.Media._ID)
                    val selection = "${MediaStore.Audio.Media.ALBUM_ID} = ?"
                    val selectionArgs = arrayOf(albumId.toString())
                    
                    targetUri = context.contentResolver.query(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        projection,
                        selection,
                        selectionArgs,
                        null
                    )?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                            val songId = cursor.getLong(idColumn)
                            ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, songId)
                        } else null
                    }
                }
            }

            if (targetUri != null) {
                retriever.setDataSource(context, targetUri)
                val pictureBytes = retriever.embeddedPicture
                if (pictureBytes != null) {
                    val buffer = Buffer().apply { write(pictureBytes) }
                    return SourceResult(
                        source = ImageSource(buffer, context),
                        mimeType = "image/*",
                        dataSource = DataSource.DISK
                    )
                }
            }
        } catch (e: Exception) {
            // Ignore and fall back to Coil's default loader
        } finally {
            try {
                retriever.release()
            } catch (e: Exception) {}
        }
        return null
    }

    class Factory(private val context: Context) : Fetcher.Factory<Uri> {
        override fun create(data: Uri, options: Options, imageLoader: ImageLoader): Fetcher? {
            val dataStr = data.toString()
            val isAlbumArt = dataStr.startsWith("content://media/external/audio/albumart")
            val isAudioContent = dataStr.startsWith("content://media/external/audio/media")
            if (isAlbumArt || isAudioContent) {
                return AudioCoverFetcher(context, data, options)
            }
            return null
        }
    }
}
