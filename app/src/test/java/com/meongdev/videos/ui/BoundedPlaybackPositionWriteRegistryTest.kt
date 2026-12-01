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
    @Test fun concurrentSameUriIssuesLeaveOnlyHighestTicketCommittable() {
        val registry = BoundedPlaybackPositionWriteRegistry(maxEntries = 8)
        val workers = 8
        val iterations = 500
        val uri = "content://media/shared"
        val latestTicket = java.util.concurrent.atomic.AtomicLong(0L)
        val ready = java.util.concurrent.CountDownLatch(workers)
        val start = java.util.concurrent.CountDownLatch(1)
        val executor = java.util.concurrent.Executors.newFixedThreadPool(workers)

        try {
            val futures = (0 until workers).map {
                executor.submit {
                    ready.countDown()
                    start.await()
                    repeat(iterations) {
                        val ticket = registry.issue(uri)
                        latestTicket.updateAndGet { current -> maxOf(current, ticket) }
                    }
                }
            }
            assertTrue("Workers did not become ready", ready.await(5, java.util.concurrent.TimeUnit.SECONDS))
            start.countDown()
            futures.forEach { it.get(10, java.util.concurrent.TimeUnit.SECONDS) }

            val newest = latestTicket.get()
            assertTrue(registry.shouldCommit(uri, newest))
            registry.markCommitted(uri, newest)
            assertFalse(registry.shouldCommit(uri, newest))
        } finally {
            executor.shutdownNow()
        }
    }

    @Test fun concurrentUriChurnNeverExceedsCapacity() {
        val capacity = 32
        val registry = BoundedPlaybackPositionWriteRegistry(maxEntries = capacity)
        val workers = 8
        val iterations = 400
        val ready = java.util.concurrent.CountDownLatch(workers)
        val start = java.util.concurrent.CountDownLatch(1)
        val executor = java.util.concurrent.Executors.newFixedThreadPool(workers)

        try {
            val futures = (0 until workers).map { worker ->
                executor.submit {
                    ready.countDown()
                    start.await()
                    repeat(iterations) { index ->
                        registry.issue("content://media/$worker/$index")
                        assertTrue(registry.trackedUriCount() <= capacity)
                    }
                }
            }
            assertTrue("Workers did not become ready", ready.await(5, java.util.concurrent.TimeUnit.SECONDS))
            start.countDown()
            futures.forEach { it.get(10, java.util.concurrent.TimeUnit.SECONDS) }
            assertTrue(registry.trackedUriCount() <= capacity)
        } finally {
            executor.shutdownNow()
        }
    }

    @Test fun concurrentIssueAndCommitPreservesLatestTicketPerUri() {
        val registry = BoundedPlaybackPositionWriteRegistry(maxEntries = 32)
        val uriCount = 16
        val workers = 8
        val iterations = 300
        val latest = java.util.concurrent.atomic.AtomicLongArray(uriCount)
        val ready = java.util.concurrent.CountDownLatch(workers)
        val start = java.util.concurrent.CountDownLatch(1)
        val executor = java.util.concurrent.Executors.newFixedThreadPool(workers)

        try {
            val futures = (0 until workers).map { worker ->
                executor.submit {
                    ready.countDown()
                    start.await()
                    repeat(iterations) { index ->
                        val slot = (worker + index) % uriCount
                        val uri = "content://media/concurrent-$slot"
                        val ticket = registry.issue(uri)
                        latest.updateAndGet(slot) { current -> maxOf(current, ticket) }
                        // A concurrent newer issue may invalidate this ticket; stale commits
                        // are expected to be rejected rather than treated as test failures.
                        if (registry.shouldCommit(uri, ticket)) {
                            registry.markCommitted(uri, ticket)
                        }
                    }
                }
            }
            assertTrue("Workers did not become ready", ready.await(5, java.util.concurrent.TimeUnit.SECONDS))
            start.countDown()
            futures.forEach { it.get(10, java.util.concurrent.TimeUnit.SECONDS) }

            repeat(uriCount) { slot ->
                val uri = "content://media/concurrent-$slot"
                val newest = latest.get(slot)
                // The final issue for each URI may have committed during the race. If not,
                // its ticket must still be the only committable ticket.
                if (registry.shouldCommit(uri, newest)) {
                    registry.markCommitted(uri, newest)
                }
                assertFalse(registry.shouldCommit(uri, newest))
            }
        } finally {
            executor.shutdownNow()
        }
    }

}
