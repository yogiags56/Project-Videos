package com.meongdev.videos.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BoundedPlaybackPositionWriteRegistryTest {
    @Test fun registryNeverExceedsConfiguredCapacity() {
        val registry = BoundedPlaybackPositionWriteRegistry(maxEntries = 3)
        repeat(20) { registry.issue("content://media/video-$it") }
        assertEquals(3, registry.trackedUriCount())
    }

    @Test fun evictionRejectsDelayedTicketForEvictedUri() {
        val registry = BoundedPlaybackPositionWriteRegistry(maxEntries = 2)
        val oldA = registry.issue("content://media/A")
        registry.issue("content://media/B")
        registry.issue("content://media/C")

        assertFalse(registry.shouldCommit("content://media/A", oldA))
        assertEquals(2, registry.trackedUriCount())
    }

    @Test fun reopeningEvictedUriGetsNewTicketAndRejectsOldCallback() {
        val registry = BoundedPlaybackPositionWriteRegistry(maxEntries = 1)
        val oldTicket = registry.issue("content://media/A")
        registry.issue("content://media/B")
        val reopenedTicket = registry.issue("content://media/A")

        assertTrue(reopenedTicket > oldTicket)
        assertFalse(registry.shouldCommit("content://media/A", oldTicket))
        assertTrue(registry.shouldCommit("content://media/A", reopenedTicket))
    }

    @Test fun committedTicketCannotBeReused() {
        val registry = BoundedPlaybackPositionWriteRegistry()
        val ticket = registry.issue("content://media/A")

        assertTrue(registry.shouldCommit("content://media/A", ticket))
        registry.markCommitted("content://media/A", ticket)
        assertFalse(registry.shouldCommit("content://media/A", ticket))
    }

    @Test fun newerTicketInvalidatesOlderPendingWriteForSameUri() {
        val registry = BoundedPlaybackPositionWriteRegistry()
        val oldTicket = registry.issue("content://media/A")
        val newTicket = registry.issue("content://media/A")

        assertFalse(registry.shouldCommit("content://media/A", oldTicket))
        assertTrue(registry.shouldCommit("content://media/A", newTicket))
    }

    @Test fun markingOldTicketDoesNotRemoveNewerTicket() {
        val registry = BoundedPlaybackPositionWriteRegistry()
        val oldTicket = registry.issue("content://media/A")
        val newTicket = registry.issue("content://media/A")

        registry.markCommitted("content://media/A", oldTicket)

        assertTrue(registry.shouldCommit("content://media/A", newTicket))
    }

    @Test fun differentUrisHaveIndependentLatestTickets() {
        val registry = BoundedPlaybackPositionWriteRegistry()
        val a = registry.issue("content://media/A")
        val b = registry.issue("content://media/B")

        assertTrue(registry.shouldCommit("content://media/A", a))
        assertTrue(registry.shouldCommit("content://media/B", b))
    }
}
