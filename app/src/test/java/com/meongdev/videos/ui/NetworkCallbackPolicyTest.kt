package com.meongdev.videos.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkCallbackPolicyTest {
    @Test
    fun activeNetworkStreamAcceptsCallback() {
        assertTrue(shouldApplyNetworkCallback(subscriptionActive = true, isNetworkStream = true))
    }

    @Test
    fun disposedSubscriptionRejectsLateCallback() {
        assertFalse(shouldApplyNetworkCallback(subscriptionActive = false, isNetworkStream = true))
    }

    @Test
    fun localMediaDoesNotAcceptNetworkCallback() {
        assertFalse(shouldApplyNetworkCallback(subscriptionActive = true, isNetworkStream = false))
    }

    @Test
    fun internetWithoutValidationIsNotUsable() {
        assertFalse(isValidatedInternet(hasInternetCapability = true, hasValidatedCapability = false))
    }

    @Test
    fun validatedInternetRequiresBothCapabilities() {
        assertTrue(isValidatedInternet(hasInternetCapability = true, hasValidatedCapability = true))
    }

    @Test
    fun validationWithoutInternetCapabilityIsRejected() {
        assertFalse(isValidatedInternet(hasInternetCapability = false, hasValidatedCapability = true))
    }
}
