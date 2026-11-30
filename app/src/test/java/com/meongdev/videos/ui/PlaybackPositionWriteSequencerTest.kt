package com.meongdev.videos.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackPositionWriteSequencerTest {
    @Test fun newerSampleInvalidatesOlderPendingWrite() {
        val sequencer = PlaybackPositionWriteSequencer()
        val old = sequencer.issue()
        val newest = sequencer.issue()
        assertFalse(sequencer.shouldCommit(old))
        assertTrue(sequencer.shouldCommit(newest))
    }

    @Test fun committedTicketCannotBeReused() {
        val sequencer = PlaybackPositionWriteSequencer()
        val ticket = sequencer.issue()
        assertTrue(sequencer.shouldCommit(ticket))
        sequencer.markCommitted(ticket)
        assertFalse(sequencer.shouldCommit(ticket))
    }

    @Test fun laterTicketCanCommitAfterPreviousCommit() {
        val sequencer = PlaybackPositionWriteSequencer()
        val first = sequencer.issue()
        assertTrue(sequencer.shouldCommit(first))
        sequencer.markCommitted(first)
        val second = sequencer.issue()
        assertTrue(sequencer.shouldCommit(second))
    }

    @Test fun ticketFromOldSampleIsRejectedEvenIfSubmittedLate() {
        val sequencer = PlaybackPositionWriteSequencer()
        val firstSample = sequencer.issue()
        val secondSample = sequencer.issue()
        assertTrue(sequencer.shouldCommit(secondSample))
        sequencer.markCommitted(secondSample)
        assertFalse(sequencer.shouldCommit(firstSample))
    }
}
