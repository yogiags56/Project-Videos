package com.meongdev.videos.ui

import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private const val SETTINGS_PREFS = "videos_settings"
private const val KEY_PLAYER_ORIENTATION = "player_orientation"
private const val KEY_INCLUDED_FOLDERS = "included_folders"
private const val GITHUB_URL = "https://github.com/yogiags56/Project-Videos"

fun playerOrientationPreference(context: Context): Int {
    val value = context.getSharedPreferences(SETTINGS_PREFS, Context.MODE_PRIVATE)
        .getString(KEY_PLAYER_ORIENTATION, "sensor")
    return when (value) {
        "portrait" -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        "landscape" -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        else -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }
}

fun isVideoFolderIncluded(context: Context, folderPath: String, allFolders: Set<String>): Boolean {
    val prefs = context.getSharedPreferences(SETTINGS_PREFS, Context.MODE_PRIVATE)
    val saved = prefs.getStringSet(KEY_INCLUDED_FOLDERS, null)
    return saved == null || saved.contains(folderPath)
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    folders: List<Pair<String, Int>>,
    onBackToVideos: () -> Unit,
    onIncludedFoldersChanged: () -> Unit = {}
) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(SETTINGS_PREFS, Context.MODE_PRIVATE) }
    var orientation by remember { mutableStateOf(prefs.getString(KEY_PLAYER_ORIENTATION, "sensor") ?: "sensor") }
    val allPaths = remember(folders) { folders.map { it.first }.toSet() }
    var includedFolders by remember(folders) {
        mutableStateOf(prefs.getStringSet(KEY_INCLUDED_FOLDERS, null)?.toSet() ?: allPaths)
    }
    var showAbout by remember { mutableStateOf(false) }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Pemutar video", style = MaterialTheme.typography.titleLarge)
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Rounded.ScreenRotation, contentDescription = null)
                            Column {
                                Text("Orientasi pemutar", style = MaterialTheme.typography.titleMedium)
                                Text("Orientasi otomatis diterapkan setiap kali video dibuka.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        listOf("sensor" to "Ikuti sensor", "portrait" to "Potret", "landscape" to "Lanskap").forEach { (value, label) ->
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = orientation == value, onClick = {
                                    orientation = value
                                    prefs.edit().putString(KEY_PLAYER_ORIENTATION, value).apply()
                                })
                                Text(label)
                            }
                        }
                    }
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Folder, contentDescription = null)
                    Text("Folder video", style = MaterialTheme.typography.titleLarge)
                }
                Text("Pilih folder yang ingin ditampilkan di pustaka. Folder baru akan terdeteksi otomatis; kamu dapat mengaktifkannya di sini.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = {
                        includedFolders = allPaths
                        prefs.edit().putStringSet(KEY_INCLUDED_FOLDERS, allPaths).apply()
                        onIncludedFoldersChanged()
                    }) { Text("Pilih semua") }
                    TextButton(onClick = {
                        includedFolders = emptySet()
                        prefs.edit().putStringSet(KEY_INCLUDED_FOLDERS, emptySet()).apply()
                        onIncludedFoldersChanged()
                    }) { Text("Kosongkan") }
                }
            }
            if (folders.isEmpty()) {
                item { Text("Belum ada folder video yang terdeteksi.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            } else {
                items(folders, key = { it.first }) { (path, count) ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = includedFolders.contains(path),
                            onCheckedChange = { checked ->
                                includedFolders = if (checked) includedFolders + path else includedFolders - path
                                prefs.edit().putStringSet(KEY_INCLUDED_FOLDERS, includedFolders).apply()
                                onIncludedFoldersChanged()
                            }
                        )
                        Column(Modifier.weight(1f)) {
                            Text(path.substringAfterLast('/').ifBlank { "Penyimpanan" })
                            Text(path, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("$count video", style = MaterialTheme.typography.labelMedium)
                    }
                    Divider()
                }
            }
            item {
                Card(onClick = { showAbout = true }, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Rounded.Info, contentDescription = null)
                        Column(Modifier.weight(1f)) {
                            Text("Tentang Videos", style = MaterialTheme.typography.titleMedium)
                            Text("Versi aplikasi, basis pemutar, dan sumber proyek.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null)
                    }
                }
            }
            item {
                Button(onClick = onBackToVideos, modifier = Modifier.fillMaxWidth()) { Text("Kembali ke video") }
            }
        }

    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false },
            title = { Text("Videos") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Versi aplikasi: 0.1.0")
                    Text("Basis pemutar: LibVLC Android 3.7.8")
                    Text("Antarmuka: Kotlin + Jetpack Compose")
                    Text("Proyek sumber terbuka:")
                    Text(GITHUB_URL, color = MaterialTheme.colorScheme.primary)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showAbout = false
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(GITHUB_URL))) }
                }) { Text("Buka GitHub") }
            },
            dismissButton = { TextButton(onClick = { showAbout = false }) { Text("Tutup") } }
        )
    }
}
