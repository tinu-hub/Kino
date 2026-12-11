package com.example.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.media3.exoplayer.ExoPlayer
import com.example.model.PipAspectPreset
import com.example.model.PipSizePreset
import com.example.model.PipState
import com.example.model.PlaybackState
import com.example.model.ZoomViewportState
import com.example.ui.theme.AmberOnPrimary
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.CinemaWhite
import com.example.ui.theme.GoldTelemetry
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MonoTelemetryStyle
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.OledBlack
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun AdjustableInAppPipOverlay(
    exoPlayer: ExoPlayer,
    playbackState: PlaybackState,
    viewportState: ZoomViewportState,
    pipState: PipState,
    onTogglePlayPause: () -> Unit,
    onExpandFullscreen: () -> Unit,
    onPromoteToSystemPip: () -> Unit,
    onClosePip: () -> Unit,
    onTogglePipControls: () -> Unit,
    onUpdatePosition: (Float, Float) -> Unit,
    onResizeWidthDp: (Float, Boolean) -> Unit,
    onSelectSizePreset: (PipSizePreset) -> Unit,
    onCycleAspectPreset: (PipAspectPreset) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    var isResizingLive by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(10.dp),
    ) {
        val maxAvailWidthDp = (maxWidth.value - 4f).coerceAtLeast(PipState.MIN_PIP_WIDTH_DP)
        val clampedTargetWidth = pipState.inAppWidthDp.coerceIn(
            PipState.MIN_PIP_WIDTH_DP,
            minOf(PipState.MAX_PIP_WIDTH_DP, maxAvailWidthDp),
        )

        val animatedWidth by animateDpAsState(
            targetValue = clampedTargetWidth.dp,
            animationSpec = if (isResizingLive) {
                spring(stiffness = Spring.StiffnessHigh)
            } else {
                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
            },
            label = "pip_width_anim",
        )

        val aspectFloat = pipState.aspectPreset.resolveFloatRatio(
            playbackState.videoWidth,
            playbackState.videoHeight,
        )
        val rawHeightDp = (animatedWidth.value / aspectFloat).coerceIn(106f, (maxHeight.value * 0.62f).coerceAtLeast(140f))
        val pipHeight = rawHeightDp.dp

        val maxOffsetXPx = with(density) { (maxWidth - animatedWidth).coerceAtLeast(0.dp).toPx() }
        val maxOffsetYPx = with(density) { (maxHeight - pipHeight).coerceAtLeast(0.dp).toPx() }

        val currentOffsetXPx = (pipState.positionXFraction * maxOffsetXPx).coerceIn(0f, maxOffsetXPx)
        val currentOffsetYPx = (pipState.positionYFraction * maxOffsetYPx).coerceIn(0f, maxOffsetYPx)

        var liveX by remember(maxOffsetXPx) { mutableFloatStateOf(currentOffsetXPx) }
        var liveY by remember(maxOffsetYPx) { mutableFloatStateOf(currentOffsetYPx) }
        liveX = currentOffsetXPx
        liveY = currentOffsetYPx

        val pipShape = RoundedCornerShape(18.dp)

        Box(
            modifier = Modifier
                .offset { IntOffset(liveX.roundToInt(), liveY.roundToInt()) }
                .width(animatedWidth)
                .height(pipHeight)
                .shadow(18.dp, pipShape, ambientColor = CinemaAmber.copy(alpha = 0.25f))
                .clip(pipShape)
                .background(OledBlack)
                .border(
                    width = if (isResizingLive) 2.dp else 1.4.dp,
                    color = if (isResizingLive) GoldTelemetry else CinemaAmber.copy(alpha = 0.85f),
                    shape = pipShape,
                )
                .pointerInput(maxOffsetXPx, maxOffsetYPx, pipState.inAppWidthDp) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        // Pinch directly on the PiP window to resize continuously
                        if (abs(zoom - 1f) > 0.004f) {
                            isResizingLive = true
                            val nextW = (pipState.inAppWidthDp * zoom).coerceIn(
                                PipState.MIN_PIP_WIDTH_DP,
                                minOf(PipState.MAX_PIP_WIDTH_DP, maxAvailWidthDp),
                            )
                            onResizeWidthDp(nextW, false)
                        } else {
                            isResizingLive = false
                        }
                        // Drag anywhere to reposition within safe margins
                        if (pan != Offset.Zero) {
                            val nx = (liveX + pan.x).coerceIn(0f, maxOffsetXPx)
                            val ny = (liveY + pan.y).coerceIn(0f, maxOffsetYPx)
                            liveX = nx
                            liveY = ny
                            val fx = if (maxOffsetXPx > 0f) nx / maxOffsetXPx else 0f
                            val fy = if (maxOffsetYPx > 0f) ny / maxOffsetYPx else 0f
                            onUpdatePosition(fx, fy)
                        }
                    }
                }
                .clickable(onClick = onTogglePipControls)
                .testTag("in_app_pip_window"),
        ) {
            // Live Video Surface preserving current zoom state seamlessly
            ZoomableVideoSurface(
                exoPlayer = exoPlayer,
                viewportState = viewportState,
                gesturesEnabled = false,
                isControlsLocked = true,
                modifier = Modifier.fillMaxSize(),
            )

            // Subtle vignette + Interactive PiP Controls Overlay
            AnimatedVisibility(
                visible = pipState.showPipControls || isResizingLive,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    OledBlack.copy(alpha = 0.72f),
                                    Color.Transparent,
                                    OledBlack.copy(alpha = 0.84f),
                                )
                            )
                        ),
                ) {
                    // Top Row: Zoom / Dimension Readout + System PiP + Expand + Close
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(ObsidianSurface.copy(alpha = 0.8f))
                                .padding(horizontal = 6.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = if (isResizingLive) {
                                    "${animatedWidth.value.toInt()}dp · ${pipState.aspectPreset.label}"
                                } else if (viewportState.isZoomed) {
                                    ZoomViewportState.formatScale(viewportState.scale)
                                } else {
                                    "PiP · ${pipState.aspectPreset.label}"
                                },
                                style = MonoTelemetryStyle,
                                color = GoldTelemetry,
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            PipIconButton(
                                icon = Icons.Rounded.OpenInNew,
                                description = "Promote to Android System PiP",
                                testTag = "pip_promote_system_button",
                                onClick = onPromoteToSystemPip,
                            )
                            PipIconButton(
                                icon = Icons.Rounded.Fullscreen,
                                description = "Expand to fullscreen player",
                                testTag = "pip_expand_fullscreen_button",
                                onClick = onExpandFullscreen,
                            )
                            PipIconButton(
                                icon = Icons.Rounded.Close,
                                description = "Close PiP player",
                                testTag = "pip_close_button",
                                onClick = onClosePip,
                            )
                        }
                    }

                    // Center Play/Pause Hero
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(CinemaAmber.copy(alpha = 0.92f))
                            .clickable(onClick = onTogglePlayPause)
                            .testTag("pip_play_pause_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                            tint = AmberOnPrimary,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    // Bottom Adjustable Size Presets (S / M / L) + Aspect Cycle Chip
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 6.dp, bottom = 6.dp, end = 34.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PipSizePreset.entries.forEach { preset ->
                            val active = abs(pipState.inAppWidthDp - preset.widthDp) < 18f
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(if (active) CinemaAmber else CharcoalElevated.copy(alpha = 0.88f))
                                    .clickable { onSelectSizePreset(preset) }
                                    .padding(horizontal = 7.dp, vertical = 4.dp)
                                    .testTag("inapp_pip_size_${preset.shortLabel}"),
                            ) {
                                Text(
                                    text = preset.shortLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) AmberOnPrimary else CinemaWhite,
                                )
                            }
                        }

                        // Cycle aspect ratio with one tap
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(CharcoalElevated.copy(alpha = 0.88f))
                                .border(1.dp, HairlineBorder, RoundedCornerShape(7.dp))
                                .clickable {
                                    val entries = PipAspectPreset.entries
                                    val nextIdx = (entries.indexOf(pipState.aspectPreset) + 1) % entries.size
                                    onCycleAspectPreset(entries[nextIdx])
                                }
                                .padding(horizontal = 7.dp, vertical = 4.dp)
                                .testTag("inapp_pip_aspect_cycle"),
                        ) {
                            Text(
                                text = pipState.aspectPreset.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldTelemetry,
                            )
                        }
                    }
                }
            }

            // Glowing Amber Bottom-Right Corner Drag-Resize Handle (always active!)
            var dragStartWidthDp by remember { mutableFloatStateOf(pipState.inAppWidthDp) }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(32.dp)
                    .pointerInput(maxAvailWidthDp) {
                        detectDragGestures(
                            onDragStart = {
                                isResizingLive = true
                                dragStartWidthDp = pipState.inAppWidthDp
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val deltaDp = with(density) { (dragAmount.x + dragAmount.y * 0.5f).toDp().value }
                                dragStartWidthDp = (dragStartWidthDp + deltaDp).coerceIn(
                                    PipState.MIN_PIP_WIDTH_DP,
                                    minOf(PipState.MAX_PIP_WIDTH_DP, maxAvailWidthDp),
                                )
                                onResizeWidthDp(dragStartWidthDp, false)
                            },
                            onDragEnd = {
                                isResizingLive = false
                                onResizeWidthDp(dragStartWidthDp, true)
                            },
                            onDragCancel = {
                                isResizingLive = false
                            },
                        )
                    }
                    .testTag("inapp_pip_resize_handle"),
                contentAlignment = Alignment.BottomEnd,
            ) {
                Canvas(
                    modifier = Modifier
                        .size(22.dp)
                        .padding(4.dp),
                ) {
                    val w = size.width
                    val h = size.height
                    // Tactile diagonal amber grip lines
                    drawLine(
                        color = CinemaAmber,
                        start = Offset(w * 0.25f, h),
                        end = Offset(w, h * 0.25f),
                        strokeWidth = 3.2f,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = GoldTelemetry,
                        start = Offset(w * 0.6f, h),
                        end = Offset(w, h * 0.6f),
                        strokeWidth = 3.2f,
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
    }
}

@Composable
private fun PipIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    testTag: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(ObsidianSurface.copy(alpha = 0.82f))
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = CinemaWhite,
            modifier = Modifier.size(16.dp),
        )
    }
}
