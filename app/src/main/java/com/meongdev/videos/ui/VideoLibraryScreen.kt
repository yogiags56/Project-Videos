package com.meongdev.videos.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import android.os.CancellationSignal
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.meongdev.videos.data.VideoItem
import com.meongdev.videos.data.VideoLibraryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class VideoSort(val title: String) {
    NEWEST("Terbaru"), NAME("Nama"), SIZE("Ukuran"), DURATION("Durasi")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoLibraryScreen() {
    val context = LocalContext.current
    val repository = remember { VideoLibraryRepository(context) }
    var videos by remember { mutableStateOf<List<VideoItem>>(emptyList()) }
    var search by remember { mutableStateOf("") }
    var sort by remember { mutableStateOf(VideoSort.NEWEST) }
    var loading by remember { mutableStateOf(false) }
    var granted by remember { mutableStateOf(hasVideoPermission(context)) }
    var denied by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var folder by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun reload() {
        scope.launch {
            loading = true
            videos = runCatching { repository.loadVideos() }.getOrDefault(emptyList())
            loading = false
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { allowed ->
        granted = allowed
        denied = !allowed
        if (allowed) reload()
    }

    LaunchedEffect(Unit) {
        if (granted) reload()
    }

    val visible = remember(videos, search, sort, folder) {
        val filtered = videos.filter {
            (folder == null || it.folderPath == folder) &&
                it.name.contains(search, ignoreCase = true)
        }
        when (sort) {
            VideoSort.NEWEST -> filtered.sortedByDescending { it.dateAddedSeconds }
            VideoSort.NAME -> filtered.sortedBy { it.name.lowercase() }
            VideoSort.SIZE -> filtered.sortedByDescending { it.sizeBytes }
            VideoSort.DURATION -> filtered.sortedByDescending { it.durationMs }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(if (folder == null) "Videos" else folder!!.substringAfterLast('/'))
                        Text(
                            visible.size.toString() + " video",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    Box {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(Icons.Rounded.Sort, contentDescription = "Urutkan")
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            VideoSort.values().forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option.title) },
                                    onClick = { sort = option; menuOpen = false }
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { insets ->
        Column(Modifier.fillMaxSize().padding(insets)) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text("Cari video") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(24.dp)
            )
            if (folder != null) {
                AssistChip(
                    onClick = { folder = null },
                    label = { Text("Semua folder") },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            when {
                !granted -> PermissionState(denied) {
                    permissionLauncher.launch(videoPermissionName())
                }
                loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                visible.isEmpty() -> EmptyState(videos.isNotEmpty()) {
                    folder = null
                    search = ""
                }
                else -> LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 156.dp),
                    contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(visible, key = { it.id }) { video -> VideoCard(video) }
                }
            }
        }
    }
}

@Composable
private fun VideoCard(video: VideoItem) {
    val context = LocalContext.current
    var thumbnail by remember(video.uri) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(video.uri) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            thumbnail = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.loadThumbnail(
                        video.uri, android.util.Size(480, 270), CancellationSignal()
                    )
                }.getOrNull()
            }
        }
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column {
            Box(
                Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (thumbnail != null) {
                    Image(
                        bitmap = thumbnail!!.asImageBitmap(),
                        contentDescription = video.name,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(
                        Icons.Rounded.VideoFile,
                        contentDescription = null,
                        modifier = Modifier.size(44.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(video.name, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(video.durationLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(video.sizeLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun PermissionState(denied: Boolean, request: () -> Unit) {
    Box(Modifier.fillMaxSize().padding(28.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Rounded.VideoFile, contentDescription = null, modifier = Modifier.size(56.dp))
            Text("Akses video diperlukan", style = MaterialTheme.typography.titleLarge)
            Text(
                if (denied) "Izin belum diberikan. Izinkan akses video untuk menampilkan pustaka."
                else "Videos memerlukan izin untuk membaca video di perangkat.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(onClick = request) { Text("Berikan izin") }
        }
    }
}

@Composable
private fun EmptyState(hasVideos: Boolean, showAll: () -> Unit) {
    Box(Modifier.fillMaxSize().padding(28.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Rounded.VideoFile, contentDescription = null, modifier = Modifier.size(56.dp))
            Text(if (hasVideos) "Video tidak ditemukan" else "Belum ada video", style = MaterialTheme.typography.titleLarge)
            Text(
                if (hasVideos) "Coba ubah pencarian atau folder." else "Video di perangkat akan muncul di sini.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (hasVideos) TextButton(onClick = showAll) { Text("Tampilkan semua") }
        }
    }
}

private fun videoPermissionName(): String =
    if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_VIDEO
    else Manifest.permission.READ_EXTERNAL_STORAGE

private fun hasVideoPermission(context: android.content.Context): Boolean =
    ContextCompat.checkSelfPermission(context, videoPermissionName()) == PackageManager.PERMISSION_GRANTED
