package com.meongdev.videos.ui

internal data class PlayerRecoverySnapshot(
    val mediaGeneration: Int,
    val playbackState: PlayerPlaybackState,
    val resumePositionMs: Long,
    val wasPlaying: Boolean
)

internal fun shouldAcceptPlayerCallback(
    callbackGeneration: Int,
    currentGeneration: Int,
    resourcesReleased: Boolean
): Boolean = !resourcesReleased && callbackGeneration == currentGeneration

internal fun shouldResumeRecoveredPlayback(
    snapshot: PlayerRecoverySnapshot,
    currentGeneration: Int,
    audioFocusGranted: Boolean,
    isInPictureInPictureMode: Boolean
): Boolean {
    if (snapshot.mediaGeneration != currentGeneration) return false
    if (!snapshot.wasPlaying || !audioFocusGranted) return false
    if (isInPictureInPictureMode) return false
    return snapshot.playbackState == PlayerPlaybackState.PLAYING ||
        snapshot.playbackState == PlayerPlaybackState.BUFFERING
}

internal fun normalizeRecoveryPosition(positionMs: Long, durationMs: Long): Long {
    if (positionMs <= 0L || durationMs <= 0L) return 0L
    return positionMs.coerceAtMost((durationMs - 1L).coerceAtLeast(0L))
}
