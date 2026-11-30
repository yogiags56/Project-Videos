package com.meongdev.videos.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackErrorPolicyTest {
    @Test fun localMediaErrorIsNotAutomaticallyRetried() {
        val error = classifyPlaybackError(isNetworkStream = false, hasValidatedNetwork = true)
        assertEquals(PlaybackErrorKind.LOCAL_MEDIA_UNPLAYABLE, error.kind)
        assertFalse(error.allowsAutomaticRetry)
        assertFalse(shouldAutomaticallyRetryPlayback(error, attempts = 0, maxAttempts = 2))
    }

    @Test fun unavailableNetworkHasActionableMessageAndNoRetry() {
        val error = classifyPlaybackError(isNetworkStream = true, hasValidatedNetwork = false)
        assertEquals(PlaybackErrorKind.NETWORK_UNAVAILABLE, error.kind)
        assertTrue(error.message.contains("Koneksi internet"))
        assertFalse(shouldAutomaticallyRetryPlayback(error, attempts = 0, maxAttempts = 2))
    }

    @Test fun validatedNetworkStreamFailureCanRetry() {
        val error = classifyPlaybackError(isNetworkStream = true, hasValidatedNetwork = true)
        assertEquals(PlaybackErrorKind.STREAM_FAILED, error.kind)
        assertTrue(error.allowsAutomaticRetry)
        assertTrue(shouldAutomaticallyRetryPlayback(error, attempts = 0, maxAttempts = 2))
    }

    @Test fun automaticRetryStopsAtConfiguredLimit() {
        val error = classifyPlaybackError(isNetworkStream = true, hasValidatedNetwork = true)
        assertTrue(shouldAutomaticallyRetryPlayback(error, attempts = 1, maxAttempts = 2))
        assertFalse(shouldAutomaticallyRetryPlayback(error, attempts = 2, maxAttempts = 2))
    }

    @Test fun invalidRetryCountersAreRejected() {
        val error = classifyPlaybackError(isNetworkStream = true, hasValidatedNetwork = true)
        assertFalse(shouldAutomaticallyRetryPlayback(error, attempts = -1, maxAttempts = 2))
        assertFalse(shouldAutomaticallyRetryPlayback(error, attempts = 0, maxAttempts = 0))
    }
}
