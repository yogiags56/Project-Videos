package com.meongdev.videos.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SubtitleResourceOwnershipTest {
    @Test fun replacingPersistedSubtitleReleasesPreviousGrant() {
        assertTrue(
            shouldReleaseReplacedSubtitleGrant(
                previousUri = "content://provider/subtitle/old",
                replacementUri = "content://provider/subtitle/new",
                replacementAccepted = true,
                replacementPersisted = true
            )
        )
    }

    @Test fun sameSubtitleUriKeepsItsGrant() {
        assertFalse(
            shouldReleaseReplacedSubtitleGrant(
                previousUri = "content://provider/subtitle/same",
                replacementUri = "content://provider/subtitle/same",
                replacementAccepted = true,
                replacementPersisted = true
            )
        )
    }

    @Test fun rejectedReplacementDoesNotReleasePreviousGrant() {
        assertFalse(
            shouldReleaseReplacedSubtitleGrant(
                previousUri = "content://provider/subtitle/old",
                replacementUri = "content://provider/subtitle/new",
                replacementAccepted = false,
                replacementPersisted = true
            )
        )
    }

    @Test fun nonPersistableReplacementDoesNotReleasePreviousGrant() {
        assertFalse(
            shouldReleaseReplacedSubtitleGrant(
                previousUri = "content://provider/subtitle/old",
                replacementUri = "content://provider/subtitle/new",
                replacementAccepted = true,
                replacementPersisted = false
            )
        )
    }

    @Test fun missingPreviousUriDoesNotTriggerRelease() {
        assertFalse(
            shouldReleaseReplacedSubtitleGrant(
                previousUri = null,
                replacementUri = "content://provider/subtitle/new",
                replacementAccepted = true,
                replacementPersisted = true
            )
        )
    }
}
