package com.meongdev.videos.ui

internal data class RestorableTrack(
    val id: Int,
    val name: String?
)

internal fun normalizeTrackName(name: String?): String =
    name.orEmpty()
        .trim()
        .lowercase()
        .replace(Regex("\\s+"), " ")

internal fun findRestorableTrack(
    tracks: List<RestorableTrack>,
    savedTrackName: String?
): RestorableTrack? {
    if (savedTrackName.isNullOrBlank()) return null
    val normalizedSaved = normalizeTrackName(savedTrackName)
    val usable = tracks.filter { it.id >= 0 }
    return usable.firstOrNull { normalizeTrackName(it.name) == normalizedSaved }
        ?: savedTrackName.toIntOrNull()?.let { savedId ->
            usable.firstOrNull { it.id == savedId }
        }
}

internal fun findTrackForLanguage(
    tracks: List<RestorableTrack>,
    aliases: List<String>
): RestorableTrack? {
    if (aliases.isEmpty()) return null
    val normalizedAliases = aliases.map(::normalizeTrackName).filter(String::isNotBlank)
    return tracks.firstOrNull { track ->
        track.id >= 0 && normalizedAliases.any { alias ->
            normalizeTrackName(track.name).contains(alias)
        }
    }
}
