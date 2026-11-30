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

    @Test
    fun cleanupContinuesAfterAnActionThrows() {
        val completed = mutableListOf<String>()

        runCleanupActions(
            { completed += "checkpoint"; throw IllegalStateException("disk unavailable") },
            { completed += "stop" },
            { completed += "release-player" }
        )

        assertEquals(listOf("checkpoint", "stop", "release-player"), completed)
    }

    @Test
    fun cleanupRunsAllActionsInOrderWhenNoneThrow() {
        val completed = mutableListOf<Int>()

        runCleanupActions(
            { completed += 1 },
            { completed += 2 },
            { completed += 3 }
        )

        assertEquals(listOf(1, 2, 3), completed)
    }

    @Test
    fun cleanupWithNoActionsIsSafe() {
        runCleanupActions()
    }
}
