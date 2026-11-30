package com.meongdev.videos.ui

internal enum class PlaybackErrorKind {
    NETWORK_UNAVAILABLE,
    STREAM_FAILED,
    LOCAL_MEDIA_UNPLAYABLE
}

internal data class PlaybackErrorInfo(
    val kind: PlaybackErrorKind,
    val message: String,
    val allowsAutomaticRetry: Boolean
)

internal fun classifyPlaybackError(
    isNetworkStream: Boolean,
    hasValidatedNetwork: Boolean
): PlaybackErrorInfo = when {
    !isNetworkStream -> PlaybackErrorInfo(
        kind = PlaybackErrorKind.LOCAL_MEDIA_UNPLAYABLE,
        message = "Video tidak dapat diputar. Periksa file atau format/codec yang didukung.",
        allowsAutomaticRetry = false
    )
    !hasValidatedNetwork -> PlaybackErrorInfo(
        kind = PlaybackErrorKind.NETWORK_UNAVAILABLE,
        message = "Koneksi internet belum tersedia atau belum tervalidasi. Periksa jaringan lalu coba lagi.",
        allowsAutomaticRetry = false
    )
    else -> PlaybackErrorInfo(
        kind = PlaybackErrorKind.STREAM_FAILED,
        message = "Streaming gagal. Periksa URL, ketersediaan server, atau kompatibilitas stream.",
        allowsAutomaticRetry = true
    )
}

internal fun shouldAutomaticallyRetryPlayback(
    error: PlaybackErrorInfo,
    attempts: Int,
    maxAttempts: Int
): Boolean = error.allowsAutomaticRetry && attempts in 0 until maxAttempts
