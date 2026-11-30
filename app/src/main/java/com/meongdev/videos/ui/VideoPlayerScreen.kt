package com.meongdev.videos.ui

import android.net.Uri
import android.app.Activity
import android.content.Context
import android.media.AudioManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay
import org.videolan.libvlc.LibVLC
import org.videolan.libvlc.Media
import org.videolan.libvlc.MediaPlayer
import org.videolan.libvlc.interfaces.IMedia
import org.videolan.libvlc.util.VLCVideoLayout

@Composable
fun VideoPlayerScreen(uriText: String, title: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val uri = remember(uriText) { Uri.parse(uriText) }
    val libVlc = remember { LibVLC(context, arrayListOf("--no-drop-late-frames", "--no-skip-frames")) }
    val player = remember(libVlc) { MediaPlayer(libVlc) }
    var playing by remember { mutableStateOf(false) }
    var duration by remember { mutableStateOf(0f) }
    var position by remember { mutableStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    var speedMenu by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableStateOf(1.0f) }
    var audioMenu by remember { mutableStateOf(false) }
    var subtitleMenu by remember { mutableStateOf(false) }
    var audioTracks by remember { mutableStateOf<List<MediaPlayer.TrackDescription>>(emptyList()) }
    var subtitleTracks by remember { mutableStateOf<List<MediaPlayer.TrackDescription>>(emptyList()) }
    var gestureMessage by remember { mutableStateOf<String?>(null) }
    val subtitlePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { subtitleUri ->
        if (subtitleUri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(subtitleUri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            runCatching { player.addSlave(IMedia.Slave.Type.Subtitle, subtitleUri, true) }
        }
    }

    DisposableEffect(player) {
        onDispose {
            runCatching { player.stop() }
            runCatching { player.detachViews() }
            runCatching { player.release() }
            runCatching { libVlc.release() }
        }
    }

    LaunchedEffect(player) {
        while (true) {
            playing = player.isPlaying
            val length = player.length.coerceAtLeast(0L)
            if (length > 0L) duration = length.toFloat()
            if (player.isPlaying || length > 0L) {
                audioTracks = runCatching { player.audioTracks?.toList() ?: emptyList() }.getOrDefault(emptyList())
                subtitleTracks = runCatching { player.spuTracks?.toList() ?: emptyList() }.getOrDefault(emptyList())
            }
            if (!dragging) position = player.time.coerceAtLeast(0L).toFloat()
            delay(400)
        }
    }

    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier.fillMaxSize().background(Color.Black),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().background(Color(0xCC101010)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Kembali", tint = Color.White)
            }
            Text(title, color = Color.White, maxLines = 1, modifier = Modifier.weight(1f))
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { viewContext ->
                    VLCVideoLayout(viewContext).also { layout ->
                        player.attachViews(layout, null, false, false)
                        val media = Media(libVlc, uri)
                        player.media = media
                        media.release()
                        player.play()
                    }
                },
                onRelease = { runCatching { player.detachViews() } }
            )
            Box(
                modifier = Modifier.fillMaxSize().pointerInput(player, duration) {
                    detectTapGestures(onDoubleTap = { offset ->
                        val forward = offset.x >= size.width / 2f
                        val target = (player.time + if (forward) 10_000L else -10_000L).coerceIn(0L, duration.toLong().coerceAtLeast(0L))
                        player.time = target
                        position = target.toFloat()
                        gestureMessage = if (forward) "+10 detik" else "−10 detik"
                    })
                }.pointerInput(player, duration) {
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

        Column(
            modifier = Modifier.fillMaxWidth().background(Color(0xCC101010)).padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Slider(
                value = if (duration > 0f) position.coerceIn(0f, duration) else 0f,
                onValueChange = { dragging = true; position = it },
                onValueChangeFinished = {
                    if (duration > 0f) player.time = position.toLong()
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
                IconButton(onClick = { if (player.isPlaying) player.pause() else player.play() }) {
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
                                DropdownMenuItem(text = { Text(track.name ?: "Audio ${track.id}") }, onClick = { player.setAudioTrack(track.id); audioMenu = false })
                            }
                        }
                    }
                }
                Box {
                    IconButton(onClick = { subtitleMenu = true }) { Icon(Icons.Rounded.Subtitles, contentDescription = "Subtitle", tint = Color.White) }
                    DropdownMenu(expanded = subtitleMenu, onDismissRequest = { subtitleMenu = false }) {
                        DropdownMenuItem(text = { Text("Nonaktifkan subtitle") }, onClick = { player.setSpuTrack(-1); subtitleMenu = false })
                        subtitleTracks.filter { it.id >= 0 }.forEach { track ->
                            DropdownMenuItem(text = { Text(track.name ?: "Subtitle ${track.id}") }, onClick = { player.setSpuTrack(track.id); subtitleMenu = false })
                        }
                        DropdownMenuItem(text = { Text("Muat file subtitle…") }, onClick = { subtitleMenu = false; subtitlePicker.launch(arrayOf("application/x-subrip", "text/*", "application/octet-stream")) })
                    }
                }
                Box {
                    IconButton(onClick = { speedMenu = true }) { Icon(Icons.Rounded.Speed, contentDescription = "Kecepatan", tint = Color.White) }
                    DropdownMenu(expanded = speedMenu, onDismissRequest = { speedMenu = false }) {
                        listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { rate ->
                            DropdownMenuItem(text = { Text("${rate}x") }, onClick = { playbackSpeed = rate; player.rate = rate; speedMenu = false })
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
