package com.meongdev.videos.data

import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.content.IntentSender
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class VideoLibraryRepository(context: Context) {
    private val resolver: ContentResolver = context.applicationContext.contentResolver


    fun createDeleteRequest(video: VideoItem): IntentSender? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        return MediaStore.createDeleteRequest(resolver, listOf(video.uri)).intentSender
    }

    fun createWriteRequest(video: VideoItem): IntentSender? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        return MediaStore.createWriteRequest(resolver, listOf(video.uri)).intentSender
    }

    suspend fun deleteVideo(video: VideoItem): Boolean = withContext(Dispatchers.IO) {
        resolver.delete(video.uri, null, null) > 0
    }

    suspend fun renameVideo(video: VideoItem, newName: String): Boolean = withContext(Dispatchers.IO) {
        val safeName = newName.trim()
        if (safeName.isBlank()) return@withContext false
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, safeName)
        }
        resolver.update(video.uri, values, null, null) > 0
    }

    suspend fun loadVideos(): List<VideoItem> = withContext(Dispatchers.IO) {
        val collection = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        val modernAndroid = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
        val projection = buildList {
            add(MediaStore.Video.Media._ID)
            add(MediaStore.Video.Media.DISPLAY_NAME)
            add(MediaStore.Video.Media.DURATION)
            add(MediaStore.Video.Media.SIZE)
            add(MediaStore.Video.Media.DATE_ADDED)
            add(MediaStore.Video.Media.MIME_TYPE)
            add(MediaStore.Video.Media.WIDTH)
            add(MediaStore.Video.Media.HEIGHT)
            if (modernAndroid) add(MediaStore.Video.Media.RELATIVE_PATH)
            else add(MediaStore.Video.Media.DATA)
        }.toTypedArray()

        val videos = mutableListOf<VideoItem>()
        resolver.query(
            collection, projection, null, null,
            MediaStore.Video.Media.DATE_ADDED + " DESC"
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
            val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
            val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.MIME_TYPE)
            val widthCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
            val heightCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)
            val pathName = if (modernAndroid) MediaStore.Video.Media.RELATIVE_PATH
                else MediaStore.Video.Media.DATA
            val pathCol = cursor.getColumnIndexOrThrow(pathName)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val rawPath = cursor.getString(pathCol)
                val folderPath = if (modernAndroid) {
                    rawPath?.trimEnd('/') ?: "Penyimpanan"
                } else {
                    rawPath?.substringBeforeLast('/', "Penyimpanan") ?: "Penyimpanan"
                }
                videos += VideoItem(
                    id = id,
                    uri = ContentUris.withAppendedId(collection, id),
                    name = cursor.getString(nameCol) ?: "Video tanpa nama",
                    durationMs = cursor.getLong(durationCol),
                    sizeBytes = cursor.getLong(sizeCol),
                    dateAddedSeconds = cursor.getLong(dateCol),
                    folderPath = folderPath,
                    mimeType = cursor.getString(mimeCol) ?: "video/*",
                    width = cursor.getInt(widthCol),
                    height = cursor.getInt(heightCol)
                )
            }
        }
        videos
    }
}
