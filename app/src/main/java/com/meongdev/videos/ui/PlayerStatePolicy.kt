package com.meongdev.videos.ui

internal enum class PlayerPlaybackState {
    IDLE, OPENING, PLAYING, PAUSED, BUFFERING, ENDED, ERROR, STOPPED, RELEASED
}

internal enum class PlayerPlaybackEvent {
    OPEN_REQUESTED, OPENED, PLAYING, PAUSED, BUFFERING, BUFFERING_FINISHED,
    END_REACHED, FAILURE, STOPPED, RELEASED
}

/**
 * Pure reducer for observable playback state. RELEASED is terminal: late native
 * callbacks cannot resurrect a player after its resources have been disposed.
 */
internal fun reducePlayerPlaybackState(
    current: PlayerPlaybackState,
    event: PlayerPlaybackEvent
): PlayerPlaybackState {
    if (current == PlayerPlaybackState.RELEASED) return PlayerPlaybackState.RELEASED
    return when (event) {
        PlayerPlaybackEvent.OPEN_REQUESTED -> PlayerPlaybackState.OPENING
        PlayerPlaybackEvent.OPENED -> if (current == PlayerPlaybackState.OPENING) PlayerPlaybackState.PAUSED else current
        PlayerPlaybackEvent.PLAYING -> PlayerPlaybackState.PLAYING
        PlayerPlaybackEvent.PAUSED -> PlayerPlaybackState.PAUSED
        PlayerPlaybackEvent.BUFFERING -> if (
            current == PlayerPlaybackState.PLAYING || current == PlayerPlaybackState.OPENING
        ) PlayerPlaybackState.BUFFERING else current
        PlayerPlaybackEvent.BUFFERING_FINISHED -> if (
            current == PlayerPlaybackState.BUFFERING
        ) PlayerPlaybackState.PLAYING else current
        PlayerPlaybackEvent.END_REACHED -> PlayerPlaybackState.ENDED
        PlayerPlaybackEvent.FAILURE -> PlayerPlaybackState.ERROR
        PlayerPlaybackEvent.STOPPED -> PlayerPlaybackState.STOPPED
        PlayerPlaybackEvent.RELEASED -> PlayerPlaybackState.RELEASED
    }
}
