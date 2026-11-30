package com.meongdev.videos.ui

/**
 * Builds a newest-first history list. The current item is promoted, duplicates and
 * blank entries are removed, and the configured limit is always respected.
 */
internal fun mergeRecentPlaybackUris(
    existing: List<String>,
    currentUri: String,
    limit: Int = 20
): List<String> {
    if (currentUri.isBlank() || limit <= 0) return emptyList()
    return buildList {
        add(currentUri)
        existing.forEach { candidate ->
            if (size < limit && candidate.isNotBlank() && candidate != currentUri && candidate !in this) {
                add(candidate)
            }
        }
    }
}

internal fun shouldAcceptPlaybackWrite(
    incomingRevision: Long,
    latestAcceptedRevision: Long
): Boolean = incomingRevision >= latestAcceptedRevision
