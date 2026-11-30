package com.meongdev.videos.ui

/**
 * Returns a persistable playback position only when the media supports seeking.
 * Live/non-seekable streams must not reuse an old VOD timestamp.
 */
internal fun normalizeResumePosition(isSeekable: Boolean, positionMs: Long): Long =
    if (isSeekable) positionMs.coerceAtLeast(0L) else 0L

/** Runs every teardown step even if an earlier step throws. */
internal fun runCleanupActions(vararg actions: () -> Unit) {
    actions.forEach { action -> runCatching { action() } }
}
