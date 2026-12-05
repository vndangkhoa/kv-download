package com.kvdownload.app.ui.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.kvdownload.app.player.AppPlayerController
import com.kvdownload.app.player.MediaKind
import com.kvdownload.app.ui.theme.LocalAstryxPalette
import com.kvdownload.app.ui.theme.tabular

@Composable
fun PersistentMiniPlayer(
    controller: AppPlayerController,
    modifier: Modifier = Modifier,
    dockedInSidebar: Boolean = false
) {
    val req by controller.currentRequest.collectAsState()
    val isExpanded by controller.isExpanded.collectAsState()
    if (req == null || isExpanded) return

    val active = req!!
    val palette = LocalAstryxPalette.current
    val isPlaying by controller.isPlaying.collectAsState()
    val isBuffering by controller.isBuffering.collectAsState()
    val isEnded by controller.isEnded.collectAsState()
    val pos by controller.currentPositionMs.collectAsState()
    val dur by controller.durationMs.collectAsState()

    val progress = if (dur > 0L) (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f) else 0f
    val shape = RoundedCornerShape(if (dockedInSidebar) 14.dp else 20.dp)

    Surface(
        modifier = modifier
            .then(
                if (dockedInSidebar) Modifier
                else Modifier.shadow(
                    elevation = 10.dp,
                    shape = shape,
                    ambientColor = Color.Black.copy(alpha = if (palette.isDark) 0.45f else 0.14f),
                    spotColor = Color.Black.copy(alpha = if (palette.isDark) 0.45f else 0.14f)
                )
            )
            .clip(shape)
            .clickable { controller.expandPlayer() },
        shape = shape,
        color = if (dockedInSidebar) palette.muted else palette.glassChrome,
        border = BorderStroke(0.75.dp, if (dockedInSidebar) palette.borderSubtle else palette.glassRim)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(if (dockedInSidebar) 42.dp else 48.dp, 36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.surface),
                    contentAlignment = Alignment.Center
                ) {
                    if (!active.thumbnailUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = active.thumbnailUrl,
                            contentDescription = null,
                            modifier = Modifier.matchParentSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Icon(
                            imageVector = if (active.kind == MediaKind.AUDIO) Icons.Default.Audiotrack else Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = palette.accentText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = active.title,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val timeText = if (dur > 0L) {
                        "${AppPlayerController.formatDurationMs(pos)} / ${AppPlayerController.formatDurationMs(dur)}"
                    } else {
                        active.subtitle ?: if (isBuffering) "Buffering..." else "Ready"
                    }
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (isBuffering) {
                    Box(
                        modifier = Modifier.size(44.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = palette.accent
                        )
                    }
                } else {
                    IconButton(
                        onClick = { controller.togglePlayPause() },
                        modifier = Modifier.sizeIn(minWidth = 44.dp, minHeight = 44.dp)
                    ) {
                        Icon(
                            imageVector = when {
                                isEnded -> Icons.Default.Replay
                                isPlaying -> Icons.Default.Pause
                                else -> Icons.Default.PlayArrow
                            },
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = palette.textPrimary
                        )
                    }
                }

                if (!dockedInSidebar) {
                    IconButton(
                        onClick = { controller.setFullscreen(true) },
                        modifier = Modifier.sizeIn(minWidth = 44.dp, minHeight = 44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Fullscreen,
                            contentDescription = "Fullscreen",
                            tint = palette.accentText
                        )
                    }
                }

                IconButton(
                    onClick = { controller.close() },
                    modifier = Modifier.sizeIn(minWidth = 44.dp, minHeight = 44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close player",
                        tint = palette.textSecondary
                    )
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp),
                color = palette.accent,
                trackColor = Color.Transparent,
                strokeCap = StrokeCap.Round
            )
        }
    }
}
