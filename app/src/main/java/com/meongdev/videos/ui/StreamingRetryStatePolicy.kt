package com.meongdev.videos.ui

/** Rejects a delayed reconnect when playback intent or its owning player has changed. */
internal fun isRetryRequestCurrent(
    requestGeneration: Int,
    currentGeneration: Int,
    isNetworkStream: Boolean,
    networkAvailable: Boolean,
    hasPlaybackError: Boolean,
    playerReleased: Boolean
): Boolean =
    requestGeneration == currentGeneration &&
        isNetworkStream &&
        networkAvailable &&
        hasPlaybackError &&
        !playerReleased
