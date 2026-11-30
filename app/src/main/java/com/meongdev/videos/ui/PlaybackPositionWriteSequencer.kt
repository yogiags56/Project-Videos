package com.meongdev.videos.ui

/**
 * Issues monotonically increasing write tickets at the point a playback position is sampled.
 * Only the newest issued ticket may commit, preventing delayed older samples from overwriting it.
 */
internal class PlaybackPositionWriteSequencer {
    private var issued = 0L
    private var committed = 0L

    @Synchronized
    fun issue(): Long {
        issued += 1L
        return issued
    }

    @Synchronized
    fun shouldCommit(ticket: Long): Boolean =
        ticket > committed && ticket == issued

    @Synchronized
    fun markCommitted(ticket: Long) {
        if (ticket == issued && ticket > committed) committed = ticket
    }
}
