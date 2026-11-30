package com.meongdev.videos.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class LifecyclePlaybackPolicyTest {
    @Test
    fun activePlaybackPausesWhenAppLeavesForeground() {
        assertEquals(
            BackgroundStopDecision(shouldPause = true, resumePending = true),
            decideBackgroundStop(isPlaying = true, isInPictureInPictureMode = false)
        )
    }

    @Test
    fun pausedPlaybackDoesNotCreateResumeRequest() {
        assertEquals(
            BackgroundStopDecision(shouldPause = false, resumePending = false),
            decideBackgroundStop(isPlaying = false, isInPictureInPictureMode = false)
        )
    }

    @Test
    fun pictureInPicturePlaybackKeepsPlaying() {
        assertEquals(
            BackgroundStopDecision(shouldPause = false, resumePending = false),
            decideBackgroundStop(isPlaying = true, isInPictureInPictureMode = true)
        )
    }

    @Test
    fun pendingPlaybackResumesWhenAudioFocusIsGranted() {
        assertEquals(
            BackgroundStartDecision(shouldResume = true, resumePending = false),
            decideBackgroundStart(resumePending = true, audioFocusGranted = true)
        )
    }

    @Test
    fun pendingPlaybackRemainsPendingWhenAudioFocusIsDenied() {
        assertEquals(
            BackgroundStartDecision(shouldResume = false, resumePending = true),
            decideBackgroundStart(resumePending = true, audioFocusGranted = false)
        )
    }

    @Test
    fun noPendingPlaybackDoesNotResumeEvenWhenAudioFocusIsGranted() {
        assertEquals(
            BackgroundStartDecision(shouldResume = false, resumePending = false),
            decideBackgroundStart(resumePending = false, audioFocusGranted = true)
        )
    }
}
