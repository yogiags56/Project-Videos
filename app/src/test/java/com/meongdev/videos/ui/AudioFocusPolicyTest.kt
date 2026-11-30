package com.meongdev.videos.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class AudioFocusPolicyTest {
    @Test
    fun permanentFocusLossPausesAndClearsResumeIntent() {
        assertEquals(
            AudioFocusDecision(shouldPause = true, resumePending = false),
            decideAudioFocusChange(AudioFocusEvent.LOSS, isPlaying = true, resumePending = true)
        )
    }

    @Test
    fun transientFocusLossRemembersOnlyActivePlayback() {
        assertEquals(
            AudioFocusDecision(shouldPause = true, resumePending = true),
            decideAudioFocusChange(AudioFocusEvent.LOSS_TRANSIENT, isPlaying = true, resumePending = false)
        )
    }

    @Test
    fun transientFocusLossDoesNotScheduleResumeWhenAlreadyPaused() {
        assertEquals(
            AudioFocusDecision(shouldPause = false, resumePending = false),
            decideAudioFocusChange(AudioFocusEvent.LOSS_TRANSIENT, isPlaying = false, resumePending = false)
        )
    }

    @Test
    fun duckingReducesVolumeWithoutPausing() {
        assertEquals(
            AudioFocusDecision(resumePending = true, volumePercent = 30),
            decideAudioFocusChange(AudioFocusEvent.LOSS_TRANSIENT_CAN_DUCK, isPlaying = true, resumePending = true)
        )
    }

    @Test
    fun focusGainResumesOnlyWhenTransientLossWasPending() {
        assertEquals(
            AudioFocusDecision(shouldResume = true, resumePending = false),
            decideAudioFocusChange(AudioFocusEvent.GAIN, isPlaying = false, resumePending = true)
        )
    }

    @Test
    fun focusGainDoesNotStartPlaybackWithoutPendingIntent() {
        assertEquals(
            AudioFocusDecision(shouldResume = false, resumePending = false),
            decideAudioFocusChange(AudioFocusEvent.GAIN, isPlaying = false, resumePending = false)
        )
    }

    @Test
    fun headsetDisconnectPausesActivePlaybackWithoutResumeIntent() {
        assertEquals(
            NoisyOutputDecision(shouldPause = true),
            decideNoisyOutput(isPlaying = true)
        )
    }

    @Test
    fun headsetDisconnectDoesNothingWhenAlreadyPaused() {
        assertEquals(
            NoisyOutputDecision(shouldPause = false),
            decideNoisyOutput(isPlaying = false)
        )
    }
}
