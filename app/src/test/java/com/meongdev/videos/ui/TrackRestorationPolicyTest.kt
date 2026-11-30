package com.meongdev.videos.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TrackRestorationPolicyTest {
    private val tracks = listOf(
        RestorableTrack(2, "English (Stereo)"),
        RestorableTrack(7, "Bahasa Indonesia"),
        RestorableTrack(11, "日本語"),
        RestorableTrack(-1, "Disable")
    )

    @Test fun restoresByNormalizedNameWhenTrackIdsChange() {
        val restored = findRestorableTrack(listOf(RestorableTrack(19, "  ENGLISH (STEREO)  ")), "English (Stereo)")
        assertEquals(19, restored?.id)
    }

    @Test fun fallsBackToLegacyNumericTrackId() {
        assertEquals(7, findRestorableTrack(tracks, "7")?.id)
    }

    @Test fun ignoresUnavailableTrackIds() {
        assertNull(findRestorableTrack(listOf(RestorableTrack(-1, "English")), "English"))
    }

    @Test fun selectsPreferredLanguageByAlias() {
        assertEquals(7, findTrackForLanguage(tracks, listOf("indonesian", "bahasa indonesia", "indo"))?.id)
    }

    @Test fun selectsJapaneseTrackByNativeName() {
        assertEquals(11, findTrackForLanguage(tracks, listOf("japanese", "日本語", "jpn"))?.id)
    }

    @Test fun missingLanguageDoesNotSelectArbitraryTrack() {
        assertNull(findTrackForLanguage(tracks, listOf("arabic", "العربية")))
    }

    @Test fun emptyAliasesDoNotSelectAnyTrack() {
        assertNull(findTrackForLanguage(tracks, emptyList()))
    }
}
