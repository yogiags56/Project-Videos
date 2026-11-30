package com.meongdev.videos.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackCheckpointPolicyTest {
    @Test fun waitsUntilCheckpointInterval() {
        assertFalse(shouldWritePlaybackCheckpoint(1_999L, 0L))
        assertTrue(shouldWritePlaybackCheckpoint(2_000L, 0L))
    }

    @Test fun invalidOrReversedClockWritesSafely() {
        assertTrue(shouldWritePlaybackCheckpoint(10L, -1L))
        assertTrue(shouldWritePlaybackCheckpoint(5L, 10L))
    }

    @Test fun nonPositiveIntervalAllowsCheckpoint() {
        assertTrue(shouldWritePlaybackCheckpoint(1L, 1L, 0L))
    }

    @Test fun customIntervalIsHonored() {
        assertFalse(shouldWritePlaybackCheckpoint(499L, 0L, 500L))
        assertTrue(shouldWritePlaybackCheckpoint(500L, 0L, 500L))
    }
}
