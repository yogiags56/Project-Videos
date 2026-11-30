package com.meongdev.videos.ui

import java.util.concurrent.atomic.AtomicBoolean

/**
 * Grants exactly one caller ownership of native teardown for a player instance.
 * The gate must be created per MediaPlayer/LibVLC pair and never reused.
 */
internal fun claimNativeResourceRelease(releaseGate: AtomicBoolean): Boolean =
    releaseGate.compareAndSet(false, true)
