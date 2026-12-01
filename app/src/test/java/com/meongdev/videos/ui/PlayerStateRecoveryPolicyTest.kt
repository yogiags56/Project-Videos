package com.meongdev.videos.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerStateRecoveryPolicyTest {
    private fun snapshot(
        state: PlayerPlaybackState = PlayerPlaybackState.PLAYING,
        generation: Int = 4,
        wasPlaying: Boolean = true,
        position: Long = 12_000L
    ) = PlayerRecoverySnapshot(generation, state, position, wasPlaying)

    @Test fun rejectsCallbacksFromOldMediaGeneration() {
        assertFalse(shouldAcceptPlayerCallback(3, 4, false))
    }

    @Test fun acceptsCurrentCallbacksUntilRelease() {
        assertTrue(shouldAcceptPlayerCallback(4, 4, false))
        assertFalse(shouldAcceptPlayerCallback(4, 4, true))
    }

    @Test fun resumesPreviouslyPlayingMediaWhenFocusGranted() {
        assertTrue(shouldResumeRecoveredPlayback(snapshot(), 4, true, false))
    }

    @Test fun doesNotResumePausedOrEndedMedia() {
        assertFalse(shouldResumeRecoveredPlayback(snapshot(state = PlayerPlaybackState.PAUSED), 4, true, false))
        assertFalse(shouldResumeRecoveredPlayback(snapshot(state = PlayerPlaybackState.ENDED), 4, true, false))
    }

    @Test fun doesNotResumeWithoutFocusOrAfterGenerationChange() {
        assertFalse(shouldResumeRecoveredPlayback(snapshot(), 4, false, false))
        assertFalse(shouldResumeRecoveredPlayback(snapshot(), 5, true, false))
    }

    @Test fun doesNotAutoResumeInPictureInPictureMode() {
        assertFalse(shouldResumeRecoveredPlayback(snapshot(), 4, true, true))
    }

    @Test fun recoveryStateMatrixOnlyResumesPlayingOrBufferingSnapshots() {
        val resumableStates = setOf(
            PlayerPlaybackState.PLAYING,
            PlayerPlaybackState.BUFFERING
        )
        PlayerPlaybackState.values().forEach { state ->
            assertEquals(
                "Unexpected recovery decision for state $state",
                state in resumableStates,
                shouldResumeRecoveredPlayback(
                    snapshot(state = state),
                    currentGeneration = 4,
                    audioFocusGranted = true,
                    isInPictureInPictureMode = false
                )
            )
        }
    }

    @Test fun recoveryNeverResumesWhenSnapshotSaysPlaybackWasNotActive() {
        listOf(PlayerPlaybackState.PLAYING, PlayerPlaybackState.BUFFERING).forEach { state ->
            assertFalse(
                shouldResumeRecoveredPlayback(
                    snapshot(state = state, wasPlaying = false),
                    currentGeneration = 4,
                    audioFocusGranted = true,
                    isInPictureInPictureMode = false
                )
            )
        }
    }

    @Test fun clampsRecoveryPositionToValidDuration() {
        assertEquals(9_999L, normalizeRecoveryPosition(20_000L, 10_000L))
        assertEquals(0L, normalizeRecoveryPosition(-5L, 10_000L))
        assertEquals(0L, normalizeRecoveryPosition(2_000L, 0L))
    }
}
