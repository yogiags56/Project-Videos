package com.meongdev.videos.ui

import android.net.Uri
import android.content.res.AssetFileDescriptor
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import java.util.concurrent.atomic.AtomicBoolean
import android.app.Activity
import android.app.PictureInPictureParams
import android.content.pm.ActivityInfo
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Rational
import android.util.Log
import android.content.Context
import android.content.BroadcastReceiver
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.media.AudioFocusRequest
import android.media.AudioAttributes
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.Divider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.videolan.libvlc.LibVLC
import org.videolan.libvlc.Media
import org.videolan.libvlc.MediaPlayer
import org.videolan.libvlc.interfaces.IMedia
import org.videolan.libvlc.util.VLCVideoLayout

private fun describeLibVlcPlayerState(state: Int): String = when (state) {
    0 -> "NothingSpecial"
    1 -> "Opening"
    2 -> "Buffering"
    3 -> "Playing"
    4 -> "Paused"
    5 -> "Stopped"
    6 -> "Ended"
    7 -> "Error"
    else -> "Unknown"
}

private fun MediaPlayer.safeResumePosition(): Long = runCatching {
    normalizeResumePosition(isSeekable, time)
}.getOrDefault(0L)

private object PlaybackPersistenceLock {
    val monitor = Any()
}

private object PlaybackPositionWriteRegistry {
    // Keep only a bounded number of in-flight URI fingerprints. Tickets are globally monotonic,
    // so eviction invalidates delayed callbacks without allowing a reopened URI to reuse a ticket.
    private val registry = BoundedPlaybackPositionWriteRegistry()

    fun issue(uriText: String): Long = synchronized(PlaybackPersistenceLock.monitor) {
        registry.issue(uriText)
    }

    fun shouldCommit(uriText: String, ticket: Long): Boolean =
        registry.shouldCommit(uriText, ticket)

    fun markCommitted(uriText: String, ticket: Long) {
        registry.markCommitted(uriText, ticket)
    }
}

private fun savePlaybackPositionOnly(
    preferences: android.content.SharedPreferences,
    uriText: String,
    positionMs: Long,
    writeTicket: Long = PlaybackPositionWriteRegistry.issue(uriText)
) {
    synchronized(PlaybackPersistenceLock.monitor) {
        if (!PlaybackPositionWriteRegistry.shouldCommit(uriText, writeTicket)) return
        savePlaybackPosition(preferences, uriText, positionMs)
        PlaybackPositionWriteRegistry.markCommitted(uriText, writeTicket)
    }
}

private fun savePlaybackRecordFromPlayer(
    preferences: android.content.SharedPreferences,
    uriText: String,
    title: String,
    player: MediaPlayer
) {
    val writeTicket = PlaybackPositionWriteRegistry.issue(uriText)
    val sampledPosition = player.safeResumePosition()
    savePlaybackRecord(preferences, uriText, title, sampledPosition, writeTicket)
}

private fun savePlaybackRecord(
    preferences: android.content.SharedPreferences,
    uriText: String,
    title: String,
    positionMs: Long,
    writeTicket: Long = PlaybackPositionWriteRegistry.issue(uriText)
) {
    synchronized(PlaybackPersistenceLock.monitor) {
        if (!PlaybackPositionWriteRegistry.shouldCommit(uriText, writeTicket)) return
        val canonicalKey = playbackPositionKey(uriText)
        val legacyKey = legacyPlaybackPositionKey(uriText)
        val previous = runCatching {
            org.json.JSONArray(preferences.getString("recent_video_uris", "[]"))
        }.getOrDefault(org.json.JSONArray())
        val existing = buildList {
            for (index in 0 until previous.length()) add(previous.optString(index))
        }
        val recent = org.json.JSONArray(
            mergeRecentPlaybackUris(existing, uriText, limit = 20)
        )
        preferences.edit()
            .putLong(canonicalKey, positionMs.coerceAtLeast(0L))
            .remove(legacyKey)
            .putString("last_video_uri", uriText)
            .putString("last_video_title", title)
            .putString("recent_video_uris", recent.toString())
            .apply()
        PlaybackPositionWriteRegistry.markCommitted(uriText, writeTicket)
    }
}

private fun releasePersistedSubtitlePermission(context: Context, uri: Uri) {
    val hasPersistedReadGrant = runCatching {
        context.contentResolver.persistedUriPermissions.any { permission ->
            permission.uri == uri && permission.isReadPermission
        }
    }.getOrDefault(false)
    if (hasPersistedReadGrant) {
        runCatching {
            context.contentResolver.releasePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
    }
}

/**
 * MediaStore and SAF items arrive as content:// URIs. VLC's core consumes a
 * file descriptor for provider-backed content; passing the content URI as an
 * MRL can leave the player opening forever or report the source as unsupported.
 */
private data class OpenedLibVlcMedia(
    val media: Media,
    val descriptor: AssetFileDescriptor? = null
)

/**
 * MediaStore/SAF content URIs are backed by provider file descriptors.
 * Keep the descriptor open for the full playback lifetime: LibVLC's native
 * media FD does not take ownership of Android's descriptor.
 */
private fun createLibVlcMedia(context: Context, libVlc: LibVLC, uri: Uri): OpenedLibVlcMedia {
    if (uri.scheme.equals("content", ignoreCase = true)) {
        val descriptor = context.contentResolver.openAssetFileDescriptor(uri, "r")
            ?: throw java.io.FileNotFoundException("Penyedia video tidak memberikan file descriptor.")
        return try {
            OpenedLibVlcMedia(Media(libVlc, descriptor), descriptor)
        } catch (error: Throwable) {
            runCatching { descriptor.close() }
            throw error
        }
    }
    return OpenedLibVlcMedia(Media(libVlc, uri))
}

private fun validateVideoUri(context: Context, uri: Uri): String? {
    if (uri.toString().isBlank()) return "Lokasi video kosong."
    return when (uri.scheme?.lowercase()) {
        "content" -> runCatching {
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { }
                ?: throw IllegalStateException("Penyedia file tidak memberikan akses.")
            null
        }.getOrElse { error ->
            when (error) {
                is SecurityException -> "Izin akses video sudah tidak tersedia. Pilih kembali video dari penyimpanan."
                else -> "Video tidak ditemukan atau tidak dapat diakses."
            }
        }
        "file" -> {
            val path = uri.path
            if (path.isNullOrBlank() || !java.io.File(path).isFile || !java.io.File(path).canRead()) {
                "File video sudah dipindahkan, dihapus, atau tidak dapat dibaca."
            } else null
        }
        "http", "https" -> {
            if (uri.host.isNullOrBlank()) {
                "Alamat streaming tidak valid. Pastikan URL memiliki nama host, misalnya https://example.com/video.mp4."
            } else if (uri.userInfo != null) {
                "URL dengan kredensial yang tertanam tidak didukung. Gunakan alamat streaming tanpa username atau password."
            } else null
        }
        else -> "Sumber video tidak didukung. Pilih file lokal atau tautan HTTP(S)."
    }
}

@Composable
fun VideoPlayerScreen(uriText: String, title: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val uri = remember(uriText) { Uri.parse(uriText) }
    val playbackPrefs = remember(context) { context.getSharedPreferences("playback_history", Context.MODE_PRIVATE) }
    val isHlsStream = remember(uriText) {
        uri.lastPathSegment?.substringBefore('?')?.endsWith(".m3u8", ignoreCase = true) == true
    }
    // Bind native player ownership to the media identity. If this composable is
    // reused for another URI, Compose disposes the old player and creates a fresh
    // LibVLC/MediaPlayer pair instead of reusing an already-released native object.
    // Match the official VLC Android diagnostic baseline while investigating the
    // device-only Opening stall. VideoLAN enables verbose LibVLC logging (-vv)
    // and statistics in its own VLCOptions; keep frame dropping disabled as before.
    val libVlc = remember(context.applicationContext, uriText) {
        LibVLC(
            context.applicationContext,
            arrayListOf(
                "-vv",
                "--stats",
                "--no-drop-late-frames",
                "--no-skip-frames"
            )
        )
    }
    val player = remember(libVlc, uriText) { MediaPlayer(libVlc) }
    val activeMediaDescriptor = remember(player) { java.util.concurrent.atomic.AtomicReference<AssetFileDescriptor?>(null) }
    // One-shot teardown gate belongs to this exact native player pair.
    val nativeReleaseGate = remember(player, libVlc) { AtomicBoolean(false) }
    var playing by remember { mutableStateOf(false) }
    var playerState by remember(uriText) { mutableStateOf(PlayerPlaybackState.IDLE) }
    val currentPlayerState by rememberUpdatedState(playerState)
    var opening by remember { mutableStateOf(true) }
    var videoLayoutReady by remember(uriText) { mutableStateOf(false) }
    var initialMediaOpened by remember(uriText) { mutableStateOf(false) }
    var buffering by remember { mutableStateOf(false) }
    var bufferingPercent by remember { mutableStateOf(0f) }
    var networkAvailable by remember(uriText) { mutableStateOf(true) }
    var automaticReconnectAttempts by remember(uriText) { mutableStateOf(0) }
    var automaticReconnectPending by remember(uriText) { mutableStateOf(false) }
    var retryGeneration by remember(uriText) { mutableStateOf(0) }
    val currentRetryGeneration by rememberUpdatedState(retryGeneration)
    var playerError by remember { mutableStateOf<String?>(null) }
    var diagnosticStage by remember(uriText) { mutableStateOf("Layar pemutar dibuat") }
    var diagnosticEvent by remember(uriText) { mutableStateOf("Belum ada event LibVLC") }
    var duration by remember { mutableStateOf(0f) }
    var canSeek by remember(uriText) { mutableStateOf(false) }
    var position by remember { mutableStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    var speedMenu by remember { mutableStateOf(false) }
    var playbackSpeed by remember(uriText) {
        mutableStateOf(getFloatMediaPreference(playbackPrefs, "playback_speed", uriText, 1.0f).coerceIn(0.5f, 2.0f))
    }
    var playbackSpeedRestored by remember(uriText) { mutableStateOf(false) }
    var audioMenu by remember { mutableStateOf(false) }
    var subtitleMenu by remember { mutableStateOf(false) }
    var subtitleSettingsOpen by remember { mutableStateOf(false) }
    var subtitleDelayMs by remember(uriText) { mutableStateOf(0L) }
    var subtitleDelayRestored by remember(uriText) { mutableStateOf(false) }
    var subtitleSelectionRestored by remember(uriText) { mutableStateOf(false) }
    var preferredSubtitleLanguage by remember(uriText) {
        mutableStateOf(getStringMediaPreference(playbackPrefs, "subtitle_language", uriText, "id") ?: "id")
    }
    var externalSubtitleRestored by remember(uriText) { mutableStateOf(false) }
    var externalSubtitleMessage by remember { mutableStateOf<String?>(null) }
    var audioTracks by remember { mutableStateOf<List<MediaPlayer.TrackDescription>>(emptyList()) }
    var audioTrackSelectionRestored by remember(uriText) { mutableStateOf(false) }
    var subtitleTracks by remember { mutableStateOf<List<MediaPlayer.TrackDescription>>(emptyList()) }
    var gestureMessage by remember { mutableStateOf<String?>(null) }
    var fullscreen by remember { mutableStateOf(false) }
    var aspectMenu by remember { mutableStateOf(false) }
    var orientationMenu by remember { mutableStateOf(false) }
    var aspectRatio by remember(uriText) {
        val savedRatio = getFloatMediaPreference(playbackPrefs, "aspect_ratio", uriText, -1f)
        mutableStateOf(savedRatio.takeIf { it > 0f })
    }
    var resumeRestored by remember(uriText) { mutableStateOf(false) }
    var subtitleFontSize by remember(uriText) {
        mutableStateOf(getIntMediaPreference(playbackPrefs, "subtitle_font_size", uriText, 24).coerceIn(16, 48))
    }
    var subtitleColor by remember(uriText) {
        mutableStateOf(getIntMediaPreference(playbackPrefs, "subtitle_color", uriText, 0x00FFFFFF))
    }
    var subtitleBackgroundOpacity by remember(uriText) {
        mutableStateOf(getIntMediaPreference(playbackPrefs, "subtitle_bg_opacity", uriText, 0).coerceIn(0, 255))
    }
    LaunchedEffect(uriText) {
        migrateLegacyMediaPreferences(
            playbackPrefs,
            uriText,
            listOf(
                "playback_speed", "subtitle_language", "aspect_ratio",
                "subtitle_font_size", "subtitle_color", "subtitle_bg_opacity",
                "audio_track", "subtitle_track", "subtitle_delay"
            )
        )
    }
    val historyKey = remember(uriText) { playbackPositionKey(uriText) }
    val legacyHistoryKey = remember(uriText) { legacyPlaybackPositionKey(uriText) }
    val activity = remember(context) { context.findActivity() }
    LaunchedEffect(activity, uriText) {
        activity?.requestedOrientation = playerOrientationPreference(context)
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiScope = remember(uriText) { CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate) }
    DisposableEffect(uiScope) { onDispose { uiScope.cancel() } }
    // LibVLC dispatches native events off the Compose lifecycle. Post UI updates to
    // the main thread without launching work in a composition-owned coroutine scope.
    val playerEventHandler = remember { Handler(Looper.getMainLooper()) }
    // Keep the delayed seek job scoped to this media identity and cancel it before retry/teardown.
    var reconnectSeekJob by remember(uriText) { mutableStateOf<Job?>(null) }
    var recoverySnapshot by remember(uriText) { mutableStateOf<PlayerRecoverySnapshot?>(null) }
    var resumeAfterBackground by remember(uriText) { mutableStateOf(false) }
    var resumeAfterFocusLoss by remember(uriText) { mutableStateOf(false) }
    val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val focusListener = remember(player) {
        AudioManager.OnAudioFocusChangeListener { change ->
            val event = when (change) {
                AudioManager.AUDIOFOCUS_LOSS -> AudioFocusEvent.LOSS
                AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> AudioFocusEvent.LOSS_TRANSIENT
                AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> AudioFocusEvent.LOSS_TRANSIENT_CAN_DUCK
                AudioManager.AUDIOFOCUS_GAIN -> AudioFocusEvent.GAIN
                else -> null
            }
            if (event != null) {
                val decision = decideAudioFocusChange(
                    event = event,
                    isPlaying = player.isPlaying,
                    resumePending = resumeAfterFocusLoss
                )
                resumeAfterFocusLoss = decision.resumePending
                runCatching { player.setVolume(decision.volumePercent) }
                if (decision.shouldPause) runCatching { player.pause() }
                if (decision.shouldResume) runCatching { player.play() }
            }
        }
    }
    val audioFocusRequest = remember(audioManager, focusListener) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                        .build()
                )
                .setOnAudioFocusChangeListener(focusListener)
                .setWillPauseWhenDucked(false)
                .build()
        } else null
    }
    val requestPlaybackFocus: () -> Boolean = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioManager.requestAudioFocus(audioFocusRequest!!) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(focusListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }
    }
    val retryNetworkStream: () -> Unit = {
        if (!networkAvailable) {
            playerError = "Belum ada koneksi internet yang tervalidasi. Periksa jaringan lalu coba lagi."
        } else {
            reconnectSeekJob?.cancel()
            reconnectSeekJob = null
            val resumePosition = player.safeResumePosition()
                .takeIf { player.isSeekable && duration > 0f && it < duration.toLong() - 10_000L } ?: 0L
            opening = true
            playerState = reducePlayerPlaybackState(playerState, PlayerPlaybackEvent.OPEN_REQUESTED)
            buffering = false
            bufferingPercent = 0f
            playerError = null
            retryGeneration += 1
            automaticReconnectPending = false
            playerError = null
            runCatching {
                playerState = reducePlayerPlaybackState(playerState, PlayerPlaybackEvent.STOPPED)
                player.stop()
                // Rebuilding LibVLC media drops per-media subtitle state.
                // Re-arm restoration so the existing polling effect reapplies it.
                subtitleSelectionRestored = false
                subtitleDelayRestored = false
                externalSubtitleRestored = false
                audioTrackSelectionRestored = false
                playbackSpeedRestored = false
                audioTracks = emptyList()
                subtitleTracks = emptyList()
                runCatching { activeMediaDescriptor.getAndSet(null)?.close() }
                val openedMedia = createLibVlcMedia(context, libVlc, uri)
                try {
                    openedMedia.media.addOption(if (isHlsStream) ":network-caching=3000" else ":network-caching=1500")
                    openedMedia.media.addOption(if (isHlsStream) ":live-caching=5000" else ":live-caching=3000")
                    player.media = openedMedia.media
                    activeMediaDescriptor.set(openedMedia.descriptor)
                } catch (error: Throwable) {
                    runCatching { openedMedia.descriptor?.close() }
                    throw error
                } finally {
                    openedMedia.media.release()
                }
                playerState = reducePlayerPlaybackState(playerState, PlayerPlaybackEvent.OPEN_REQUESTED)
                if (!requestPlaybackFocus()) {
                    playerState = reducePlayerPlaybackState(playerState, PlayerPlaybackEvent.FAILURE)
                    opening = false
                    playerError = "Audio sedang digunakan aplikasi lain. Coba lagi."
                } else {
                    player.play()
                    if (resumePosition > 0L) {
                        reconnectSeekJob = uiScope.launch {
                            repeat(20) {
                                delay(250)
                                if (!isActive) return@launch
                                // The job is cancelled on a new retry and before native player teardown.
                                if (player.isSeekable && player.length > 0L) {
                                    player.time = normalizeRecoveryPosition(resumePosition, player.length)
                                    return@launch
                                }
                            }
                        }
                    }
                }
            }.onFailure { error ->
                opening = false
                playerError = error.localizedMessage ?: "Tidak dapat memulai ulang streaming."
            }
        }
    }
    LaunchedEffect(uriText, playing) {
        if (playing) {
            // Only reset the retry budget after playback has remained stable.
            // Resetting immediately on the Playing event can create an endless retry loop.
            delay(15_000)
            if (playing) automaticReconnectAttempts = 0
        }
    }

    // LaunchedEffect cancellation handles ordinary state changes. The generation token
    // changes only for explicit media retries/teardown, so player callbacks remain attached
    // across Opening -> Buffering -> Playing transitions.
    LaunchedEffect(uriText, networkAvailable, playerError, playing, playerState) {
        val requestGeneration = retryGeneration
        val isNetworkStream = uri.scheme.equals("http", true) || uri.scheme.equals("https", true)
        val errorInfo = if (playerError == null) null else classifyPlaybackError(
            isNetworkStream = isNetworkStream,
            hasValidatedNetwork = networkAvailable
        )
        if (errorInfo != null && shouldAutomaticallyRetryPlayback(
                error = errorInfo,
                attempts = automaticReconnectAttempts,
                maxAttempts = 2
            )
        ) {
            automaticReconnectPending = true
            delay(1_500)
            val requestIsCurrent = isRetryRequestCurrent(
                requestGeneration = requestGeneration,
                currentGeneration = retryGeneration,
                isNetworkStream = isNetworkStream,
                networkAvailable = networkAvailable,
                hasPlaybackError = playerError != null && !playing &&
                    playerState != PlayerPlaybackState.STOPPED &&
                    playerState != PlayerPlaybackState.RELEASED,
                playerReleased = nativeReleaseGate.get()
            )
            val latestError = if (playerError == null) null else classifyPlaybackError(
                isNetworkStream = isNetworkStream,
                hasValidatedNetwork = networkAvailable
            )
            if (requestIsCurrent && latestError != null &&
                shouldAutomaticallyRetryPlayback(latestError, automaticReconnectAttempts, 2)
            ) {
                automaticReconnectAttempts += 1
                automaticReconnectPending = false
                retryNetworkStream()
            } else {
                automaticReconnectPending = false
            }
        } else {
            automaticReconnectPending = false
        }
    }

    val abandonPlaybackFocus: () -> Unit = {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioManager.abandonAudioFocusRequest(audioFocusRequest!!)
            } else {
                @Suppress("DEPRECATION")
                audioManager.abandonAudioFocus(focusListener)
            }
        }
        resumeAfterFocusLoss = false
    }
    val subtitlePreferenceKey = remember(uriText) { playbackPositionKey(uriText).replace("position_sha256_", "external_subtitle_uri_sha256_") }
    val subtitlePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { subtitleUri ->
        if (subtitleUri != null) {
            val added = runCatching {
                player.addSlave(IMedia.Slave.Type.Subtitle, subtitleUri, true)
            }.getOrDefault(false)
            val persisted = if (added) runCatching {
                context.contentResolver.takePersistableUriPermission(
                    subtitleUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                context.contentResolver.persistedUriPermissions.any {
                    it.uri == subtitleUri && it.isReadPermission
                }
            }.getOrDefault(false) else false
            if (added && persisted) {
                val previousUriText = playbackPrefs.getString(subtitlePreferenceKey, null)
                playbackPrefs.edit()
                    .putString(subtitlePreferenceKey, subtitleUri.toString())
                    .remove("external_subtitle_uri_${uriText.hashCode()}")
                    .apply()
                if (shouldReleaseReplacedSubtitleGrant(
                        previousUri = previousUriText,
                        replacementUri = subtitleUri.toString(),
                        replacementAccepted = added,
                        replacementPersisted = persisted
                    )) {
                    previousUriText?.let { oldText ->
                        runCatching { releasePersistedSubtitlePermission(context, Uri.parse(oldText)) }
                    }
                }
                externalSubtitleRestored = true
                externalSubtitleMessage = "Subtitle eksternal dimuat dan akan diingat untuk video ini."
            } else if (added) {
                // Keep the old persisted subtitle reference and grant: this replacement
                // works only for the current picker session and cannot survive process death.
                externalSubtitleMessage = "Subtitle dimuat untuk sesi ini, tetapi akses permanen tidak tersedia. Subtitle tersimpan sebelumnya tetap dipertahankan."
                externalSubtitleRestored = true
            } else {
                externalSubtitleMessage = "Subtitle tidak dapat dimuat. Pastikan format file didukung."
                val currentlySavedUri = playbackPrefs.getString(subtitlePreferenceKey, null)
                    ?: playbackPrefs.getString("external_subtitle_uri_${uriText.hashCode()}", null)
                // Do not revoke a grant that still belongs to the currently saved subtitle.
                if (currentlySavedUri != subtitleUri.toString()) {
                    releasePersistedSubtitlePermission(context, subtitleUri)
                }
            }
        }
    }

    DisposableEffect(fullscreen, activity) {
        val window = activity?.window
        if (window != null) {
            val controller = WindowInsetsControllerCompat(window, window.decorView)
            if (fullscreen) {
                WindowCompat.setDecorFitsSystemWindows(window, false)
                controller.hide(WindowInsetsCompat.Type.systemBars())
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
                WindowCompat.setDecorFitsSystemWindows(window, true)
            }
        }
        onDispose {
            if (window != null) {
                WindowInsetsControllerCompat(window, window.decorView).show(WindowInsetsCompat.Type.systemBars())
                WindowCompat.setDecorFitsSystemWindows(window, true)
            }
        }
    }

    DisposableEffect(context, player) {
        val noisyReceiver = object : BroadcastReceiver() {
            override fun onReceive(receiverContext: Context?, intent: Intent?) {
                if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                    // Never resume automatically after a headset disconnect.
                    val decision = decideNoisyOutput(isPlaying = player.isPlaying)
                    resumeAfterFocusLoss = decision.resumePending
                    if (decision.shouldPause) {
                        player.pause()
                        savePlaybackRecordFromPlayer(playbackPrefs, uriText, title, player)
                    }
                }
            }
        }
        ContextCompat.registerReceiver(
            context,
            noisyReceiver,
            IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        onDispose {
            runCatching { context.unregisterReceiver(noisyReceiver) }
        }
    }

    DisposableEffect(context.applicationContext, uriText) {
        val isNetworkStream = uri.scheme.equals("http", true) || uri.scheme.equals("https", true)
        if (!isNetworkStream) {
            onDispose { }
        } else {
            val connectivityManager = context.applicationContext
                .getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val subscriptionActive = AtomicBoolean(true)
            fun acceptsCallback(): Boolean =
                shouldApplyNetworkCallback(subscriptionActive.get(), isNetworkStream)
            fun hasValidatedInternet(): Boolean {
                val activeNetwork = connectivityManager.activeNetwork ?: return false
                val capabilities = connectivityManager.getNetworkCapabilities(activeNetwork) ?: return false
                return isValidatedInternet(
                    hasInternetCapability = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET),
                    hasValidatedCapability = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                )
            }
            networkAvailable = runCatching { hasValidatedInternet() }.getOrDefault(false)
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    // Wait for validated capabilities; mere network availability is insufficient.
                }
                override fun onLost(network: Network) {
                    if (acceptsCallback()) {
                        networkAvailable = runCatching { hasValidatedInternet() }.getOrDefault(false)
                    }
                }
                override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                    if (!acceptsCallback()) return
                    val validated = isValidatedInternet(
                        hasInternetCapability = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET),
                        hasValidatedCapability = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                    )
                    networkAvailable = validated || runCatching { hasValidatedInternet() }.getOrDefault(false)
                }
            }
            val registered = runCatching {
                connectivityManager.registerDefaultNetworkCallback(callback)
            }.isSuccess
            onDispose {
                // Flip the guard before unregistering: an already queued callback becomes harmless.
                subscriptionActive.set(false)
                if (registered) runCatching { connectivityManager.unregisterNetworkCallback(callback) }
            }
        }
    }

    DisposableEffect(player, uiScope, retryGeneration, nativeReleaseGate) {
        val listenerGeneration = retryGeneration
        val listener = MediaPlayer.EventListener { event ->
            if (event != null) {
                Log.i("ProjectVideosPlayer", "Native event=${event.type} uriScheme=${uri.scheme ?: "unknown"}")
                playerEventHandler.post {
                    if (!shouldAcceptPlayerCallback(
                            callbackGeneration = listenerGeneration,
                            currentGeneration = retryGeneration,
                            resourcesReleased = nativeReleaseGate.get()
                        )) return@post
                    diagnosticEvent = "event=${event.type}"
                    when (event.type) {
                        MediaPlayer.Event.Opening -> {
                            diagnosticStage = "LibVLC: Opening"
                            Log.i("ProjectVideosPlayer", "LibVLC opening media")
                            playerState = reducePlayerPlaybackState(playerState, PlayerPlaybackEvent.OPEN_REQUESTED)
                            opening = true
                            buffering = false
                            bufferingPercent = 0f
                            playerError = null
                        }
                        MediaPlayer.Event.Buffering -> {
                            diagnosticStage = "LibVLC: Buffering"
                            val percent = event.buffering.coerceIn(0f, 100f)
                            playerState = reducePlayerPlaybackState(
                                playerState,
                                if (percent >= 100f) PlayerPlaybackEvent.BUFFERING_FINISHED
                                else PlayerPlaybackEvent.BUFFERING
                            )
                            buffering = percent < 100f
                            bufferingPercent = percent
                        }
                        MediaPlayer.Event.Playing -> {
                            diagnosticStage = "LibVLC: Playing"
                            Log.i("ProjectVideosPlayer", "LibVLC playback started")
                            playerState = reducePlayerPlaybackState(playerState, PlayerPlaybackEvent.PLAYING)
                            opening = false
                            buffering = false
                            bufferingPercent = 100f
                            automaticReconnectPending = false
                            playerError = null
                        }
                        MediaPlayer.Event.Paused -> {
                            diagnosticStage = "LibVLC: Paused"
                            playerState = reducePlayerPlaybackState(playerState, PlayerPlaybackEvent.PAUSED)
                            buffering = false
                            bufferingPercent = 0f
                        }
                        MediaPlayer.Event.EndReached -> {
                            diagnosticStage = "LibVLC: EndReached"
                            playerState = reducePlayerPlaybackState(playerState, PlayerPlaybackEvent.END_REACHED)
                            opening = false
                            buffering = false
                            bufferingPercent = 0f
                            position = 0f
                            savePlaybackRecord(playbackPrefs, uriText, title, 0L)
                        }
                        MediaPlayer.Event.EncounteredError -> {
                            diagnosticStage = "LibVLC: EncounteredError"
                            Log.e("ProjectVideosPlayer", "LibVLC EncounteredError while opening or decoding media")
                            playerState = reducePlayerPlaybackState(playerState, PlayerPlaybackEvent.FAILURE)
                            opening = false
                            buffering = false
                            bufferingPercent = 0f
                            val errorInfo = classifyPlaybackError(
                                isNetworkStream = uri.scheme.equals("http", true) || uri.scheme.equals("https", true),
                                hasValidatedNetwork = networkAvailable
                            )
                            playerError = errorInfo.message
                        }
                    }
                }
            }
        }
        player.setEventListener(listener)
        onDispose {
            // Listener teardown must not interfere with the independent player cleanup effect.
            runCatching { player.setEventListener(null) }
        }
    }

    // Match VLC Android's PlayerController ordering: register the event listener,
    // attach the video output, assign the media and start playback on the main thread.
    // Only provider I/O and descriptor acquisition run on Dispatchers.IO. LibVLC player
    // mutations stay serialized with AndroidView attachment and lifecycle callbacks.
    LaunchedEffect(player, uriText, videoLayoutReady) {
        if (!videoLayoutReady || initialMediaOpened) return@LaunchedEffect
        initialMediaOpened = true
        diagnosticStage = "Memvalidasi sumber video"
        Log.i("ProjectVideosPlayer", "Stage=validate uriScheme=${uri.scheme ?: "unknown"} authorityPresent=${!uri.authority.isNullOrBlank()}")
        val uriProblem = validateVideoUri(context, uri)
        if (uriProblem != null) {
            opening = false
            playerError = uriProblem
            playerState = reducePlayerPlaybackState(playerState, PlayerPlaybackEvent.FAILURE)
            return@LaunchedEffect
        }
        try {
            val openedMedia = withContext(kotlinx.coroutines.Dispatchers.IO) {
                createLibVlcMedia(context, libVlc, uri)
            }
            diagnosticStage = if (openedMedia.descriptor != null) "Descriptor sumber berhasil dibuka" else "Media sumber berhasil dibuat"
            Log.i("ProjectVideosPlayer", "Stage=media_created descriptor=${openedMedia.descriptor != null} uriScheme=${uri.scheme ?: "unknown"}")
            try {
                if (uri.scheme.equals("http", true) || uri.scheme.equals("https", true)) {
                    openedMedia.media.addOption(if (isHlsStream) ":network-caching=3000" else ":network-caching=1500")
                    openedMedia.media.addOption(if (isHlsStream) ":live-caching=5000" else ":live-caching=3000")
                }
                openedMedia.media.addOption(":freetype-rel-fontsize=${subtitleFontSize}")
                openedMedia.media.addOption(":freetype-color=${subtitleColor}")
                openedMedia.media.addOption(":freetype-background-opacity=${subtitleBackgroundOpacity}")
                // Transfer descriptor ownership before assigning the media. There is no
                // suspension between these operations, so cancellation cannot strand an
                // opened provider descriptor or close one while the player is acquiring it.
                activeMediaDescriptor.set(openedMedia.descriptor)
                diagnosticStage = "Menetapkan media ke LibVLC"
                player.media = openedMedia.media
                diagnosticStage = "Media ditetapkan ke LibVLC"
                Log.i("ProjectVideosPlayer", "Stage=media_assigned")
            } catch (error: Throwable) {
                activeMediaDescriptor.compareAndSet(openedMedia.descriptor, null)
                runCatching { openedMedia.descriptor?.close() }
                throw error
            } finally {
                openedMedia.media.release()
            }
            playerState = reducePlayerPlaybackState(playerState, PlayerPlaybackEvent.OPEN_REQUESTED)
            diagnosticStage = "Meminta audio focus"
            val focusGranted = requestPlaybackFocus()
            Log.i("ProjectVideosPlayer", "Stage=audio_focus granted=$focusGranted")
            if (focusGranted) {
                diagnosticStage = "Memanggil player.play()"
                player.play()
                diagnosticStage = "player.play() dipanggil; menunggu event LibVLC"
                opening = true
                playerError = null
            } else {
                playerState = reducePlayerPlaybackState(playerState, PlayerPlaybackEvent.FAILURE)
                opening = false
                playerError = "Audio sedang digunakan aplikasi lain. Coba putar kembali."
            }
        } catch (error: Throwable) {
            diagnosticStage = "Gagal: ${error.javaClass.simpleName}"
            Log.e("ProjectVideosPlayer", "Failed to initialize media at stage=$diagnosticStage", error)
            playerState = reducePlayerPlaybackState(playerState, PlayerPlaybackEvent.FAILURE)
            opening = false
            playerError = error.localizedMessage ?: "Tidak dapat membuka video. Lihat Logcat: ProjectVideosPlayer."
        }
    }

    DisposableEffect(lifecycleOwner, player, historyKey) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    // Persist before the activity becomes fully backgrounded.
                    // This narrows the recovery window if Android later kills the process.
                    savePlaybackRecordFromPlayer(playbackPrefs, uriText, title, player)
                }
                Lifecycle.Event.ON_STOP -> {
                    val inPictureInPicture = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                        activity?.isInPictureInPictureMode == true
                    val decision = decideBackgroundStop(
                        isPlaying = player.isPlaying,
                        isInPictureInPictureMode = inPictureInPicture
                    )
                    if (decision.shouldPause) {
                        val wasPlaying = player.isPlaying
                        val snapshotState = currentPlayerState
                        val writeTicket = PlaybackPositionWriteRegistry.issue(uriText)
                        val resumePosition = player.safeResumePosition()
                        savePlaybackRecord(playbackPrefs, uriText, title, resumePosition, writeTicket)
                        recoverySnapshot = PlayerRecoverySnapshot(
                            mediaGeneration = currentRetryGeneration,
                            playbackState = snapshotState,
                            resumePositionMs = resumePosition,
                            wasPlaying = wasPlaying
                        )
                        resumeAfterBackground = decision.resumePending
                        player.pause()
                    }
                }
                Lifecycle.Event.ON_START -> {
                    val snapshot = recoverySnapshot
                    val focusGranted = if (snapshot?.wasPlaying == true) requestPlaybackFocus() else false
                    val shouldResume = snapshot?.let {
                        shouldResumeRecoveredPlayback(
                            snapshot = it,
                            currentGeneration = currentRetryGeneration,
                            audioFocusGranted = focusGranted,
                            isInPictureInPictureMode = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                                activity?.isInPictureInPictureMode == true
                        )
                    } ?: false
                    recoverySnapshot = null
                    resumeAfterBackground = false
                    if (shouldResume) player.play()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    DisposableEffect(player, historyKey) {
        onDispose {
            // Only one disposal path may release this native player pair.
            if (claimNativeResourceRelease(nativeReleaseGate)) {
                retryGeneration += 1
                automaticReconnectPending = false
                playerState = reducePlayerPlaybackState(playerState, PlayerPlaybackEvent.RELEASED)
                runCleanupActions(
                    { reconnectSeekJob?.cancel(); reconnectSeekJob = null },
                    { savePlaybackRecordFromPlayer(playbackPrefs, uriText, title, player) },
                    { abandonPlaybackFocus() },
                    { player.stop() },
                    { activeMediaDescriptor.getAndSet(null)?.close() },
                    { activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED },
                    { player.detachViews() },
                    { player.release() },
                    { libVlc.release() }
                )
            }
        }
    }

    LaunchedEffect(player) {
        var openingChecks = 0
        var lastPositionSaveAt = 0L
        while (true) {
            playing = player.isPlaying
            canSeek = runCatching { player.isSeekable }.getOrDefault(false)
            if (player.isPlaying) {
                opening = false
                buffering = false
                playerError = null
            } else if (opening && playerError == null) {
                openingChecks++
                if (openingChecks >= 40 && playerError == null) {
                    opening = false
                    val nativeState = runCatching { player.getPlayerState() }.getOrDefault(-1)
                    val nativeLength = runCatching { player.length }.getOrDefault(-1L)
                    val nativeTime = runCatching { player.time }.getOrDefault(-1L)
                    val nativeSeekable = runCatching { player.isSeekable }.getOrDefault(false)
                    val nativeStateLabel = describeLibVlcPlayerState(nativeState)
                    diagnosticStage = "Timeout menunggu playback"
                    Log.e(
                        "ProjectVideosPlayer",
                        "Playback startup timed out: stage=$diagnosticStage lastEvent=$diagnosticEvent state=$nativeStateLabel($nativeState), isPlaying=${player.isPlaying}, lengthMs=$nativeLength, timeMs=$nativeTime, seekable=$nativeSeekable"
                    )
                    playerError = "Video gagal dimulai. Tahap: $diagnosticStage. Event terakhir: $diagnosticEvent. Status LibVLC: $nativeStateLabel ($nativeState). Durasi: ${nativeLength} ms; posisi: ${nativeTime} ms; seekable: $nativeSeekable. Kirim laporan ini."
                }
            }
            val length = player.length.coerceAtLeast(0L)
            if (length > 0L) {
                duration = length.toFloat()
                if (!resumeRestored) {
                    if (player.isSeekable) {
                        val canonicalPosition = playbackPrefs.getLong(historyKey, -1L).takeIf { it >= 0L }
                        val legacyPosition = playbackPrefs.getLong(legacyHistoryKey, -1L).takeIf { it >= 0L }
                        val savedPosition = resolvePlaybackPosition(canonicalPosition, legacyPosition)
                        if (canonicalPosition == null && legacyPosition != null) {
                            // Migrate legacy hashCode-based progress without discarding user history.
                            playbackPrefs.edit().putLong(historyKey, legacyPosition).remove(legacyHistoryKey).apply()
                        }
                        if (savedPosition > 10_000L && savedPosition < length - 10_000L) {
                            player.time = savedPosition
                            position = savedPosition.toFloat()
                        } else if (savedPosition >= length - 10_000L) {
                            // A nearly completed item should replay from the beginning.
                            playbackPrefs.edit().putLong(historyKey, 0L).remove(legacyHistoryKey).apply()
                            position = 0f
                        }
                    } else {
                        // Live/non-seekable media must never inherit a stale VOD timestamp.
                        position = 0f
                    }
                    resumeRestored = true
                }
            }
            if (!playbackSpeedRestored && (player.isPlaying || length > 0L)) {
                runCatching { player.rate = playbackSpeed }
                playbackSpeedRestored = true
            }
            if (player.isPlaying || length > 0L) {
                audioTracks = runCatching { player.audioTracks?.toList() ?: emptyList() }.getOrDefault(emptyList())
                subtitleTracks = runCatching { player.spuTracks?.toList() ?: emptyList() }.getOrDefault(emptyList())
            }
            if (!audioTrackSelectionRestored && audioTracks.isNotEmpty()) {
                val savedAudioTrackName = getStringMediaPreference(playbackPrefs, "audio_track", uriText, null)
                if (!savedAudioTrackName.isNullOrBlank()) {
                    findRestorableTrack(
                        audioTracks.map { RestorableTrack(it.id, it.name) },
                        savedAudioTrackName
                    )?.let { track ->
                        runCatching { player.setAudioTrack(track.id) }
                    }
                }
                audioTrackSelectionRestored = true
            }
            if (!externalSubtitleRestored && (player.isPlaying || length > 0L)) {
                val savedExternalUri = playbackPrefs.getString(subtitlePreferenceKey, null)
                    ?: playbackPrefs.getString("external_subtitle_uri_${uriText.hashCode()}", null)
                if (!savedExternalUri.isNullOrBlank()) {
                    val savedUri = runCatching { Uri.parse(savedExternalUri) }.getOrNull()
                    if (savedUri != null) {
                        val restored = runCatching {
                            player.addSlave(IMedia.Slave.Type.Subtitle, savedUri, true)
                        }.getOrDefault(false)
                        if (restored) {
                            // Migrate the legacy hashCode preference after the saved URI
                            // has been accepted by LibVLC.
                            playbackPrefs.edit()
                                .putString(subtitlePreferenceKey, savedUri.toString())
                                .remove("external_subtitle_uri_${uriText.hashCode()}")
                                .apply()
                        } else {
                            playbackPrefs.edit().remove(subtitlePreferenceKey)
                                .remove("external_subtitle_uri_${uriText.hashCode()}").apply()
                            releasePersistedSubtitlePermission(context, savedUri)
                            externalSubtitleMessage = "Subtitle eksternal tidak dapat dipulihkan. Pilih ulang file subtitle."
                        }
                    }
                }
                externalSubtitleRestored = true
            }
            if (!subtitleSelectionRestored && subtitleTracks.isNotEmpty()) {
                val savedTrackName = getStringMediaPreference(playbackPrefs, "subtitle_track", uriText, null)
                if (savedTrackName == "__disabled__") {
                    runCatching { player.setSpuTrack(-1) }
                } else if (!savedTrackName.isNullOrBlank()) {
                    findRestorableTrack(
                        subtitleTracks.map { RestorableTrack(it.id, it.name) },
                        savedTrackName
                    )?.let { track ->
                        runCatching { player.setSpuTrack(track.id) }
                    } ?: run {
                        // The saved track may have a different ID/name in this file version.
                        // Fall back to the preferred language only when no saved track matches.
                        val aliases = when (preferredSubtitleLanguage) {
                            "id" -> listOf("indonesian", "bahasa indonesia", "indo", "ind")
                            "en" -> listOf("english", "eng")
                            "ja" -> listOf("japanese", "日本語", "jpn")
                            "ar" -> listOf("arabic", "العربية", "ara")
                            else -> emptyList()
                        }
                        findTrackForLanguage(
                            subtitleTracks.map { RestorableTrack(it.id, it.name) },
                            aliases
                        )?.let { track -> runCatching { player.setSpuTrack(track.id) } }
                    }
                } else if (preferredSubtitleLanguage != "auto") {
                    val aliases = when (preferredSubtitleLanguage) {
                        "id" -> listOf("indonesian", "bahasa indonesia", "indo", "ind")
                        "en" -> listOf("english", "eng")
                        "ja" -> listOf("japanese", "日本語", "jpn")
                        "ar" -> listOf("arabic", "العربية", "ara")
                        else -> emptyList()
                    }
                    findTrackForLanguage(
                        subtitleTracks.map { RestorableTrack(it.id, it.name) },
                        aliases
                    )?.let { track -> runCatching { player.setSpuTrack(track.id) } }
                }
                subtitleSelectionRestored = true
            }
            if (length > 0L && !subtitleDelayRestored) {
                val savedSubtitleDelay = getLongMediaPreference(playbackPrefs, "subtitle_delay", uriText, 0L)
                    .coerceIn(-10_000L, 10_000L)
                subtitleDelayMs = savedSubtitleDelay
                runCatching { player.setSpuDelay(savedSubtitleDelay * 1_000L) }
                subtitleDelayRestored = true
            }
            if (!dragging) position = player.time.coerceAtLeast(0L).toFloat()
            val now = SystemClock.elapsedRealtime()
            if (player.isPlaying && now - lastPositionSaveAt >= 2_000L) {
                // Frequent checkpoints reduce lost progress if Android kills the process.
                if (shouldWritePlaybackCheckpoint(now, lastPositionSaveAt)) {
                    val writeTicket = PlaybackPositionWriteRegistry.issue(uriText)
                    val sampledPosition = player.safeResumePosition()
                    savePlaybackPositionOnly(playbackPrefs, uriText, sampledPosition, writeTicket)
                    lastPositionSaveAt = now
                }
            }
            delay(250)
        }
    }

    if (subtitleSettingsOpen) {
        AlertDialog(
            onDismissRequest = { subtitleSettingsOpen = false },
            title = { Text("Pengaturan subtitle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Sinkronisasi: ${if (subtitleDelayMs > 0) "+" else ""}${subtitleDelayMs} ms")
                    Divider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text("Ukuran teks: ${subtitleFontSize}", style = MaterialTheme.typography.titleSmall)
                    Slider(
                        value = subtitleFontSize.toFloat(),
                        onValueChange = { value ->
                            subtitleFontSize = value.toInt().coerceIn(16, 48)
                            playbackPrefs.edit().putInt(mediaPreferenceKey("subtitle_font_size", uriText), subtitleFontSize).apply()
                        },
                        valueRange = 16f..48f,
                        steps = 31
                    )
                    Text("Warna teks")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Putih" to 0x00FFFFFF, "Kuning" to 0x00FFFF00, "Sian" to 0x0000FFFF).forEach { (label, color) ->
                            TextButton(onClick = {
                                subtitleColor = color
                                playbackPrefs.edit().putInt(mediaPreferenceKey("subtitle_color", uriText), color).apply()
                            }) { Text(label) }
                        }
                    }
                    Text("Latar subtitle: ${subtitleBackgroundOpacity}")
                    Slider(
                        value = subtitleBackgroundOpacity.toFloat(),
                        onValueChange = { value ->
                            subtitleBackgroundOpacity = value.toInt().coerceIn(0, 255)
                            playbackPrefs.edit().putInt(mediaPreferenceKey("subtitle_bg_opacity", uriText), subtitleBackgroundOpacity).apply()
                        },
                        valueRange = 0f..255f,
                        steps = 254
                    )
                    Text(
                        "Tampilan baru diterapkan saat video dimuat ulang.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        TextButton(onClick = {
                            subtitleDelayMs = (subtitleDelayMs - 250L).coerceAtLeast(-10_000L)
                            playbackPrefs.edit().putLong(mediaPreferenceKey("subtitle_delay", uriText), subtitleDelayMs).apply()
                            runCatching { player.setSpuDelay(subtitleDelayMs * 1_000L) }
                        }) { Text("−250 ms") }
                        TextButton(onClick = {
                            subtitleDelayMs = 0L
                            playbackPrefs.edit().putLong(mediaPreferenceKey("subtitle_delay", uriText), 0L).apply()
                            runCatching { player.setSpuDelay(0L) }
                        }) { Text("Reset") }
                        TextButton(onClick = {
                            subtitleDelayMs = (subtitleDelayMs + 250L).coerceAtMost(10_000L)
                            playbackPrefs.edit().putLong(mediaPreferenceKey("subtitle_delay", uriText), subtitleDelayMs).apply()
                            runCatching { player.setSpuDelay(subtitleDelayMs * 1_000L) }
                        }) { Text("+250 ms") }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { subtitleSettingsOpen = false }) { Text("Selesai") }
            }
        )
    }

    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier.fillMaxSize().background(Color.Black).safeDrawingPadding(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        if (!fullscreen) Row(
            modifier = Modifier.fillMaxWidth().background(Color(0xCC101010)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Kembali", tint = Color.White)
            }
            Text(title, color = Color.White, maxLines = 1, modifier = Modifier.weight(1f))
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            AndroidView(
                modifier = if (aspectRatio == null) Modifier.fillMaxSize() else Modifier.fillMaxWidth().aspectRatio(aspectRatio!!),
                factory = { viewContext ->
                    VLCVideoLayout(viewContext).also { layout ->
                        // Attach the video output first. Actual media setup is deferred to
                        // LaunchedEffect, after the player event listener has been installed.
                        runCatching {
                            diagnosticStage = "Memasang output video"
                            Log.i("ProjectVideosPlayer", "Stage=attach_views_begin")
                            player.attachViews(layout, null, false, false)
                            diagnosticStage = "Output video terpasang"
                            Log.i("ProjectVideosPlayer", "Stage=attach_views_success")
                            videoLayoutReady = true
                        }.onFailure { error ->
                            diagnosticStage = "Gagal memasang output: ${error.javaClass.simpleName}"
                            Log.e("ProjectVideosPlayer", "Failed to attach VLC video output", error)
                            playerState = reducePlayerPlaybackState(playerState, PlayerPlaybackEvent.FAILURE)
                            opening = false
                            playerError = error.localizedMessage ?: "Tidak dapat menyiapkan tampilan video."
                        }
                    }
                },
                onRelease = { runCatching { player.detachViews() } }
            )
            if ((opening || buffering) && playerError == null) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.align(Alignment.Center)
                        .background(Color(0xCC101010), RoundedCornerShape(16.dp))
                        .padding(horizontal = 24.dp, vertical = 18.dp)
                ) {
                    CircularProgressIndicator(color = Color.White)
                    Text(
                        if (buffering) "Memuat buffer ${bufferingPercent.toInt()}%"
                        else if (uri.scheme.equals("http", true) || uri.scheme.equals("https", true)) "Menghubungkan ke streaming…"
                        else "Membuka video…",
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            if ((uri.scheme.equals("http", true) || uri.scheme.equals("https", true)) && !networkAvailable) {
                Text(
                    "Koneksi internet terputus. Pemutaran streaming mungkin berhenti.",
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .background(Color(0xCC8A2D20))
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
            if (playerError != null) {
                Column(
                    modifier = Modifier.align(Alignment.Center)
                        .background(Color(0xE6101010), RoundedCornerShape(16.dp))
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        playerError!!,
                        color = Color.White,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    if (automaticReconnectPending) {
                        Text(
                            "Mencoba sambung ulang…",
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    if (uri.scheme.equals("http", true) || uri.scheme.equals("https", true)) {
                        TextButton(
                            onClick = {
                                automaticReconnectAttempts = 0
                                retryNetworkStream()
                            },
                            enabled = !opening
                        ) {
                            Text("Coba streaming lagi", color = Color.White)
                        }
                    }
                }
            }
            Box(
                modifier = Modifier.fillMaxSize().pointerInput(player, duration, canSeek) {
                    detectTapGestures(onDoubleTap = { offset ->
                        if (canSeek && duration > 0f) {
                            val forward = offset.x >= size.width / 2f
                            val target = (player.time + if (forward) 10_000L else -10_000L).coerceIn(0L, duration.toLong())
                            player.time = target
                            position = target.toFloat()
                            gestureMessage = if (forward) "+10 detik" else "−10 detik"
                        }
                    })
                }.pointerInput(player, duration, canSeek) {
                    var startX = 0f
                    var totalDx = 0f
                    var startTime = 0L
                    detectDragGestures(
                        onDragStart = { offset -> startX = offset.x; totalDx = 0f; startTime = player.time },
                        onDragEnd = { dragging = false },
                        onDragCancel = { dragging = false },
                        onDrag = { change, amount ->
                            change.consume()
                            if (kotlin.math.abs(amount.x) > kotlin.math.abs(amount.y) || dragging) {
                                if (!canSeek || duration <= 0f) return@detectDragGestures
                                dragging = true
                                totalDx += amount.x
                                val target = (startTime + (totalDx * 80f).toLong()).coerceIn(0L, duration.toLong().coerceAtLeast(0L))
                                player.time = target
                                position = target.toFloat()
                                gestureMessage = "Geser: ${formatPlayerTime(target)}"
                            } else if (startX < size.width / 2f) {
                                val activity = context.findActivity()
                                val attributes = activity?.window?.attributes
                                if (attributes != null) {
                                    val current = if (attributes.screenBrightness < 0f) 0.5f else attributes.screenBrightness
                                    attributes.screenBrightness = (current - amount.y / size.height.coerceAtLeast(1).toFloat()).coerceIn(0.01f, 1f)
                                    activity.window.attributes = attributes
                                    gestureMessage = "Kecerahan ${(attributes.screenBrightness * 100).toInt()}%"
                                }
                            } else {
                                val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                                val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                val current = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
                                val step = if (amount.y < 0f) 1 else -1
                                audio.setStreamVolume(AudioManager.STREAM_MUSIC, (current + step).coerceIn(0, max), 0)
                                gestureMessage = "Volume ${(audio.getStreamVolume(AudioManager.STREAM_MUSIC) * 100 / max)}%"
                            }
                        }
                    )
                },
                contentAlignment = Alignment.Center
            ) {
                if (gestureMessage != null) {
                    Text(gestureMessage!!, color = Color.White, style = MaterialTheme.typography.titleMedium, modifier = Modifier.background(Color(0xAA101010), RoundedCornerShape(24.dp)).padding(horizontal = 20.dp, vertical = 12.dp))
                }
            }
        }

        if (!fullscreen) Column(
            modifier = Modifier.fillMaxWidth().background(Color(0xCC101010)).padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Slider(
                enabled = canSeek && duration > 0f,
                value = if (duration > 0f) position.coerceIn(0f, duration) else 0f,
                onValueChange = { dragging = true; position = it },
                onValueChangeFinished = {
                    if (canSeek && duration > 0f) {
                        player.time = position.toLong()
                        savePlaybackRecordFromPlayer(playbackPrefs, uriText, title, player)
                    }
                    dragging = false
                },
                valueRange = 0f..(duration.coerceAtLeast(1f))
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(formatPlayerTime(position.toLong()), color = Color.White, style = MaterialTheme.typography.labelMedium)
                IconButton(onClick = {
                    if (player.isPlaying) {
                        player.pause()
                        savePlaybackRecordFromPlayer(playbackPrefs, uriText, title, player)
                    } else if (requestPlaybackFocus()) player.play()
                }) {
                    Icon(
                        if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (playing) "Jeda" else "Putar",
                        tint = Color.White
                    )
                }
                Text(formatPlayerTime(duration.toLong()), color = Color.White, style = MaterialTheme.typography.labelMedium)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box {
                    IconButton(onClick = { audioMenu = true }) { Icon(Icons.Rounded.Headphones, contentDescription = "Audio track", tint = Color.White) }
                    DropdownMenu(expanded = audioMenu, onDismissRequest = { audioMenu = false }) {
                        if (audioTracks.isEmpty()) {
                            DropdownMenuItem(text = { Text("Audio track tidak tersedia") }, onClick = { audioMenu = false }, enabled = false)
                        } else {
                            audioTracks.filter { it.id >= 0 }.forEach { track ->
                                DropdownMenuItem(
                                    text = { Text(track.name ?: "Audio ${track.id}") },
                                    onClick = {
                                        player.setAudioTrack(track.id)
                                        playbackPrefs.edit()
                                            .putString(mediaPreferenceKey("audio_track", uriText), track.name ?: track.id.toString())
                                            .apply()
                                        audioTrackSelectionRestored = true
                                        audioMenu = false
                                    }
                                )
                            }
                        }
                    }
                }
                Box {
                    IconButton(onClick = { subtitleMenu = true }) { Icon(Icons.Rounded.Subtitles, contentDescription = "Subtitle", tint = Color.White) }
                    DropdownMenu(expanded = subtitleMenu, onDismissRequest = { subtitleMenu = false }) {
                        DropdownMenuItem(text = { Text("Bahasa pilihan: ${when (preferredSubtitleLanguage) { "id" -> "Indonesia"; "en" -> "English"; "ja" -> "日本語"; "ar" -> "العربية"; else -> "Otomatis" }}") }, enabled = false, onClick = {})
                        listOf("auto" to "Otomatis", "id" to "Indonesia", "en" to "English", "ja" to "日本語", "ar" to "العربية").forEach { (code, label) ->
                            DropdownMenuItem(
                                text = { Text("Gunakan bahasa $label") },
                                onClick = {
                                    preferredSubtitleLanguage = code
                                    playbackPrefs.edit().putString(mediaPreferenceKey("subtitle_language", uriText), code).apply()
                                    if (code != "auto") {
                                        val aliases = when (code) {
                                            "id" -> listOf("indonesian", "bahasa indonesia", "indo", "ind")
                                            "en" -> listOf("english", "eng")
                                            "ja" -> listOf("japanese", "日本語", "jpn")
                                            "ar" -> listOf("arabic", "العربية", "ara")
                                            else -> emptyList()
                                        }
                                        subtitleTracks.firstOrNull { track ->
                                            track.id >= 0 && aliases.any { alias -> track.name.orEmpty().lowercase().contains(alias) }
                                        }?.let { track ->
                                            player.setSpuTrack(track.id)
                                            playbackPrefs.edit().putString(mediaPreferenceKey("subtitle_track", uriText), track.name ?: track.id.toString()).apply()
                                        }
                                    }
                                    subtitleMenu = false
                                }
                            )
                        }
                        DropdownMenuItem(text = { Text("Nonaktifkan subtitle") }, onClick = {
                            player.setSpuTrack(-1)
                            playbackPrefs.edit().putString(mediaPreferenceKey("subtitle_track", uriText), "__disabled__").apply()
                            subtitleMenu = false
                        })
                        subtitleTracks.filter { it.id >= 0 }.forEach { track ->
                            DropdownMenuItem(text = { Text(track.name ?: "Subtitle ${track.id}") }, onClick = {
                                player.setSpuTrack(track.id)
                                playbackPrefs.edit().putString(mediaPreferenceKey("subtitle_track", uriText), track.name ?: track.id.toString()).apply()
                                subtitleMenu = false
                            })
                        }
                        DropdownMenuItem(text = { Text("Muat file subtitle…") }, onClick = { subtitleMenu = false; subtitlePicker.launch(
                            arrayOf(
                                "application/x-subrip",       // .srt
                                "application/x-ass",          // .ass
                                "application/x-ssa",          // .ssa
                                "text/vtt",                   // .vtt
                                "text/plain",                 // providers that expose subtitles as text
                                "text/*",
                                "application/octet-stream"    // providers with generic MIME metadata
                            )
                        ) })
                        (playbackPrefs.getString(subtitlePreferenceKey, null)
                            ?: playbackPrefs.getString("external_subtitle_uri_${uriText.hashCode()}", null))?.let { savedUriText ->
                            DropdownMenuItem(
                                text = { Text("Hapus subtitle eksternal tersimpan") },
                                onClick = {
                                    val savedUri = runCatching { Uri.parse(savedUriText) }.getOrNull()
                                    if (savedUri != null) releasePersistedSubtitlePermission(context, savedUri)
                                    playbackPrefs.edit().remove(subtitlePreferenceKey)
                                        .remove("external_subtitle_uri_${uriText.hashCode()}").apply()
                                    externalSubtitleRestored = true
                                    externalSubtitleMessage = "Referensi subtitle eksternal dihapus."
                                    subtitleMenu = false
                                }
                            )
                        }
                        externalSubtitleMessage?.let { message ->
                            DropdownMenuItem(text = { Text(message) }, enabled = false, onClick = {})
                        }
                        DropdownMenuItem(text = { Text("Pengaturan subtitle…") }, onClick = { subtitleMenu = false; subtitleSettingsOpen = true })
                    }
                }
                Box {
                    IconButton(onClick = { aspectMenu = true }) { Icon(Icons.Rounded.AspectRatio, contentDescription = "Rasio aspek", tint = Color.White) }
                    DropdownMenu(expanded = aspectMenu, onDismissRequest = { aspectMenu = false }) {
                        listOf("Otomatis" to null, "16:9" to (16f / 9f), "4:3" to (4f / 3f), "1:1" to 1f, "21:9" to (21f / 9f), "9:16" to (9f / 16f)).forEach { (label, ratio) ->
                            DropdownMenuItem(text = { Text(label) }, onClick = {
                                aspectRatio = ratio
                                playbackPrefs.edit().putFloat(mediaPreferenceKey("aspect_ratio", uriText), ratio ?: -1f).apply()
                                aspectMenu = false
                            })
                        }
                    }
                }
                Box {
                    IconButton(onClick = { orientationMenu = true }) { Icon(Icons.Rounded.ScreenRotation, contentDescription = "Orientasi layar", tint = Color.White) }
                    DropdownMenu(expanded = orientationMenu, onDismissRequest = { orientationMenu = false }) {
                        listOf("Ikuti sensor" to ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED, "Potret" to ActivityInfo.SCREEN_ORIENTATION_PORTRAIT, "Lanskap" to ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE, "Sensor penuh" to ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR).forEach { (label, orientation) ->
                            DropdownMenuItem(text = { Text(label) }, onClick = { activity?.requestedOrientation = orientation; orientationMenu = false })
                        }
                    }
                }
                IconButton(onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && activity != null) {
                        activity.enterPictureInPictureMode(PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9)).build())
                    }
                }, enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = "Picture-in-Picture", tint = Color.White)
                }
                IconButton(onClick = { fullscreen = !fullscreen }) {
                    Icon(if (fullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen, contentDescription = if (fullscreen) "Keluar fullscreen" else "Fullscreen", tint = Color.White)
                }
                Box {
                    IconButton(onClick = { speedMenu = true }) { Icon(Icons.Rounded.Speed, contentDescription = "Kecepatan", tint = Color.White) }
                    DropdownMenu(expanded = speedMenu, onDismissRequest = { speedMenu = false }) {
                        listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { rate ->
                            DropdownMenuItem(text = { Text("${rate}x") }, onClick = {
                                playbackSpeed = rate
                                player.rate = rate
                                playbackPrefs.edit().putFloat(mediaPreferenceKey("playback_speed", uriText), rate).apply()
                                playbackSpeedRestored = true
                                speedMenu = false
                            })
                        }
                    }
                }
            }
        }
    }
}

private fun formatPlayerTime(milliseconds: Long): String {
    val totalSeconds = (milliseconds / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) "%d:%02d:%02d".format(hours, minutes, seconds)
    else "%02d:%02d".format(minutes, seconds)
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is android.content.ContextWrapper -> baseContext.findActivity()
    else -> null
}
