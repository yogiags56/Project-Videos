package com.meongdev.videos.ui

import java.security.MessageDigest

/** Stable, collision-resistant preference key for one exact media URI. */
internal fun playbackPositionKey(uri: String): String {
    val digest = MessageDigest.getInstance("SHA-256")
        .digest(uri.toByteArray(Charsets.UTF_8))
    val hex = buildString(digest.size * 2) {
        digest.forEach { byte -> append("%02x".format(byte.toInt() and 0xff)) }
    }
    return "position_sha256_$hex"
}

/** Previous releases used String.hashCode(); retain it only for one-time migration. */
internal fun legacyPlaybackPositionKey(uri: String): String =
    "position_${uri.hashCode()}"

internal fun resolvePlaybackPosition(
    canonicalPosition: Long?,
    legacyPosition: Long?
): Long = (canonicalPosition ?: legacyPosition ?: 0L).coerceAtLeast(0L)
