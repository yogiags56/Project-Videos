package com.meongdev.videos.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StreamingRetryStatePolicyTest {
    private fun valid(
        request: Int = 4,
        current: Int = 4,
        stream: Boolean = true,
        network: Boolean = true,
        error: Boolean = true,
        released: Boolean = false
    ) = isRetryRequestCurrent(request, current, stream, network, error, released)

    @Test fun currentNetworkErrorCanRetry() {
        assertTrue(valid())
    }

    @Test fun staleGenerationCannotRetryAfterPlaybackIntentChanges() {
        assertFalse(valid(request = 4, current = 5))
    }

    @Test fun localMediaCannotUseStreamingRetry() {
        assertFalse(valid(stream = false))
    }

    @Test fun unavailableNetworkCannotRetry() {
        assertFalse(valid(network = false))
    }

    @Test fun clearedErrorCannotRetry() {
        assertFalse(valid(error = false))
    }

    @Test fun releasedPlayerCannotRetry() {
        assertFalse(valid(released = true))
    }
}
