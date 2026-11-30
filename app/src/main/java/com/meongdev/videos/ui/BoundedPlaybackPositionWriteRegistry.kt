package com.meongdev.videos.ui

import java.security.MessageDigest
import java.util.LinkedHashMap

/**
 * Bounded, process-local ticket registry for playback-position writes.
 *
 * Tickets are globally monotonic within this registry, while URI identities are stored only
 * as SHA-256 fingerprints. Eviction invalidates any pending ticket for that URI. A later
 * reopen receives a strictly newer ticket, so an old delayed callback cannot collide with it.
 *
 * Callers should serialize issue/commit operations with the persistence lock shared by writers.
 */
internal class BoundedPlaybackPositionWriteRegistry(
    private val maxEntries: Int = DEFAULT_MAX_ENTRIES
) {
    private val latestTicketByUri = LinkedHashMap<String, Long>(16, 0.75f, true)
    private var nextTicket = 0L

    init {
        require(maxEntries > 0) { "maxEntries must be greater than zero" }
    }

    @Synchronized
    fun issue(uriText: String): Long {
        check(nextTicket < Long.MAX_VALUE) { "Playback write ticket space exhausted" }
        val ticket = ++nextTicket
        latestTicketByUri[uriFingerprint(uriText)] = ticket
        while (latestTicketByUri.size > maxEntries) {
            val eldest = latestTicketByUri.entries.iterator()
            eldest.next()
            eldest.remove()
        }
        return ticket
    }

    @Synchronized
    fun shouldCommit(uriText: String, ticket: Long): Boolean =
        latestTicketByUri[uriFingerprint(uriText)] == ticket

    @Synchronized
    fun markCommitted(uriText: String, ticket: Long) {
        val key = uriFingerprint(uriText)
        if (latestTicketByUri[key] == ticket) {
            latestTicketByUri.remove(key)
        }
    }

    @Synchronized
    internal fun trackedUriCount(): Int = latestTicketByUri.size

    private fun uriFingerprint(uriText: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(uriText.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { byte -> "%02x".format(byte) }
    }

    companion object {
        const val DEFAULT_MAX_ENTRIES = 256
    }
}
