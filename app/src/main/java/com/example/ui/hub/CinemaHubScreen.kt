package com.example.ui.hub

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.HandSide
import com.example.model.PipState
import com.example.model.PlayerMode
import com.example.model.VideoItem
import com.example.model.VideoSourceType
import com.example.ui.theme.AmberOnPrimary
import com.example.ui.theme.CharcoalContainer
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.CinemaAmberSoft
import com.example.ui.theme.CinemaWhite
import com.example.ui.theme.GoldTelemetry
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MonoTelemetryStyle
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.OledBlack
import com.example.ui.theme.TungstenMuted

@Composable
fun CinemaHubScreen(
    sampleVideos: List<VideoItem>,
    savedVideos: List<VideoItem>,
    activeVideo: VideoItem?,
    handSide: HandSide,
    pipState: PipState,
    onPlayVideo: (VideoItem, Boolean) -> Unit,
    onPickPhotoPickerVideo: () -> Unit,
    onPickDocumentVideo: () -> Unit,
    onOpenAddUrlSheet: () -> Unit,
    onOpenSettingsSheet: () -> Unit,
    onRemoveSavedVideo: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val heroVideo = activeVideo ?: sampleVideos.first()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(OledBlack)
            .drawBehind {
                // Atmospheric cinema amber lens glow from top-right corner
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            CinemaAmber.copy(alpha = 0.14f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.85f, size.height * 0.06f),
                        radius = size.width * 0.85f,
                    ),
                    radius = size.width * 0.85f,
                    center = Offset(size.width * 0.85f, size.height * 0.06f),
                )
            },
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("cinema_hub_list"),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = if (pipState.mode == PlayerMode.IN_APP_PIP) 220.dp else 36.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // 1. Brand Header & Ergonomics Trigger
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(CinemaAmber),
                            )
                            Text(
                                text = "KinoArc",
                                style = MaterialTheme.typography.displaySmall,
                                color = CinemaWhite,
                            )
                        }
                        Text(
                            text = "100x INFINITE ZOOM · ${handSide.label.uppercase()} THUMB-ARC · ${pipState.aspectPreset.label} PIP",
                            style = MaterialTheme.typography.labelSmall,
                            color = TungstenMuted,
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(CharcoalContainer)
                            .border(1.dp, HairlineBorder, RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenSettingsSheet)
                            .testTag("open_settings_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Ergonomics and PiP settings",
                            tint = CinemaAmber,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }

            // 2. Hero Cinema Showcase Card
            item(key = "hero") {
                HeroShowcaseCard(
                    video = heroVideo,
                    isCurrentlyActive = activeVideo?.id == heroVideo.id,
                    onPlayFullscreen = { onPlayVideo(heroVideo, false) },
                    onLaunchInPip = { onPlayVideo(heroVideo, true) },
                )
            }

            // 3. Quick Video Sources Bar (Photo Picker / SAF / Stream URL)
            item(key = "sources") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SourceActionTile(
                        icon = Icons.Rounded.VideoLibrary,
                        title = "Local Video",
                        subtitle = "Photo Picker",
                        testTag = "source_local_picker_button",
                        onClick = onPickPhotoPickerVideo,
                        modifier = Modifier.weight(1f),
                    )
                    SourceActionTile(
                        icon = Icons.Rounded.FolderOpen,
                        title = "Browse Files",
                        subtitle = "MP4 / MKV",
                        testTag = "source_file_browser_button",
                        onClick = onPickDocumentVideo,
                        modifier = Modifier.weight(1f),
                    )
                    SourceActionTile(
                        icon = Icons.Rounded.Link,
                        title = "Stream URL",
                        subtitle = "MP4 / HLS",
                        highlighted = true,
                        testTag = "source_add_url_button",
                        onClick = onOpenAddUrlSheet,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // 4. Saved Streams & Local Recents
            item(key = "saved_header") {
                SectionLabel(
                    title = "SAVED STREAMS & LOCAL",
                    badge = "${savedVideos.size}",
                )
            }

            if (savedVideos.isEmpty()) {
                item(key = "saved_empty") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(ObsidianSurface)
                            .border(1.dp, HairlineBorder, RoundedCornerShape(18.dp))
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(CinemaAmberSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Movie,
                                contentDescription = null,
                                tint = CinemaAmber,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = "Your personal shelf is ready",
                                style = MaterialTheme.typography.titleSmall,
                                color = CinemaWhite,
                            )
                            Text(
                                text = "Import a device video or paste any .mp4 / .m3u8 stream link to keep it one tap away.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TungstenMuted,
                            )
                        }
                    }
                }
            } else {
                items(items = savedVideos, key = { it.id }) { item ->
                    SavedVideoRow(
                        video = item,
                        isPlayingNow = activeVideo?.uri == item.uri,
                        onPlay = { onPlayVideo(item, false) },
                        onPlayInPip = { onPlayVideo(item, true) },
                        onDelete = { onRemoveSavedVideo(item.id) },
                    )
                }
            }

            // 5. Curated Sample Cinema Clips
            item(key = "samples_header") {
                SectionLabel(
                    title = "CURATED SAMPLE CLIPS",
                    badge = "READY TO PLAY",
                )
            }

            items(items = sampleVideos, key = { it.id }) { sample ->
                SampleCinemaCard(
                    video = sample,
                    isActive = activeVideo?.id == sample.id,
                    onPlayFullscreen = { onPlayVideo(sample, false) },
                    onPlayInPip = { onPlayVideo(sample, true) },
                )
            }
        }
    }
}

@Composable
private fun HeroShowcaseCard(
    video: VideoItem,
    isCurrentlyActive: Boolean,
    onPlayFullscreen: () -> Unit,
    onLaunchInPip: () -> Unit,
) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(228.dp)
            .clip(shape)
            .background(CharcoalContainer)
            .border(1.dp, CinemaAmber.copy(alpha = 0.35f), shape)
            .clickable(onClick = onPlayFullscreen)
            .testTag("hero_showcase_card"),
    ) {
        Image(
            painter = painterResource(
                id = video.posterResId ?: R.drawable.img_poster_cinema_forest_1796871211283
            ),
            contentDescription = "${video.title} cinema poster",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            OledBlack.copy(alpha = 0.2f),
                            OledBlack.copy(alpha = 0.52f),
                            OledBlack.copy(alpha = 0.94f),
                        )
                    )
                ),
        )

        // Top Feature Telemetry Badges
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TelemetryPill(
                text = if (isCurrentlyActive) "NOW PLAYING" else "FEATURED",
                accent = true,
            )
            TelemetryPill(text = video.resolutionBadge, accent = false)
            if (video.durationLabel.isNotBlank()) {
                TelemetryPill(text = video.durationLabel, accent = false)
            }
        }

        // Bottom Title & Dual Launch Buttons
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = CinemaWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = video.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TungstenMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onPlayFullscreen,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CinemaAmber,
                        contentColor = AmberOnPrimary,
                    ),
                    modifier = Modifier
                        .weight(1.35f)
                        .height(48.dp)
                        .testTag("hero_play_button"),
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isCurrentlyActive) "Resume Cinema" else "Watch Fullscreen",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                OutlinedButton(
                    onClick = onLaunchInPip,
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, CinemaAmber.copy(alpha = 0.65f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ObsidianSurface.copy(alpha = 0.78f),
                        contentColor = GoldTelemetry,
                    ),
                    modifier = Modifier
                        .weight(0.95f)
                        .height(48.dp)
                        .testTag("hero_pip_button"),
                ) {
                    Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Mini PiP", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun SourceActionTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(if (highlighted) CinemaAmberSoft else CharcoalContainer)
            .border(
                width = 1.dp,
                color = if (highlighted) CinemaAmber.copy(alpha = 0.6f) else HairlineBorder,
                shape = shape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = if (highlighted) CinemaAmber else CinemaWhite,
            modifier = Modifier.size(22.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = CinemaWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlighted) GoldTelemetry else TungstenMuted,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SavedVideoRow(
    video: VideoItem,
    isPlayingNow: Boolean,
    onPlay: () -> Unit,
    onPlayInPip: () -> Unit,
    onDelete: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(CharcoalContainer)
            .border(
                width = 1.dp,
                color = if (isPlayingNow) CinemaAmber else HairlineBorder,
                shape = shape,
            )
            .clickable(onClick = onPlay)
            .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp)
            .testTag("saved_video_row_${video.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (isPlayingNow) CinemaAmber else CharcoalElevated),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (video.sourceType == VideoSourceType.LOCAL) {
                    Icons.Rounded.VideoLibrary
                } else {
                    Icons.Rounded.Link
                },
                contentDescription = null,
                tint = if (isPlayingNow) AmberOnPrimary else CinemaAmber,
                modifier = Modifier.size(20.dp),
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = CinemaWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Text(
                    text = video.resolutionBadge,
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldTelemetry,
                )
            }
            Text(
                text = video.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TungstenMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        IconButton(
            onClick = onPlayInPip,
            modifier = Modifier
                .size(44.dp)
                .testTag("saved_pip_btn_${video.id}"),
        ) {
            Icon(
                imageVector = Icons.Rounded.PictureInPictureAlt,
                contentDescription = "Open ${video.title} in PiP",
                tint = CinemaAmber,
                modifier = Modifier.size(20.dp),
            )
        }

        IconButton(
            onClick = onDelete,
            modifier = Modifier
                .size(44.dp)
                .testTag("saved_delete_btn_${video.id}"),
        ) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "Remove ${video.title}",
                tint = TungstenMuted,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun SampleCinemaCard(
    video: VideoItem,
    isActive: Boolean,
    onPlayFullscreen: () -> Unit,
    onPlayInPip: () -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(CharcoalContainer)
            .border(
                width = 1.dp,
                color = if (isActive) CinemaAmber else HairlineBorder,
                shape = shape,
            )
            .clickable(onClick = onPlayFullscreen)
            .padding(10.dp)
            .testTag("sample_card_${video.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .width(122.dp)
                .height(78.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(OledBlack),
        ) {
            Image(
                painter = painterResource(
                    id = video.posterResId ?: R.drawable.img_poster_cinema_forest_1796871211283
                ),
                contentDescription = "${video.title} thumbnail",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(OledBlack.copy(alpha = 0.82f))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(
                    text = video.durationLabel,
                    style = MonoTelemetryStyle,
                    color = GoldTelemetry,
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = video.resolutionBadge,
                style = MaterialTheme.typography.labelSmall,
                color = CinemaAmber,
            )
            Text(
                text = video.title,
                style = MaterialTheme.typography.titleMedium,
                color = CinemaWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = video.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TungstenMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        IconButton(
            onClick = onPlayInPip,
            modifier = Modifier
                .size(48.dp)
                .testTag("sample_pip_button_${video.id}"),
        ) {
            Icon(
                imageVector = Icons.Rounded.PictureInPictureAlt,
                contentDescription = "Launch ${video.title} in PiP",
                tint = CinemaAmber,
                modifier = Modifier.size(21.dp),
            )
        }
    }
}

@Composable
private fun SectionLabel(
    title: String,
    badge: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = TungstenMuted,
        )
        Text(
            text = badge,
            style = MaterialTheme.typography.labelSmall,
            color = CinemaAmber,
        )
    }
}

@Composable
private fun TelemetryPill(
    text: String,
    accent: Boolean,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (accent) CinemaAmber else OledBlack.copy(alpha = 0.72f))
            .border(
                width = 1.dp,
                color = if (accent) GoldTelemetry else HairlineBorder,
                shape = RoundedCornerShape(8.dp),
            )
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = if (accent) AmberOnPrimary else CinemaWhite,
        )
    }
}
