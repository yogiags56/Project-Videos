package com.meongdev.videos.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackPersistencePolicyTest {
    @Test fun keyIsStableForSameUri() {
        assertEquals(playbackPositionKey("content://media/video/1"), playbackPositionKey("content://media/video/1"))
    }

    @Test fun differentUrisHaveDifferentSha256Keys() {
        assertNotEquals(playbackPositionKey("content://media/video/1"), playbackPositionKey("content://media/video/2"))
    }

    @Test fun canonicalKeyContainsFullSha256Digest() {
        assertEquals(81, playbackPositionKey("https://example.test/video.mp4").length)
        assertTrue(playbackPositionKey("https://example.test/video.mp4").startsWith("position_sha256_"))
    }

    @Test fun canonicalPositionTakesPrecedenceOverLegacy() {
        assertEquals(120_000L, resolvePlaybackPosition(120_000L, 90_000L))
    }

    @Test fun legacyPositionIsUsedWhenCanonicalIsAbsent() {
        assertEquals(90_000L, resolvePlaybackPosition(null, 90_000L))
    }

    @Test fun missingOrNegativePositionsResolveSafely() {
        assertEquals(0L, resolvePlaybackPosition(null, null))
        assertEquals(0L, resolvePlaybackPosition(-50L, 90_000L))
    }
}
