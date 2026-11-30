package com.meongdev.videos.data

import android.net.Uri

data class VideoItem(
    val id: Long,
    val uri: Uri,
    val name: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val dateAddedSeconds: Long,
    val folderPath: String
) {
    val durationLabel: String
        get() {
            val secondsTotal = (durationMs / 1000).coerceAtLeast(0)
            val hours = secondsTotal / 3600
            val minutes = (secondsTotal % 3600) / 60
            val seconds = secondsTotal % 60
            return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, seconds)
            else "%d:%02d".format(minutes, seconds)
        }

    val sizeLabel: String
        get() {
            val mb = sizeBytes / (1024.0 * 1024.0)
            return if (mb >= 1024) "%.1f GB".format(mb / 1024.0) else "%.0f MB".format(mb)
        }
}
