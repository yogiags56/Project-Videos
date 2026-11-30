package com.meongdev.videos.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackPositionPolicyTest {
    @Test
    fun seekableVideoKeepsPositivePosition() {
        assertEquals(42_500L, normalizeResumePosition(isSeekable = true, positionMs = 42_500L))
    }

    @Test
    fun seekableVideoClampsNegativePositionToZero() {
        assertEquals(0L, normalizeResumePosition(isSeekable = true, positionMs = -1L))
    }

    @Test
    fun nonSeekableLiveStreamAlwaysReturnsZero() {
        assertEquals(0L, normalizeResumePosition(isSeekable = false, positionMs = 900_000L))
    }

    @Test
    fun nonSeekableStreamIgnoresNegativePosition() {
        assertEquals(0L, normalizeResumePosition(isSeekable = false, positionMs = -500L))
    }

    @Test
    fun seekableVideoAllowsZeroPosition() {
        assertEquals(0L, normalizeResumePosition(isSeekable = true, positionMs = 0L))
    }
}
