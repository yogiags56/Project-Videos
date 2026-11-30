package com.meongdev.videos.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MediaPreferenceKeyPolicyTest {
    @Test fun canonicalKeyIsStable() {
        assertEquals(mediaPreferenceKey("playback_speed", "content://video/1"), mediaPreferenceKey("playback_speed", "content://video/1"))
    }

    @Test fun differentMediaHaveDifferentKeys() {
        assertNotEquals(mediaPreferenceKey("playback_speed", "content://video/1"), mediaPreferenceKey("playback_speed", "content://video/2"))
    }

    @Test fun prefixesRemainNamespaced() {
        assertNotEquals(mediaPreferenceKey("audio_track", "content://video/1"), mediaPreferenceKey("subtitle_track", "content://video/1"))
    }

    @Test fun legacyKeyRemainsAvailableForMigration() {
        assertEquals("playback_speed_${"content://video/1".hashCode()}", legacyMediaPreferenceKey("playback_speed", "content://video/1"))
    }

    @Test fun canonicalValueWinsOverLegacy() {
        assertEquals(2.0f, resolveMediaPreferenceValue(2.0f, 1.5f))
    }

    @Test fun legacyValueIsFallback() {
        assertEquals("id", resolveMediaPreferenceValue(null, "id"))
    }

    @Test fun missingValuesRemainMissing() {
        assertNull(resolveMediaPreferenceValue<String>(null, null))
    }
}
