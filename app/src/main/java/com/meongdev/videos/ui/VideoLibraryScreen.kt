package com.meongdev.videos.ui

import android.Manifest
import android.content.pm.PackageManager
import android.content.Intent
import android.widget.Toast
import java.text.DateFormat
import java.util.Date
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items as lazyItems
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
private enum class LibraryMode { VIDEOS, FOLDERS }
private enum class LibraryLayout { GRID, LIST }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoLibraryScreen(onPlayVideo: (VideoItem) -> Unit) {
    val context = LocalContext.current
    val repository = remember { VideoLibraryRepository(context) }
    var videos by remember { mutableStateOf<List<VideoItem>>(emptyList()) }
    var search by remember { mutableStateOf("") }
    var sort by remember { mutableStateOf(VideoSort.NEWEST) }
    var loading by remember { mutableStateOf(false) }
    var granted by remember { mutableStateOf(hasVideoPermission(context)) }
    var denied by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var selectedFolder by remember { mutableStateOf<String?>(null) }
    var selectedTab by remember { mutableIntStateOf(0) } // 0 Videos, 1 Settings, 2 History
    val libraryPrefs = remember(context) { context.getSharedPreferences("videos_settings", android.content.Context.MODE_PRIVATE) }
    var libraryMode by remember { mutableStateOf(if (libraryPrefs.getString("library_mode", "videos") == "folders") LibraryMode.FOLDERS else LibraryMode.VIDEOS) }
    var libraryLayout by remember { mutableStateOf(if (libraryPrefs.getString("library_layout", "grid") == "list") LibraryLayout.LIST else LibraryLayout.GRID) }
    var detailsVideo by remember { mutableStateOf<VideoItem?>(null) }
    var renameVideo by remember { mutableStateOf<VideoItem?>(null) }
    var renameValue by remember { mutableStateOf("") }
    var deleteVideo by remember { mutableStateOf<VideoItem?>(null) }
    val scope = remember { CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate) }
    DisposableEffect(scope) { onDispose { scope.cancel() } }
    fun reload() {
        scope.launch {
            loading = true
            videos = runCatching { repository.loadVideos() }.getOrDefault(emptyList())
            loading = false
        }
    }
    var pendingFileOperation by remember { mutableStateOf<String?>(null) }
    var pendingRenameTarget by remember { mutableStateOf<VideoItem?>(null) }
    var pendingRenameText by remember { mutableStateOf<String?>(null) }
    val fileConsentLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            scope.launch {
                when (pendingFileOperation) {
                    "delete" -> deleteVideo?.let { repository.deleteVideo(it) }
                    "rename" -> if (pendingRenameTarget != null && pendingRenameText != null) repository.renameVideo(pendingRenameTarget!!, pendingRenameText!!)
                }
                deleteVideo = null
                renameVideo = null
                pendingFileOperation = null
                pendingRenameTarget = null
                pendingRenameText = null
                reload()
            }
        } else { pendingFileOperation = null; pendingRenameTarget = null; pendingRenameText = null }
    }


    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        granted = result.values.any { it } || hasVideoPermission(context)
        denied = !granted
        if (granted) reload()
    }

    LaunchedEffect(Unit) {
        if (granted) reload()
    }

    var folderFilterRevision by remember { mutableIntStateOf(0) }
    val includedFolderPaths = remember(videos, selectedTab, folderFilterRevision) {
        context.getSharedPreferences("videos_settings", android.content.Context.MODE_PRIVATE)
            .getStringSet("included_folders", null)?.toSet()
    }
    val visible = remember(videos, search, sort, selectedFolder, includedFolderPaths) {
        val filtered = videos.filter {
            (includedFolderPaths == null || includedFolderPaths.contains(it.folderPath)) &&
                (selectedFolder == null || it.folderPath == selectedFolder) &&
                it.name.contains(search, ignoreCase = true)
        }
        when (sort) {
            VideoSort.NEWEST -> filtered.sortedByDescending { it.dateAddedSeconds }
            VideoSort.NAME -> filtered.sortedBy { it.name.lowercase() }
            VideoSort.SIZE -> filtered.sortedByDescending { it.sizeBytes }
            VideoSort.DURATION -> filtered.sortedByDescending { it.durationMs }
        }
    }
    val folders = remember(videos) {
        videos.groupBy { it.folderPath }.map { (path, items) -> path to items.size }
            .sortedBy { it.first.lowercase() }
    }
    val visibleFolders = remember(folders, includedFolderPaths, search) {
        folders.filter { (path, _) ->
            (includedFolderPaths == null || includedFolderPaths.contains(path)) &&
                (search.isBlank() || path.substringAfterLast('/').contains(search, ignoreCase = true) || path.contains(search, ignoreCase = true))
        }
    }
    val playbackPrefs = remember(context) { context.getSharedPreferences("playback_history", android.content.Context.MODE_PRIVATE) }
    var historyRevision by remember { mutableIntStateOf(0) }
    val recentUris = remember(videos, historyRevision) {
        runCatching {
            val json = org.json.JSONArray(playbackPrefs.getString("recent_video_uris", "[]"))
            (0 until json.length()).map { json.optString(it) }.filter { it.isNotBlank() }
        }.getOrDefault(emptyList())
    }
    val recentVideos = remember(videos, recentUris) {
        recentUris.mapNotNull { uri -> videos.firstOrNull { it.uri.toString() == uri } }
            .filter { includedFolderPaths == null || includedFolderPaths.contains(it.folderPath) }
            .distinctBy { it.uri.toString() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            when {
                                selectedFolder != null -> selectedFolder!!.substringAfterLast('/')
                                selectedTab == 1 -> "Pengaturan"
                                selectedTab == 2 -> "Riwayat tonton"
                                else -> "Videos"
                            }
                        )
                        Text(
                            when {
                                selectedTab == 1 -> "Preferensi aplikasi"
                                selectedTab == 2 -> "${recentVideos.size} video dalam riwayat"
                                else -> "${visible.size} video"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    if (selectedFolder != null) {
                        IconButton(onClick = { selectedFolder = null; selectedTab = 0; libraryMode = LibraryMode.FOLDERS }) {
                            Icon(Icons.Rounded.ArrowBack, contentDescription = "Kembali ke folder")
                        }
                    }
                },
                actions = {
                    if (selectedTab == 0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = {
                                libraryLayout = if (libraryLayout == LibraryLayout.GRID) LibraryLayout.LIST else LibraryLayout.GRID
                                libraryPrefs.edit().putString("library_layout", if (libraryLayout == LibraryLayout.GRID) "list" else "grid").apply()
                            }) {
                                Icon(if (libraryLayout == LibraryLayout.GRID) Icons.Rounded.ViewList else Icons.Rounded.GridView, contentDescription = "Ubah tata letak")
                            }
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
                    }
                    IconButton(onClick = { selectedTab = 2; selectedFolder = null }) {
                        Icon(Icons.Rounded.History, contentDescription = "Riwayat tonton")
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0; selectedFolder = null },
                    icon = { Icon(Icons.Rounded.VideoLibrary, contentDescription = null) },
                    label = { Text("Videos") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1; selectedFolder = null },
                    icon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                    label = { Text("Pengaturan") }
                )
            }
        }
    ) { insets ->
        Column(Modifier.fillMaxSize().padding(insets)) {
            if (selectedTab == 0 || selectedTab == 2) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    placeholder = { Text("Cari video") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp)
                )
            }
            if (selectedTab == 0) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    androidx.compose.material3.FilterChip(
                        selected = libraryMode == LibraryMode.VIDEOS,
                        onClick = { libraryMode = LibraryMode.VIDEOS; selectedFolder = null; libraryPrefs.edit().putString("library_mode", "videos").apply() },
                        label = { Text("Video") },
                        leadingIcon = { Icon(Icons.Rounded.VideoLibrary, contentDescription = null) }
                    )
                    androidx.compose.material3.FilterChip(
                        selected = libraryMode == LibraryMode.FOLDERS,
                        onClick = { libraryMode = LibraryMode.FOLDERS; selectedFolder = null; libraryPrefs.edit().putString("library_mode", "folders").apply() },
                        label = { Text("Folder") },
                        leadingIcon = { Icon(Icons.Rounded.Folder, contentDescription = null) }
                    )
                }
            }
            when {
                !granted -> PermissionState(denied) {
                    permissionLauncher.launch(requestedVideoPermissions())
                }
                loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                selectedTab == 1 -> {
                    SettingsScreen(
                        folders = folders,
                        onBackToVideos = { selectedTab = 0 },
                        onIncludedFoldersChanged = { folderFilterRevision++ }
                    )
                }
                selectedTab == 2 -> {
                    if (recentVideos.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Belum ada riwayat tonton", style = MaterialTheme.typography.titleMedium)
                                Text("Video yang kamu putar akan muncul di sini.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    } else {
                        Column(Modifier.fillMaxSize()) {
                            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.End) {
                                TextButton(onClick = {
                                    playbackPrefs.edit().apply {
                                        remove("recent_video_uris")
                                        remove("last_video_uri")
                                        remove("last_video_title")
                                        recentUris.forEach { remove(playbackPositionKey(it)) }
                                    }.apply()
                                    historyRevision++
                                }) { Text("Hapus riwayat") }
                            }
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = 156.dp),
                                contentPadding = PaddingValues(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                gridItems(items = recentVideos, key = { it.id }) { video ->
                                    VideoCard(
                                        video = video,
                                        onPlay = { onPlayVideo(video) },
                                        onDetails = { detailsVideo = video },
                                        onShare = { shareVideo(context, video) },
                                        onRename = { renameValue = video.name; renameVideo = video },
                                        onDelete = { deleteVideo = video }
                                    )
                                }
                            }
                        }
                    }
                }
                selectedTab == 0 && visible.isEmpty() -> EmptyState(videos.isNotEmpty()) {
                    selectedFolder = null
                    search = ""
                }
                else -> {
                    if (selectedTab == 0 && libraryMode == LibraryMode.FOLDERS) {
                        androidx.compose.foundation.lazy.LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            lazyItems(items = visibleFolders, key = { it.first }) { (path, count) ->
                                Card(onClick = { selectedFolder = path; libraryMode = LibraryMode.VIDEOS; libraryPrefs.edit().putString("library_mode", "videos").apply() }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                        Icon(Icons.Rounded.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Column(Modifier.weight(1f)) {
                                            Text(path.substringAfterLast('/').ifBlank { "Penyimpanan" }, style = MaterialTheme.typography.titleMedium)
                                            Text(path, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text("$count video", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    } else if (libraryLayout == LibraryLayout.GRID) {
                        LazyVerticalGrid(columns = GridCells.Adaptive(minSize = 156.dp), contentPadding = PaddingValues(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            gridItems(items = if (selectedTab == 2) recentVideos else visible, key = { it.id }) { video ->
                                VideoCard(video = video, onPlay = { onPlayVideo(video) }, onDetails = { detailsVideo = video }, onShare = { shareVideo(context, video) }, onRename = { renameValue = video.name; renameVideo = video }, onDelete = { deleteVideo = video })
                            }
                        }
                    } else {
                        androidx.compose.foundation.lazy.LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            lazyItems(items = if (selectedTab == 2) recentVideos else visible, key = { it.id }) { video ->
                                VideoListRow(video = video, onPlay = { onPlayVideo(video) }, onDetails = { detailsVideo = video }, onShare = { shareVideo(context, video) }, onRename = { renameValue = video.name; renameVideo = video }, onDelete = { deleteVideo = video })
                            }
                        }
                    }
                }
            }
        }
    }
    detailsVideo?.let { video ->
        VideoDetailsDialog(video = video, onDismiss = { detailsVideo = null })
    }
    renameVideo?.let { item ->
        AlertDialog(
            onDismissRequest = { renameVideo = null },
            title = { Text("Ganti nama video") },
            text = { OutlinedTextField(value = renameValue, onValueChange = { renameValue = it }, singleLine = true, label = { Text("Nama file") }) },
            confirmButton = {
                TextButton(onClick = {
                    val newName = renameValue.trim()
                    if (newName.isNotEmpty()) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            runCatching {
                                val sender = repository.createWriteRequest(item)
                                pendingFileOperation = "rename"; pendingRenameTarget = item; pendingRenameText = newName
                                fileConsentLauncher.launch(androidx.activity.result.IntentSenderRequest.Builder(sender!!).build())
                            }.onFailure { Toast.makeText(context, "Tidak dapat meminta izin mengubah video", Toast.LENGTH_SHORT).show() }
                        } else scope.launch { repository.renameVideo(item, newName); renameVideo = null; reload() }
                    }
                }) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { renameVideo = null }) { Text("Batal") } }
        )
    }
    deleteVideo?.let { item ->
        AlertDialog(
            onDismissRequest = { deleteVideo = null },
            title = { Text("Hapus video?") },
            text = { Text("Video ini akan dihapus dari perangkat: " + item.name) },
            confirmButton = {
                TextButton(onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        runCatching {
                            val sender = repository.createDeleteRequest(item)
                            pendingFileOperation = "delete"
                            fileConsentLauncher.launch(androidx.activity.result.IntentSenderRequest.Builder(sender!!).build())
                        }.onFailure { Toast.makeText(context, "Tidak dapat meminta izin menghapus video", Toast.LENGTH_SHORT).show() }
                    } else scope.launch { repository.deleteVideo(item); deleteVideo = null; reload() }
                }) { Text("Hapus") }
            },
            dismissButton = { TextButton(onClick = { deleteVideo = null }) { Text("Batal") } }
        )
    }
}

@Composable
private fun VideoCard(
    video: VideoItem,
    onPlay: () -> Unit,
    onDetails: () -> Unit,
    onShare: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    var thumbnail by remember(video.uri) { mutableStateOf<Bitmap?>(null) }
    var actionsExpanded by remember { mutableStateOf(false) }
    LaunchedEffect(video.uri) {
        thumbnail = withContext(Dispatchers.IO) {
            loadBestVideoThumbnail(context, video)
        }
    }
    Card(
        onClick = onPlay,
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
                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                    IconButton(onClick = onShare) { Icon(Icons.Rounded.Share, contentDescription = "Bagikan video") }
                    IconButton(onClick = onDetails) { Icon(Icons.Rounded.Info, contentDescription = "Detail video") }
                    Box {
                        IconButton(onClick = { actionsExpanded = true }) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "Aksi video")
                        }
                        DropdownMenu(expanded = actionsExpanded, onDismissRequest = { actionsExpanded = false }) {
                            DropdownMenuItem(text = { Text("Ganti nama") }, leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) }, onClick = { actionsExpanded = false; onRename() })
                            DropdownMenuItem(text = { Text("Hapus") }, leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null) }, onClick = { actionsExpanded = false; onDelete() })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoListRow(
    video: VideoItem,
    onPlay: () -> Unit,
    onDetails: () -> Unit,
    onShare: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    var thumbnail by remember(video.uri) { mutableStateOf<Bitmap?>(null) }
    var actionsExpanded by remember { mutableStateOf(false) }
    LaunchedEffect(video.uri) {
        thumbnail = withContext(Dispatchers.IO) { loadBestVideoThumbnail(context, video) }
    }
    Card(
        onClick = onPlay,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                Modifier.size(width = 112.dp, height = 72.dp).clip(RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (thumbnail != null) {
                    Image(bitmap = thumbnail!!.asImageBitmap(), contentDescription = video.name, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                } else {
                    Icon(Icons.Rounded.VideoFile, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(video.name, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text("${video.durationLabel} · ${video.sizeLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Box {
                IconButton(onClick = { actionsExpanded = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "Aksi video")
                }
                DropdownMenu(expanded = actionsExpanded, onDismissRequest = { actionsExpanded = false }) {
                    DropdownMenuItem(text = { Text("Bagikan") }, leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) }, onClick = { actionsExpanded = false; onShare() })
                    DropdownMenuItem(text = { Text("Detail") }, leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null) }, onClick = { actionsExpanded = false; onDetails() })
                    DropdownMenuItem(text = { Text("Ganti nama") }, leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) }, onClick = { actionsExpanded = false; onRename() })
                    DropdownMenuItem(text = { Text("Hapus") }, leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null) }, onClick = { actionsExpanded = false; onDelete() })
                }
            }
        }
    }
}

@Composable
private fun VideoDetailsDialog(video: VideoItem, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Detail video") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(video.name, style = MaterialTheme.typography.titleMedium)
                DetailLine("Resolusi", video.resolutionLabel)
                DetailLine("Format", video.mimeType)
                DetailLine("Durasi", video.durationLabel)
                DetailLine("Ukuran", video.sizeLabel)
                DetailLine("Folder", video.folderPath)
                DetailLine("Ditambahkan", DateFormat.getDateTimeInstance().format(Date(video.dateAddedSeconds * 1000)))
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Tutup") } }
    )
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

private fun loadBestVideoThumbnail(context: android.content.Context, video: VideoItem): Bitmap? {
    val mediaStoreThumbnail = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        runCatching {
            context.contentResolver.loadThumbnail(video.uri, android.util.Size(480, 270), CancellationSignal())
        }.getOrNull()
    } else null

    if (mediaStoreThumbnail != null && !isMostlyBlack(mediaStoreThumbnail)) {
        return mediaStoreThumbnail
    }
    mediaStoreThumbnail?.recycle()

    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(context, video.uri)
        val durationUs = (video.durationMs.coerceAtLeast(0L) * 1000L)
        val candidateTimes = linkedSetOf<Long>().apply {
            add(1_000_000L)
            if (durationUs > 0L) {
                add((durationUs / 10L).coerceAtLeast(500_000L))
                add((durationUs / 3L).coerceAtLeast(1_000_000L))
                add((durationUs / 2L).coerceAtLeast(1_000_000L))
            }
        }.filter { durationUs <= 0L || it < durationUs }

        var bestFrame: Bitmap? = null
        var bestBrightness = -1.0
        for (timeUs in candidateTimes) {
            val frame = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                retriever.getScaledFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 480, 270)
            } else {
                retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            } ?: continue
            val brightness = averageSampledBrightness(frame)
            if (brightness > bestBrightness) {
                if (bestFrame !== frame) bestFrame?.recycle()
                bestFrame = frame
                bestBrightness = brightness
            } else if (bestFrame !== frame) {
                frame.recycle()
            }
            if (bestBrightness >= 24.0) break
        }

        if (bestFrame != null && bestBrightness >= 12.0) bestFrame else {
            bestFrame?.recycle()
            null
        }
    } catch (_: Exception) {
        null
    } finally {
        runCatching { retriever.release() }
    }
}

private fun isMostlyBlack(bitmap: Bitmap): Boolean = averageSampledBrightness(bitmap) < 8.0

private fun averageSampledBrightness(bitmap: Bitmap): Double {
    if (bitmap.width <= 0 || bitmap.height <= 0) return 0.0
    val stepX = (bitmap.width / 8).coerceAtLeast(1)
    val stepY = (bitmap.height / 6).coerceAtLeast(1)
    var total = 0.0
    var count = 0
    for (y in 0 until bitmap.height step stepY) {
        for (x in 0 until bitmap.width step stepX) {
            val pixel = bitmap.getPixel(x, y)
            val luminance = 0.2126 * android.graphics.Color.red(pixel) +
                0.7152 * android.graphics.Color.green(pixel) +
                0.0722 * android.graphics.Color.blue(pixel)
            total += luminance
            count++
        }
    }
    return if (count == 0) 0.0 else total / count
}
private fun shareVideo(context: android.content.Context, video: VideoItem) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = video.mimeType
        putExtra(Intent.EXTRA_STREAM, video.uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching { context.startActivity(Intent.createChooser(intent, "Bagikan video")) }
        .onFailure { Toast.makeText(context, "Tidak dapat membagikan video", Toast.LENGTH_SHORT).show() }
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

private fun requestedVideoPermissions(): Array<String> = when {
    Build.VERSION.SDK_INT >= 34 -> arrayOf(
        Manifest.permission.READ_MEDIA_VIDEO,
        Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
    )
    Build.VERSION.SDK_INT >= 33 -> arrayOf(Manifest.permission.READ_MEDIA_VIDEO)
    else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
}

private fun hasVideoPermission(context: android.content.Context): Boolean {
    val videoGranted = ContextCompat.checkSelfPermission(
        context, Manifest.permission.READ_MEDIA_VIDEO
    ) == PackageManager.PERMISSION_GRANTED
    val selectedGranted = Build.VERSION.SDK_INT >= 34 &&
        ContextCompat.checkSelfPermission(
            context, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
        ) == PackageManager.PERMISSION_GRANTED
    val legacyGranted = Build.VERSION.SDK_INT < 33 &&
        ContextCompat.checkSelfPermission(
            context, Manifest.permission.READ_EXTERNAL_STORAGE
        ) == PackageManager.PERMISSION_GRANTED
    return videoGranted || selectedGranted || legacyGranted
}
