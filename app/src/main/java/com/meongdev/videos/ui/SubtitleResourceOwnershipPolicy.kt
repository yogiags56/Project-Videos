package com.meongdev.videos.ui

/** Release the old persisted grant only after the replacement is accepted and persisted. */
internal fun shouldReleaseReplacedSubtitleGrant(
    previousUri: String?,
    replacementUri: String,
    replacementAccepted: Boolean,
    replacementPersisted: Boolean
): Boolean =
    replacementAccepted &&
        replacementPersisted &&
        !previousUri.isNullOrBlank() &&
        previousUri != replacementUri
