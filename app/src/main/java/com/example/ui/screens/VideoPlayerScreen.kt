package com.example.ui.screens

import android.app.Activity
import android.content.pm.ActivityInfo
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.data.findActivity
import com.example.data.isDirectMediaStreamUrl
import com.example.data.openExternalUrl
import com.example.ui.components.FlixoraGradientButton
import com.example.ui.theme.FlixoraBg
import com.example.ui.theme.FlixoraBorder
import com.example.ui.theme.FlixoraCyanLight
import com.example.ui.theme.FlixoraError
import com.example.ui.theme.FlixoraSurface
import com.example.ui.theme.FlixoraTextPrimary
import com.example.ui.theme.FlixoraTextSecondary
import com.example.viewmodel.ActivePlayback
import com.example.viewmodel.FlixoraViewModel
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerScreen(
    playback: ActivePlayback,
    viewModel: FlixoraViewModel,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    var isBuffering by remember { mutableStateOf(true) }
    var playerError by remember { mutableStateOf<String?>(null) }
    var isFullscreen by remember { mutableStateOf(false) }

    val canPlayInline = remember(playback.streamUrl) {
        playback.streamUrl.startsWith("https://", true) || playback.streamUrl.startsWith("http://", true)
    }

    val exoPlayer = remember(playback.streamUrl) {
        if (!canPlayInline) null
        else ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(playback.streamUrl))
            if (playback.startPositionMs > 0L) seekTo(playback.startPositionMs)
            playWhenReady = true
            prepare()
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                isBuffering = state == Player.STATE_BUFFERING
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                playerError = if (!isDirectMediaStreamUrl(playback.streamUrl)) {
                    "This streaming link appears to be an external page rather than a direct video stream."
                } else {
                    error.localizedMessage ?: "Playback failed. Try opening externally."
                }
            }
        }
        exoPlayer?.addListener(listener)
        onDispose {
            exoPlayer?.let { p ->
                val pos = p.currentPosition
                val dur = p.duration
                if (dur > 0L && pos > 1000L) {
                    viewModel.savePlaybackProgress(playback, pos, dur)
                }
                p.removeListener(listener)
                p.release()
            }
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    // Periodically persist watch progress for Continue Watching rail
    LaunchedEffect(exoPlayer) {
        while (exoPlayer != null) {
            delay(15_000L)
            if (exoPlayer.isPlaying && exoPlayer.duration > 0L) {
                viewModel.savePlaybackProgress(playback, exoPlayer.currentPosition, exoPlayer.duration)
            }
        }
    }

    BackHandler {
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        onClose()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        // Player Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                onClose()
            }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Close player", tint = FlixoraTextPrimary)
            }
            Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
                Text(
                    text = playback.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = FlixoraTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (playback.subtitle.isNotBlank()) {
                    Text(
                        text = playback.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = FlixoraCyanLight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(
                onClick = {
                    isFullscreen = !isFullscreen
                    activity?.setFullscreenOrientation(isFullscreen)
                }
            ) {
                Icon(
                    imageVector = if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                    contentDescription = "Toggle fullscreen",
                    tint = FlixoraTextPrimary
                )
            }
        }

        // Video Area
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (isFullscreen) Modifier.weight(1f) else Modifier.aspectRatio(16f / 9f))
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            if (exoPlayer != null && playerError == null) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = exoPlayer
                            useController = true
                            layoutParams = FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
                if (isBuffering) {
                    CircularProgressIndicator(color = FlixoraCyanLight)
                }
            } else {
                Column(
                    modifier = Modifier
                        .padding(24.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(FlixoraSurface)
                        .border(1.dp, FlixoraBorder, RoundedCornerShape(18.dp))
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = FlixoraError, modifier = Modifier.size(34.dp))
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = playerError ?: "In-app playback unavailable for this URL.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = FlixoraTextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(14.dp))
                    FlixoraGradientButton(
                        text = "Open in External Player",
                        icon = Icons.AutoMirrored.Rounded.OpenInNew,
                        onClick = { openExternalUrl(context, playback.streamUrl, "stream") },
                        testTag = "open_external_player_button"
                    )
                }
            }
        }

        if (!isFullscreen) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(FlixoraBg)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Streaming Options",
                    style = MaterialTheme.typography.titleMedium,
                    color = FlixoraTextPrimary
                )
                Text(
                    text = "Use the in-app player for direct MP4/HLS streams, or launch an external player or browser if preferred.",
                    style = MaterialTheme.typography.bodySmall,
                    color = FlixoraTextSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { openExternalUrl(context, playback.streamUrl, "stream") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("External Player", maxLines = 1)
                    }
                    if (playback.downloadUrl.isNotBlank()) {
                        FlixoraGradientButton(
                            text = "Download",
                            icon = Icons.Rounded.Download,
                            onClick = {
                                val key = if (playback.episodeId.isNotBlank()) "episode_${playback.episodeId}" else "movie_${playback.contentId}"
                                viewModel.startDownload(context, key, playback.downloadUrl, "${playback.title} ${playback.episodeLabel}".trim())
                            },
                            modifier = Modifier.weight(1f).height(48.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun Activity.setFullscreenOrientation(fullscreen: Boolean) {
    requestedOrientation = if (fullscreen) {
        ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
    } else {
        ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    }
}
