package com.meongdev.videos.ui

/** Guards callback-driven UI updates against disposed subscriptions and local media. */
internal fun shouldApplyNetworkCallback(
    subscriptionActive: Boolean,
    isNetworkStream: Boolean
): Boolean = subscriptionActive && isNetworkStream

/** A network is considered usable only after Android validates internet access. */
internal fun isValidatedInternet(
    hasInternetCapability: Boolean,
    hasValidatedCapability: Boolean
): Boolean = hasInternetCapability && hasValidatedCapability
