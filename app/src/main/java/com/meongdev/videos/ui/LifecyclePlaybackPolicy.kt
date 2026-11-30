package com.meongdev.videos.ui

/**
 * Pure lifecycle policy for background playback.
 *
 * PiP playback is left running. Normal backgrounding pauses only active playback.
 */
internal data class BackgroundStopDecision(
    val shouldPause: Boolean,
    val resumePending: Boolean
)

internal data class BackgroundStartDecision(
    val shouldResume: Boolean,
    val resumePending: Boolean
)

internal fun decideBackgroundStop(
    isPlaying: Boolean,
    isInPictureInPictureMode: Boolean
): BackgroundStopDecision {
    val shouldPause = isPlaying && !isInPictureInPictureMode
    return BackgroundStopDecision(
        shouldPause = shouldPause,
        resumePending = shouldPause
    )
}

/**
 * Keep the resume request pending if audio focus is temporarily unavailable.
 * The caller can retry on a later ON_START rather than silently losing intent.
 */
internal fun decideBackgroundStart(
    resumePending: Boolean,
    audioFocusGranted: Boolean
): BackgroundStartDecision {
    val shouldResume = resumePending && audioFocusGranted
    return BackgroundStartDecision(
        shouldResume = shouldResume,
        resumePending = resumePending && !audioFocusGranted
    )
}
