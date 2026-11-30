package com.meongdev.videos.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackPersistenceRacePolicyTest {
    @Test fun currentMediaIsPromotedToFront() {
        assertEquals(listOf("c", "a", "b"), mergeRecentPlaybackUris(listOf("a", "b", "c"), "c"))
    }

    @Test fun duplicateAndBlankEntriesAreRemoved() {
        assertEquals(listOf("current", "old"), mergeRecentPlaybackUris(listOf("", "old", "current", "old"), "current"))
    }

    @Test fun historyLimitIsRespected() {
        assertEquals(listOf("new", "a", "b"), mergeRecentPlaybackUris(listOf("a", "b", "c"), "new", 3))
    }

    @Test fun invalidCurrentUriOrLimitReturnsEmptyHistory() {
        assertTrue(mergeRecentPlaybackUris(listOf("a"), "").isEmpty())
        assertTrue(mergeRecentPlaybackUris(listOf("a"), "new", 0).isEmpty())
    }

    @Test fun newerWriteRevisionWins() {
        assertTrue(shouldAcceptPlaybackWrite(12L, 11L))
        assertTrue(shouldAcceptPlaybackWrite(12L, 12L))
        assertFalse(shouldAcceptPlaybackWrite(10L, 11L))
    }

    @Test fun firstWriteIsAccepted() {
        assertTrue(shouldAcceptPlaybackWrite(1L, Long.MIN_VALUE))
    }
}
