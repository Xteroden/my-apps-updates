package com.example.screenshotcleaner.data

import android.content.ContentUris
import android.content.Context
import android.content.IntentSender
import android.net.Uri
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class Screenshot(
    val id: Long,
    val uri: Uri,
    val name: String,
    val dateMillis: Long,
    val size: Long,
)

/**
 * Reads only the MediaStore *images* collection and filters it to screenshot folders,
 * so photos from the camera, videos and other files are never touched.
 */
class ScreenshotRepository(private val context: Context) {

    suspend fun loadAll(): List<Screenshot> = withContext(Dispatchers.IO) {
        if (!Permissions.canReadImages(context)) return@withContext emptyList()

        val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.DATE_TAKEN,
            MediaStore.Images.Media.DATE_ADDED,
            MediaStore.Images.Media.SIZE,
        )
        val selection = SCREENSHOT_PATTERNS.joinToString(" OR ") {
            "${MediaStore.Images.Media.RELATIVE_PATH} LIKE ?"
        }
        val args = SCREENSHOT_PATTERNS.map { "%$it%" }.toTypedArray()
        val sort = "${MediaStore.Images.Media.DATE_ADDED} DESC"

        val result = mutableListOf<Screenshot>()
        context.contentResolver.query(collection, projection, selection, args, sort)?.use { c ->
            val idCol = c.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val nameCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            val takenCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_TAKEN)
            val addedCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
            val sizeCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
            while (c.moveToNext()) {
                val id = c.getLong(idCol)
                val taken = if (c.isNull(takenCol)) 0L else c.getLong(takenCol)
                val date = if (taken > 0) taken else c.getLong(addedCol) * 1000
                result += Screenshot(
                    id = id,
                    uri = ContentUris.withAppendedId(collection, id),
                    name = c.getString(nameCol) ?: "",
                    dateMillis = date,
                    size = c.getLong(sizeCol),
                )
            }
        }
        result.sortedByDescending { it.dateMillis }
    }

    fun candidates(all: List<Screenshot>, settings: Settings): List<Screenshot> {
        val cutoff = settings.cutoffMillis()
        return all.filter { it.dateMillis < cutoff && it.id !in settings.excluded }
    }

    /** Works only with "All files access"; otherwise use [createDeleteRequest]. */
    suspend fun deleteDirect(items: List<Screenshot>): Int = withContext(Dispatchers.IO) {
        items.sumOf { item ->
            runCatching { context.contentResolver.delete(item.uri, null, null) }.getOrDefault(0)
        }
    }

    fun createDeleteRequest(items: List<Screenshot>): IntentSender =
        MediaStore.createDeleteRequest(context.contentResolver, items.map { it.uri }).intentSender

    private companion object {
        // Matches "DCIM/Screenshots/", "Pictures/Screenshots/" and localized folder names.
        val SCREENSHOT_PATTERNS = listOf("Screenshot", "Снимки экрана")
    }
}
