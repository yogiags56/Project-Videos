package com.meongdev.videos.ui

import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NativeResourceLifecycleTest {
    @Test
    fun firstTeardownClaimsNativeRelease() {
        assertTrue(claimNativeResourceRelease(AtomicBoolean(false)))
    }

    @Test
    fun repeatedTeardownCannotClaimReleaseTwice() {
        val gate = AtomicBoolean(false)
        assertTrue(claimNativeResourceRelease(gate))
        assertFalse(claimNativeResourceRelease(gate))
        assertFalse(claimNativeResourceRelease(gate))
    }

    @Test
    fun alreadyReleasedPairCannotBeClaimedAgain() {
        assertFalse(claimNativeResourceRelease(AtomicBoolean(true)))
    }

    @Test
    fun concurrentTeardownAttemptsGrantExactlyOneReleaseOwner() {
        val gate = AtomicBoolean(false)
        val winners = AtomicInteger(0)
        val workers = 32
        val ready = CountDownLatch(workers)
        val start = CountDownLatch(1)
        val executor = Executors.newFixedThreadPool(workers)

        try {
            val tasks = (0 until workers).map {
                executor.submit {
                    ready.countDown()
                    check(start.await(5, TimeUnit.SECONDS))
                    if (claimNativeResourceRelease(gate)) {
                        winners.incrementAndGet()
                    }
                }
            }

            assertTrue("Workers did not become ready", ready.await(5, TimeUnit.SECONDS))
            start.countDown()
            tasks.forEach { it.get(5, TimeUnit.SECONDS) }

            assertEquals(1, winners.get())
            assertTrue(gate.get())
        } finally {
            start.countDown()
            executor.shutdownNow()
            assertTrue("Executor did not terminate", executor.awaitTermination(5, TimeUnit.SECONDS))
        }
    }

    @Test
    fun independentPlayerPairsEachReceiveOneReleaseOwner() {
        repeat(1_000) {
            val gate = AtomicBoolean(false)
            assertTrue(claimNativeResourceRelease(gate))
            assertFalse(claimNativeResourceRelease(gate))
        }
    }
}
