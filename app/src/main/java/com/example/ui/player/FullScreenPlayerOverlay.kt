package com.example.ui.player

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.exoplayer.ExoPlayer
import com.example.model.ArcSubPanel
import com.example.model.HandSide
import com.example.model.PipAspectPreset
import com.example.model.PipSizePreset
import com.example.model.PipState
import com.example.model.PlaybackState
import com.example.model.ThumbArcState
import com.example.model.VideoItem
import com.example.model.ZoomViewportState
import com.example.model.formatTimecode
import com.example.ui.theme.AmberOnPrimary
import com.example.ui.theme.CharcoalContainer
import com.example.ui.theme.CharcoalHigh
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.CinemaWhite
import com.example.ui.theme.GoldTelemetry
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MonoTelemetryStyle
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.OledBlack
import com.example.ui.theme.TungstenMuted
import kotlinx.coroutines.delay

@Composable
fun FullScreenPlayerOverlay(
    exoPlayer: ExoPlayer,
    videoItem: VideoItem,
    playbackState: PlaybackState,
    viewportState: ZoomViewportState,
    thumbArcState: ThumbArcState,
    pipState: PipState,
    isSystemPipMode: Boolean,
    statusBanner: String?,
    onBackToHub: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekBy: (Long) -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleMute: () -> Unit,
    onRetryPlayback: () -> Unit,
    onDoubleTapZoom: (Float, Float, Float, Float) -> Unit,
    onTransformZoom: (Float, Float, Float, Float, Float, Float, Float) -> Unit,
    onSetZoomScale: (Float, Float, Float) -> Unit,
    onStepZoom: (Float, Float, Float) -> Unit,
    onResetZoom: () -> Unit,
    onToggleArcExpanded: () -> Unit,
    onVerticalBiasChange: (Float, Boolean) -> Unit,
    onSelectArcSubPanel: (ArcSubPanel) -> Unit,
    onSetSpeed: (Float) -> Unit,
    onFlipHandSide: () -> Unit,
    onToggleLocked: () -> Unit,
    onToggleHud: () -> Unit,
    onEnterInAppPip: () -> Unit,
    onEnterSystemPip: () -> Unit,
    onSelectPipSizePreset: (PipSizePreset) -> Unit,
    onSelectPipAspectPreset: (PipAspectPreset) -> Unit,
    onPipWidthChange: (Float, Boolean) -> Unit,
) {
    var containerW by remember { mutableFloatStateOf(1080f) }
    var containerH by remember { mutableFloatStateOf(1920f) }
    var seekPreviewDeltaMs by remember { mutableLongStateOf(0L) }
    var showSeekFeedback by remember { mutableStateOf(false) }

    LaunchedEffect(seekPreviewDeltaMs, showSeekFeedback) {
        if (showSeekFeedback) {
            delay(900L)
            showSeekFeedback = false
            seekPreviewDeltaMs = 0L
        }
    }

    // Pressing system Back minimizes smoothly to In-App PiP instead of killing playback
    BackHandler(enabled = !isSystemPipMode) {
        onBackToHub()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OledBlack)
            .testTag("fullscreen_player_root"),
    ) {
        // 1. Live Zoomable TextureView Video Canvas
        ZoomableVideoSurface(
            exoPlayer = exoPlayer,
            viewportState = viewportState,
            gesturesEnabled = !isSystemPipMode,
            isControlsLocked = thumbArcState.isLocked,
            modifier = Modifier.fillMaxSize(),
            onSingleTap = {
                if (!thumbArcState.isLocked) onToggleHud()
            },
            onDoubleTap = onDoubleTapZoom,
            onTransform = onTransformZoom,
            onHorizontalSeekDelta = { delta ->
                onSeekBy(delta)
                seekPreviewDeltaMs += delta
                showSeekFeedback = true
            },
            onContainerMeasured = { w, h ->
                containerW = w
                containerH = h
            },
        )

        // In System PiP mode, keep the zoomed cinema frame 100% pure with zero overlays
        if (isSystemPipMode) return@Box

        // 2. Buffering Spinner / Playback Error State
        if (playbackState.isBuffering && playbackState.errorMessage == null) {
            CircularProgressIndicator(
                color = CinemaAmber,
                trackColor = CharcoalHigh,
                strokeWidth = 3.dp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(44.dp),
            )
        }

        if (playbackState.errorMessage != null) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 28.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(ObsidianSurface.copy(alpha = 0.94f))
                    .border(1.dp, HairlineBorder, RoundedCornerShape(20.dp))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Playback Interrupted",
                    style = MaterialTheme.typography.titleMedium,
                    color = CinemaWhite,
                )
                Text(
                    text = playbackState.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = TungstenMuted,
                )
                Button(
                    onClick = onRetryPlayback,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CinemaAmber,
                        contentColor = AmberOnPrimary,
                    ),
                    modifier = Modifier.testTag("retry_playback_button"),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Retry Stream")
                }
            }
        }

        // 3. Live Horizontal Swipe-Seek Feedback Pill
        AnimatedVisibility(
            visible = showSeekFeedback && seekPreviewDeltaMs != 0L,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center),
        ) {
            val sign = if (seekPreviewDeltaMs > 0) "+" else "-"
            val sec = kotlin.math.abs(seekPreviewDeltaMs) / 1000L
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(ObsidianSurface.copy(alpha = 0.88f))
                    .border(1.dp, CinemaAmber, RoundedCornerShape(14.dp))
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(
                    text = "$sign${sec}s  ·  ${formatTimecode(playbackState.positionMs)}",
                    style = MonoTelemetryStyle,
                    color = GoldTelemetry,
                )
            }
        }

        // 4. Top Cinema Bar (hidden when locked or HUD toggled off)
        AnimatedVisibility(
            visible = thumbArcState.showHud && !thumbArcState.isLocked,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(OledBlack.copy(alpha = 0.86f), Color.Transparent),
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconButton(
                    onClick = onBackToHub,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("player_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Minimize to In-App PiP and return to hub",
                        tint = CinemaWhite,
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = videoItem.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = CinemaWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = videoItem.resolutionBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = CinemaAmber,
                        )
                        Text(
                            text = "· ${thumbArcState.handSide.label} Arc",
                            style = MaterialTheme.typography.labelSmall,
                            color = TungstenMuted,
                        )
                    }
                }

                IconButton(
                    onClick = onToggleMute,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("player_mute_button"),
                ) {
                    Icon(
                        imageVector = if (playbackState.isMuted) {
                            Icons.AutoMirrored.Rounded.VolumeOff
                        } else {
                            Icons.AutoMirrored.Rounded.VolumeUp
                        },
                        contentDescription = if (playbackState.isMuted) "Unmute audio" else "Mute audio",
                        tint = if (playbackState.isMuted) CinemaAmber else CinemaWhite,
                    )
                }

                IconButton(
                    onClick = onEnterInAppPip,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("topbar_in_app_pip_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PictureInPictureAlt,
                        contentDescription = "Enter resizable In-App PiP",
                        tint = CinemaWhite,
                    )
                }

                IconButton(
                    onClick = onEnterSystemPip,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("topbar_system_pip_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInNew,
                        contentDescription = "Enter Android System PiP",
                        tint = CinemaAmber,
                    )
                }

                IconButton(
                    onClick = onToggleLocked,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("player_lock_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LockOpen,
                        contentDescription = "Lock screen controls",
                        tint = CinemaWhite,
                    )
                }
            }
        }

        // 5. Zoom Navigator Mini-Map (positioned opposite the active Thumb-Arc edge!)
        ZoomMiniMapOverlay(
            viewportState = viewportState,
            containerWidthPx = containerW,
            containerHeightPx = containerH,
            onResetZoom = onResetZoom,
            modifier = Modifier
                .align(
                    if (thumbArcState.handSide == HandSide.RIGHT) Alignment.TopStart else Alignment.TopEnd
                )
                .statusBarsPadding()
                .padding(top = 68.dp, start = 16.dp, end = 16.dp),
        )

        // 6. Status Toast Banner (e.g., Hand Flipped)
        AnimatedVisibility(
            visible = statusBanner != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 70.dp),
        ) {
            statusBanner?.let { msg ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(CharcoalContainer.copy(alpha = 0.92f))
                        .border(1.dp, CinemaAmber.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelMedium,
                        color = GoldTelemetry,
                    )
                }
            }
        }

        // 7. Floating Side Thumb-Arc (always reachable when unlocked)
        if (!thumbArcState.isLocked) {
            FloatingSideThumbArc(
                thumbArcState = thumbArcState,
                playbackState = playbackState,
                viewportState = viewportState,
                pipState = pipState,
                onToggleExpanded = onToggleArcExpanded,
                onVerticalBiasChange = onVerticalBiasChange,
                onTogglePlayPause = onTogglePlayPause,
                onSeekBy = onSeekBy,
                onSelectSubPanel = onSelectArcSubPanel,
                onSetZoomScale = { scale -> onSetZoomScale(scale, containerW, containerH) },
                onStepZoom = { mult -> onStepZoom(mult, containerW, containerH) },
                onResetZoom = onResetZoom,
                onSetSpeed = onSetSpeed,
                onFlipHandSide = onFlipHandSide,
                onEnterInAppPip = onEnterInAppPip,
                onEnterSystemPip = onEnterSystemPip,
                onSelectPipSizePreset = onSelectPipSizePreset,
                onSelectPipAspectPreset = onSelectPipAspectPreset,
                onPipWidthChange = onPipWidthChange,
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            )
        } else {
            // Controls Locked floating unlock pill
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 28.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(ObsidianSurface.copy(alpha = 0.9f))
                    .border(1.dp, CinemaAmber, RoundedCornerShape(24.dp))
                    .clickable(onClick = onToggleLocked)
                    .padding(horizontal = 18.dp, vertical = 12.dp)
                    .testTag("unlock_controls_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Unlock screen controls",
                    tint = CinemaAmber,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Controls Locked · Tap to Unlock",
                    style = MaterialTheme.typography.labelLarge,
                    color = CinemaWhite,
                )
            }
        }

        // 8. Bottom Precision Scrub Rail & Mono Timecode Bar
        AnimatedVisibility(
            visible = thumbArcState.showHud && !thumbArcState.isLocked,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            val duration = playbackState.durationMs.coerceAtLeast(1L)
            val progress = (playbackState.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, OledBlack.copy(alpha = 0.9f)),
                        )
                    )
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${formatTimecode(playbackState.positionMs)} / ${formatTimecode(playbackState.durationMs)}",
                        style = MonoTelemetryStyle,
                        color = CinemaWhite,
                        modifier = Modifier.testTag("player_timecode"),
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "PINCH OR USE ARC TO ZOOM TO 100x",
                            style = MaterialTheme.typography.labelSmall,
                            color = TungstenMuted,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Slider(
                    value = progress,
                    onValueChange = { frac ->
                        onSeekTo((frac * duration).toLong())
                    },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = CinemaAmber,
                        activeTrackColor = CinemaAmber,
                        inactiveTrackColor = CharcoalHigh,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("player_scrub_slider"),
                )
            }
        }
    }
}
