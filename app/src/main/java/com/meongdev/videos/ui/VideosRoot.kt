package com.meongdev.videos.ui

import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
fun VideosRoot() {
    val context = LocalContext.current
    val dark = isSystemInDarkTheme()
    val scheme = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && dark -> dynamicDarkColorScheme(context)
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> dynamicLightColorScheme(context)
        dark -> darkColorScheme()
        else -> lightColorScheme()
    }
    var selectedVideo by remember { mutableStateOf<Pair<String, String>?>(null) }
    MaterialTheme(
        colorScheme = scheme,
        shapes = Shapes(
            extraSmall = RoundedCornerShape(8.dp),
            small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(18.dp),
            large = RoundedCornerShape(24.dp),
            extraLarge = RoundedCornerShape(32.dp)
        )
    ) {
        val current = selectedVideo
        // Keep the library composed while the player is visible. The library owns
        // asynchronous work launched from rememberCoroutineScope(); removing it
        // during navigation can leave callbacks holding a scope that has already
        // left the composition. The player is drawn above it and owns the full
        // screen, while the library state and scope remain alive underneath.
        Box(modifier = Modifier.fillMaxSize()) {
            VideoLibraryScreen(onPlayVideo = { video ->
                selectedVideo = video.uri.toString() to video.name
            })
            if (current != null) {
                VideoPlayerScreen(
                    uriText = current.first,
                    title = current.second,
                    onBack = { selectedVideo = null }
                )
            }
        }
    }
}
