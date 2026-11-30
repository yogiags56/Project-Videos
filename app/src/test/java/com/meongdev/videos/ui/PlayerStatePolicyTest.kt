package com.meongdev.videos.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class PlayerStatePolicyTest {
    @Test fun openRequestMovesIdleToOpening() {
        assertEquals(PlayerPlaybackState.OPENING, reducePlayerPlaybackState(PlayerPlaybackState.IDLE, PlayerPlaybackEvent.OPEN_REQUESTED))
    }

    @Test fun playingEventMovesOpeningToPlaying() {
        assertEquals(PlayerPlaybackState.PLAYING, reducePlayerPlaybackState(PlayerPlaybackState.OPENING, PlayerPlaybackEvent.PLAYING))
    }

    @Test fun pauseEventMovesPlayingToPaused() {
        assertEquals(PlayerPlaybackState.PAUSED, reducePlayerPlaybackState(PlayerPlaybackState.PLAYING, PlayerPlaybackEvent.PAUSED))
    }

    @Test fun bufferingOnlyReplacesActiveOrOpeningStates() {
        assertEquals(PlayerPlaybackState.BUFFERING, reducePlayerPlaybackState(PlayerPlaybackState.PLAYING, PlayerPlaybackEvent.BUFFERING))
        assertEquals(PlayerPlaybackState.PAUSED, reducePlayerPlaybackState(PlayerPlaybackState.PAUSED, PlayerPlaybackEvent.BUFFERING))
    }

    @Test fun bufferingFinishedReturnsToPlaying() {
        assertEquals(PlayerPlaybackState.PLAYING, reducePlayerPlaybackState(PlayerPlaybackState.BUFFERING, PlayerPlaybackEvent.BUFFERING_FINISHED))
    }

    @Test fun endAndFailureHaveDistinctTerminalStates() {
        assertEquals(PlayerPlaybackState.ENDED, reducePlayerPlaybackState(PlayerPlaybackState.PLAYING, PlayerPlaybackEvent.END_REACHED))
        assertEquals(PlayerPlaybackState.ERROR, reducePlayerPlaybackState(PlayerPlaybackState.OPENING, PlayerPlaybackEvent.FAILURE))
    }

    @Test fun retryCanMoveStoppedOrErrorBackToOpening() {
        assertEquals(PlayerPlaybackState.OPENING, reducePlayerPlaybackState(PlayerPlaybackState.STOPPED, PlayerPlaybackEvent.OPEN_REQUESTED))
        assertEquals(PlayerPlaybackState.OPENING, reducePlayerPlaybackState(PlayerPlaybackState.ERROR, PlayerPlaybackEvent.OPEN_REQUESTED))
    }

    @Test fun releasedStateCannotBeResurrectedByLateNativeCallbacks() {
        assertEquals(PlayerPlaybackState.RELEASED, reducePlayerPlaybackState(PlayerPlaybackState.RELEASED, PlayerPlaybackEvent.PLAYING))
        assertEquals(PlayerPlaybackState.RELEASED, reducePlayerPlaybackState(PlayerPlaybackState.RELEASED, PlayerPlaybackEvent.OPEN_REQUESTED))
    }

    @Test fun stopAndReleaseTransitionsAreExplicit() {
        assertEquals(PlayerPlaybackState.STOPPED, reducePlayerPlaybackState(PlayerPlaybackState.PLAYING, PlayerPlaybackEvent.STOPPED))
        assertEquals(PlayerPlaybackState.RELEASED, reducePlayerPlaybackState(PlayerPlaybackState.STOPPED, PlayerPlaybackEvent.RELEASED))
    }
}
