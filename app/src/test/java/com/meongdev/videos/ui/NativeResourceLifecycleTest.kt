package com.meongdev.videos.ui

import java.util.concurrent.atomic.AtomicBoolean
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
}
