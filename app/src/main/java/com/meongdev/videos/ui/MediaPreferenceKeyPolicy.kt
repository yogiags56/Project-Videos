package com.meongdev.videos.ui

import android.content.SharedPreferences
import java.security.MessageDigest

internal fun mediaPreferenceKey(prefix: String, uri: String): String =
    "${prefix}_${playbackPositionKey(uri).substringAfter("position_sha256_")}"

internal fun legacyMediaPreferenceKey(prefix: String, uri: String): String =
    "${prefix}_${uri.hashCode()}"

internal fun <T> resolveMediaPreferenceValue(canonical: T?, legacy: T?): T? =
    canonical ?: legacy

internal fun getStringMediaPreference(
    preferences: SharedPreferences, prefix: String, uri: String, default: String?
): String? = resolveMediaPreferenceValue(
    preferences.getString(mediaPreferenceKey(prefix, uri), null),
    preferences.getString(legacyMediaPreferenceKey(prefix, uri), default)
)

internal fun getIntMediaPreference(
    preferences: SharedPreferences, prefix: String, uri: String, default: Int
): Int = resolveMediaPreferenceValue(
    if (preferences.contains(mediaPreferenceKey(prefix, uri))) preferences.getInt(mediaPreferenceKey(prefix, uri), default) else null,
    if (preferences.contains(legacyMediaPreferenceKey(prefix, uri))) preferences.getInt(legacyMediaPreferenceKey(prefix, uri), default) else null
) ?: default

internal fun getLongMediaPreference(
    preferences: SharedPreferences, prefix: String, uri: String, default: Long
): Long = resolveMediaPreferenceValue(
    if (preferences.contains(mediaPreferenceKey(prefix, uri))) preferences.getLong(mediaPreferenceKey(prefix, uri), default) else null,
    if (preferences.contains(legacyMediaPreferenceKey(prefix, uri))) preferences.getLong(legacyMediaPreferenceKey(prefix, uri), default) else null
) ?: default

internal fun getFloatMediaPreference(
    preferences: SharedPreferences, prefix: String, uri: String, default: Float
): Float = resolveMediaPreferenceValue(
    if (preferences.contains(mediaPreferenceKey(prefix, uri))) preferences.getFloat(mediaPreferenceKey(prefix, uri), default) else null,
    if (preferences.contains(legacyMediaPreferenceKey(prefix, uri))) preferences.getFloat(legacyMediaPreferenceKey(prefix, uri), default) else null
) ?: default

internal fun migrateLegacyMediaPreferences(
    preferences: SharedPreferences,
    uri: String,
    prefixes: List<String>
) {
    val editor = preferences.edit()
    var changed = false
    prefixes.forEach { prefix ->
        val legacyKey = legacyMediaPreferenceKey(prefix, uri)
        val canonicalKey = mediaPreferenceKey(prefix, uri)
        val oldValue = preferences.all[legacyKey]
        if (oldValue != null) {
            if (!preferences.contains(canonicalKey)) {
                when (oldValue) {
                    is String -> editor.putString(canonicalKey, oldValue)
                    is Int -> editor.putInt(canonicalKey, oldValue)
                    is Long -> editor.putLong(canonicalKey, oldValue)
                    is Float -> editor.putFloat(canonicalKey, oldValue)
                    is Boolean -> editor.putBoolean(canonicalKey, oldValue)
                    else -> Unit
                }
            }
            editor.remove(legacyKey)
            changed = true
        }
    }
    if (changed) editor.apply()
}
