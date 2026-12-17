package com.qindialer.app.data

import android.content.ContentResolver
import android.content.ContentUris
import android.net.Uri
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CallRecordingItem(
    val id: Long,
    val uri: Uri,
    val displayName: String,
    val durationMs: Long,
    val formattedDate: String
)

class RecordingsRepository(private val resolver: ContentResolver) {

    suspend fun loadRecordings(): List<CallRecordingItem> = withContext(Dispatchers.IO) {
        val items = mutableListOf<CallRecordingItem>()
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.RELATIVE_PATH
        )

        val selection = "${MediaStore.Audio.Media.RELATIVE_PATH} LIKE ?"
        val selectionArgs = arrayOf("%CallRecordings%")
        val fmt = SimpleDateFormat("dd/MM/yy HH:mm", Locale("he", "IL"))

        resolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            selectionArgs,
            "${MediaStore.Audio.Media.DATE_ADDED} DESC"
        )?.use { cursor ->
            val idxId = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val idxName = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
            val idxDur = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val idxDate = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idxId)
                val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                val dateMillis = cursor.getLong(idxDate) * 1000L
                items += CallRecordingItem(
                    id = id,
                    uri = uri,
                    displayName = cursor.getString(idxName).orEmpty().removeSuffix(".m4a"),
                    durationMs = cursor.getLong(idxDur),
                    formattedDate = fmt.format(Date(dateMillis))
                )
            }
        }
        items
    }

    suspend fun deleteRecording(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching { resolver.delete(uri, null, null) > 0 }.getOrDefault(false)
    }
}