package com.meongdev.videos.ui

import android.content.SharedPreferences

internal const val PLAYBACK_CHECKPOINT_INTERVAL_MS = 2_000L

internal fun shouldWritePlaybackCheckpoint(
    nowElapsedMs: Long,
    lastCheckpointElapsedMs: Long,
    intervalMs: Long = PLAYBACK_CHECKPOINT_INTERVAL_MS
): Boolean {
    if (intervalMs <= 0L) return true
    if (lastCheckpointElapsedMs < 0L || nowElapsedMs < lastCheckpointElapsedMs) return true
    return nowElapsedMs - lastCheckpointElapsedMs >= intervalMs
}

/** Write only the resume position; periodic checkpoints must not rewrite recent-history metadata. */
internal fun savePlaybackPosition(
    preferences: SharedPreferences,
    uriText: String,
    positionMs: Long
) {
    preferences.edit()
        .putLong(playbackPositionKey(uriText), positionMs.coerceAtLeast(0L))
        .remove(legacyPlaybackPositionKey(uriText))
        .apply()
}
