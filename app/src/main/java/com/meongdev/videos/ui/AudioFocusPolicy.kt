package com.meongdev.videos.ui

/** Platform-independent representation of Android audio focus callbacks. */
internal enum class AudioFocusEvent {
    LOSS,
    LOSS_TRANSIENT,
    LOSS_TRANSIENT_CAN_DUCK,
    GAIN
}

internal data class AudioFocusDecision(
    val shouldPause: Boolean = false,
    val shouldResume: Boolean = false,
    val resumePending: Boolean,
    val volumePercent: Int = 100
)

internal fun decideAudioFocusChange(
    event: AudioFocusEvent,
    isPlaying: Boolean,
    resumePending: Boolean
): AudioFocusDecision = when (event) {
    AudioFocusEvent.LOSS -> AudioFocusDecision(
        shouldPause = isPlaying,
        resumePending = false
    )
    AudioFocusEvent.LOSS_TRANSIENT -> AudioFocusDecision(
        shouldPause = isPlaying,
        resumePending = isPlaying
    )
    AudioFocusEvent.LOSS_TRANSIENT_CAN_DUCK -> AudioFocusDecision(
        resumePending = resumePending,
        volumePercent = 30
    )
    AudioFocusEvent.GAIN -> AudioFocusDecision(
        shouldResume = resumePending,
        resumePending = false
    )
}

/** Unplugging a wired/Bluetooth output pauses playback and must never auto-resume. */
internal data class NoisyOutputDecision(
    val shouldPause: Boolean,
    val resumePending: Boolean = false
)

internal fun decideNoisyOutput(isPlaying: Boolean): NoisyOutputDecision =
    NoisyOutputDecision(shouldPause = isPlaying)
