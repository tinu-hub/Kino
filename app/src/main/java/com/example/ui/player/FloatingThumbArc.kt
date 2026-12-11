package com.example.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.model.ArcSubPanel
import com.example.model.HandSide
import com.example.model.PipAspectPreset
import com.example.model.PipSizePreset
import com.example.model.PipState
import com.example.model.PlaybackState
import com.example.model.ThumbArcState
import com.example.model.ZoomViewportState
import com.example.ui.theme.AmberOnPrimary
import com.example.ui.theme.CharcoalContainer
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalHigh
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.CinemaWhite
import com.example.ui.theme.GoldTelemetry
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MonoTelemetryStyle
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TungstenMuted
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun FloatingSideThumbArc(
    thumbArcState: ThumbArcState,
    playbackState: PlaybackState,
    viewportState: ZoomViewportState,
    pipState: PipState,
    onToggleExpanded: () -> Unit,
    onVerticalBiasChange: (bias: Float, persist: Boolean) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekBy: (Long) -> Unit,
    onSelectSubPanel: (ArcSubPanel) -> Unit,
    onSetZoomScale: (Float) -> Unit,
    onStepZoom: (Float) -> Unit,
    onResetZoom: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    onFlipHandSide: () -> Unit,
    onEnterInAppPip: () -> Unit,
    onEnterSystemPip: () -> Unit,
    onSelectPipSizePreset: (PipSizePreset) -> Unit,
    onSelectPipAspectPreset: (PipAspectPreset) -> Unit,
    onPipWidthChange: (Float, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val isRight = thumbArcState.handSide == HandSide.RIGHT

    val fanProgress by animateFloatAsState(
        targetValue = if (thumbArcState.isExpanded) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "thumb_arc_fan",
    )

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val totalHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val anchorCenterYPx = totalHeightPx * thumbArcState.verticalBias
        val arcContainerSize = 248.dp
        val arcContainerPx = with(density) { arcContainerSize.toPx() }
        val topOffsetPx = (anchorCenterYPx - arcContainerPx / 2f)
            .coerceIn(with(density) { 64.dp.toPx() }, (totalHeightPx - arcContainerPx - with(density) { 96.dp.toPx() }).coerceAtLeast(64f))

        // Main radial Thumb-Arc docked to the chosen edge
        Box(
            modifier = Modifier
                .align(if (isRight) Alignment.TopEnd else Alignment.TopStart)
                .offset { IntOffset(0, topOffsetPx.roundToInt()) }
                .size(width = 166.dp, height = arcContainerSize),
        ) {
            // Precision curved cinema lens arc backdrop
            if (fanProgress > 0.05f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val radius = size.height * 0.45f * fanProgress
                    val pivotX = if (isRight) size.width else 0f
                    val pivotY = size.height / 2f
                    val arcTopLeft = Offset(pivotX - radius, pivotY - radius)
                    val arcSize = Size(radius * 2f, radius * 2f)

                    val startAngle = if (isRight) 105f else -75f
                    val sweepAngle = 150f

                    // Translucent obsidian glow fan
                    drawArc(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                ObsidianSurface.copy(alpha = 0.88f * fanProgress),
                                CharcoalContainer.copy(alpha = 0.65f * fanProgress),
                                Color.Transparent,
                            ),
                            center = Offset(pivotX, pivotY),
                            radius = radius * 1.15f,
                        ),
                        startAngle = startAngle,
                        sweepAngle = sweepAngle,
                        useCenter = true,
                        topLeft = arcTopLeft,
                        size = arcSize,
                    )

                    // Amber outer telemetry ring
                    drawArc(
                        color = CinemaAmber.copy(alpha = 0.55f * fanProgress),
                        startAngle = startAngle,
                        sweepAngle = sweepAngle,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = 3f, cap = StrokeCap.Round),
                    )
                }
            }

            // 5 Radial action buttons distributed comfortably along the thumb sweep
            if (fanProgress > 0.15f) {
                val radiusPx = with(density) { 96.dp.toPx() } * fanProgress
                val pivotX = with(density) { if (isRight) 166.dp.toPx() - 24.dp.toPx() else 24.dp.toPx() }
                val pivotY = arcContainerPx / 2f

                // Angles radiating inward from the docked edge
                val anglesDeg = if (isRight) {
                    listOf(122.0, 151.0, 180.0, 209.0, 238.0)
                } else {
                    listOf(58.0, 29.0, 0.0, -29.0, -58.0)
                }

                data class ArcNodeSpec(
                    val icon: ImageVector,
                    val label: String,
                    val tag: String,
                    val active: Boolean,
                    val onClick: () -> Unit,
                )

                val nodes = listOf(
                    ArcNodeSpec(
                        icon = Icons.Rounded.ZoomIn,
                        label = "Zoom",
                        tag = "arc_zoom_button",
                        active = thumbArcState.activeSubPanel == ArcSubPanel.ZOOM || viewportState.isZoomed,
                        onClick = { onSelectSubPanel(ArcSubPanel.ZOOM) },
                    ),
                    ArcNodeSpec(
                        icon = Icons.Rounded.Replay10,
                        label = "-10s",
                        tag = "arc_rewind_button",
                        active = false,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSeekBy(-10_000L)
                        },
                    ),
                    ArcNodeSpec(
                        icon = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        label = if (playbackState.isPlaying) "Pause" else "Play",
                        tag = "arc_play_pause_button",
                        active = true,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onTogglePlayPause()
                        },
                    ),
                    ArcNodeSpec(
                        icon = Icons.Rounded.Forward10,
                        label = "+10s",
                        tag = "arc_forward_button",
                        active = false,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSeekBy(10_000L)
                        },
                    ),
                    ArcNodeSpec(
                        icon = Icons.Rounded.PictureInPictureAlt,
                        label = "PiP",
                        tag = "arc_pip_button",
                        active = thumbArcState.activeSubPanel == ArcSubPanel.PIP,
                        onClick = { onSelectSubPanel(ArcSubPanel.PIP) },
                    ),
                )

                nodes.forEachIndexed { idx, spec ->
                    val rad = Math.toRadians(anglesDeg[idx])
                    val nodeSizePx = with(density) { 48.dp.toPx() }
                    val cx = pivotX + (cos(rad) * radiusPx).toFloat()
                    val cy = pivotY + (sin(rad) * radiusPx).toFloat()
                    val isHero = idx == 2

                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (cx - nodeSizePx / 2f).roundToInt(),
                                    (cy - nodeSizePx / 2f).roundToInt(),
                                )
                            }
                            .size(if (isHero) 52.dp else 46.dp)
                            .minimumInteractiveComponentSize()
                            .shadow(8.dp, CircleShape)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isHero -> CinemaAmber
                                    spec.active -> CharcoalElevated
                                    else -> ObsidianSurface.copy(alpha = 0.92f)
                                }
                            )
                            .border(
                                width = if (spec.active && !isHero) 1.5.dp else 1.dp,
                                color = when {
                                    isHero -> GoldTelemetry
                                    spec.active -> CinemaAmber
                                    else -> HairlineBorder
                                },
                                shape = CircleShape,
                            )
                            .clickable(onClick = spec.onClick)
                            .testTag(spec.tag),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = spec.icon,
                            contentDescription = spec.label,
                            tint = when {
                                isHero -> AmberOnPrimary
                                spec.active -> CinemaAmber
                                else -> CinemaWhite
                            },
                            modifier = Modifier.size(if (isHero) 26.dp else 21.dp),
                        )
                    }
                }
            }

            // Secondary compact utility stack right on the edge: Speed & Hand Flip (when expanded)
            if (fanProgress > 0.6f) {
                Column(
                    modifier = Modifier
                        .align(if (isRight) Alignment.BottomEnd else Alignment.BottomStart)
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    EdgeMiniPill(
                        icon = Icons.Rounded.Speed,
                        label = "${playbackState.playbackSpeed}x",
                        isActive = thumbArcState.activeSubPanel == ArcSubPanel.SPEED,
                        testTag = "arc_speed_button",
                        onClick = { onSelectSubPanel(ArcSubPanel.SPEED) },
                    )
                    EdgeMiniPill(
                        icon = Icons.Rounded.SwapHoriz,
                        label = if (isRight) "L" else "R",
                        isActive = false,
                        testTag = "arc_flip_hand_button",
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onFlipHandSide()
                        },
                    )
                }
            }

            // Draggable Edge Thumb Handle Pill (drag vertically to tune thumb height, tap to toggle arc)
            val handleShape = if (isRight) {
                RoundedCornerShape(topStart = 22.dp, bottomStart = 22.dp)
            } else {
                RoundedCornerShape(topEnd = 22.dp, bottomEnd = 22.dp)
            }
            Column(
                modifier = Modifier
                    .align(if (isRight) Alignment.CenterEnd else Alignment.CenterStart)
                    .width(44.dp)
                    .height(80.dp)
                    .clip(handleShape)
                    .background(ObsidianSurface.copy(alpha = 0.92f))
                    .border(1.2.dp, CinemaAmber.copy(alpha = 0.7f), handleShape)
                    .pointerInput(totalHeightPx, thumbArcState.verticalBias) {
                        var currentBias = thumbArcState.verticalBias
                        detectVerticalDragGestures(
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                currentBias = (currentBias + dragAmount / totalHeightPx).coerceIn(0.22f, 0.82f)
                                onVerticalBiasChange(currentBias, false)
                            },
                            onDragEnd = {
                                onVerticalBiasChange(currentBias, true)
                            },
                        )
                    }
                    .clickable(onClick = onToggleExpanded)
                    .testTag("thumb_arc_handle"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = when {
                        isRight && thumbArcState.isExpanded -> Icons.Rounded.ChevronRight
                        isRight && !thumbArcState.isExpanded -> Icons.Rounded.ChevronLeft
                        !isRight && thumbArcState.isExpanded -> Icons.Rounded.ChevronLeft
                        else -> Icons.Rounded.ChevronRight
                    },
                    contentDescription = if (thumbArcState.isExpanded) "Collapse thumb arc" else "Expand thumb arc",
                    tint = CinemaAmber,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (viewportState.isZoomed) {
                        ZoomViewportState.formatScale(viewportState.scale)
                    } else {
                        "ARC"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (viewportState.isZoomed) GoldTelemetry else TungstenMuted,
                )
            }
        }

        // Contextual One-Hand Sub-Panel (Infinite Zoom Dial / Speed Picker / Adjustable PiP Drawer)
        val panelVisible = thumbArcState.isExpanded && thumbArcState.activeSubPanel != ArcSubPanel.NONE
        AnimatedVisibility(
            visible = panelVisible,
            enter = fadeIn() + expandHorizontally(expandFrom = if (isRight) Alignment.End else Alignment.Start),
            exit = fadeOut() + shrinkHorizontally(shrinkTowards = if (isRight) Alignment.End else Alignment.Start),
            modifier = Modifier
                .align(if (isRight) Alignment.TopEnd else Alignment.TopStart)
                .offset {
                    val xShift = with(density) { if (isRight) (-156).dp.toPx() else 156.dp.toPx() }
                    val yPanel = (topOffsetPx + with(density) { 10.dp.toPx() })
                        .coerceIn(with(density) { 72.dp.toPx() }, (totalHeightPx - with(density) { 290.dp.toPx() }).coerceAtLeast(72f))
                    IntOffset(xShift.roundToInt(), yPanel.roundToInt())
                },
        ) {
            when (thumbArcState.activeSubPanel) {
                ArcSubPanel.ZOOM -> OneHandInfiniteZoomPanel(
                    viewportState = viewportState,
                    onSetZoomScale = onSetZoomScale,
                    onStepZoom = onStepZoom,
                    onResetZoom = onResetZoom,
                )
                ArcSubPanel.SPEED -> OneHandSpeedPanel(
                    currentSpeed = playbackState.playbackSpeed,
                    onSelectSpeed = onSetSpeed,
                )
                ArcSubPanel.PIP -> OneHandPipAdjustPanel(
                    pipState = pipState,
                    onEnterInAppPip = onEnterInAppPip,
                    onEnterSystemPip = onEnterSystemPip,
                    onSelectSizePreset = onSelectPipSizePreset,
                    onSelectAspectPreset = onSelectPipAspectPreset,
                    onWidthChange = onPipWidthChange,
                )
                ArcSubPanel.NONE -> Unit
            }
        }
    }
}

@Composable
private fun EdgeMiniPill(
    icon: ImageVector,
    label: String,
    isActive: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isActive) CinemaAmber else CharcoalContainer.copy(alpha = 0.9f))
            .border(1.dp, if (isActive) GoldTelemetry else HairlineBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (isActive) AmberOnPrimary else CinemaWhite,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (isActive) AmberOnPrimary else CinemaWhite,
        )
    }
}

@Composable
private fun OneHandInfiniteZoomPanel(
    viewportState: ZoomViewportState,
    onSetZoomScale: (Float) -> Unit,
    onStepZoom: (Float) -> Unit,
    onResetZoom: () -> Unit,
) {
    val sliderPos = ZoomViewportState.scaleToSlider(viewportState.scale)
    Column(
        modifier = Modifier
            .width(204.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(ObsidianSurface.copy(alpha = 0.95f))
            .border(1.dp, CinemaAmber.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
            .padding(12.dp)
            .testTag("infinite_zoom_panel"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxSize(0f).width(180.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "INFINITE ZOOM",
                style = MaterialTheme.typography.labelSmall,
                color = TungstenMuted,
            )
            Text(
                text = ZoomViewportState.formatScale(viewportState.scale),
                style = MonoTelemetryStyle,
                color = CinemaAmber,
            )
        }

        // Logarithmic continuous zoom slider (0.5x .. 100x)
        Slider(
            value = sliderPos,
            onValueChange = { progress ->
                onSetZoomScale(ZoomViewportState.sliderToScale(progress))
            },
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = CinemaAmber,
                activeTrackColor = CinemaAmber,
                inactiveTrackColor = CharcoalHigh,
            ),
            modifier = Modifier.testTag("infinite_zoom_slider"),
        )

        // Fine +/- and Reset row
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SmallSquareAction(
                icon = Icons.Rounded.Remove,
                description = "Zoom out",
                testTag = "zoom_out_step",
                onClick = { onStepZoom(0.75f) },
                modifier = Modifier.weight(1f),
            )
            SmallSquareAction(
                icon = Icons.Rounded.CenterFocusStrong,
                description = "Reset zoom",
                testTag = "zoom_reset_panel_button",
                onClick = onResetZoom,
                modifier = Modifier.weight(1f),
            )
            SmallSquareAction(
                icon = Icons.Rounded.Add,
                description = "Zoom in",
                testTag = "zoom_in_step",
                onClick = { onStepZoom(1.45f) },
                modifier = Modifier.weight(1f),
            )
        }

        // Quick magnification jumps up to 100x
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf(1f to "1x", 4f to "4x", 16f to "16x", 50f to "50x", 100f to "100x").forEach { (value, label) ->
                val selected = kotlin.math.abs(viewportState.scale - value) < (value * 0.15f)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) CinemaAmber else CharcoalElevated)
                        .clickable { onSetZoomScale(value) }
                        .padding(vertical = 6.dp)
                        .testTag("zoom_preset_$label"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) AmberOnPrimary else CinemaWhite,
                    )
                }
            }
        }
    }
}

@Composable
private fun OneHandSpeedPanel(
    currentSpeed: Float,
    onSelectSpeed: (Float) -> Unit,
) {
    Column(
        modifier = Modifier
            .width(172.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(ObsidianSurface.copy(alpha = 0.95f))
            .border(1.dp, CinemaAmber.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
            .padding(12.dp)
            .testTag("speed_panel"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "PLAYBACK SPEED",
            style = MaterialTheme.typography.labelSmall,
            color = TungstenMuted,
        )
        val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
        speeds.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { spd ->
                    val selected = kotlin.math.abs(currentSpeed - spd) < 0.05f
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) CinemaAmber else CharcoalElevated)
                            .clickable { onSelectSpeed(spd) }
                            .padding(vertical = 8.dp)
                            .testTag("speed_option_$spd"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "${spd}x",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) AmberOnPrimary else CinemaWhite,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OneHandPipAdjustPanel(
    pipState: PipState,
    onEnterInAppPip: () -> Unit,
    onEnterSystemPip: () -> Unit,
    onSelectSizePreset: (PipSizePreset) -> Unit,
    onSelectAspectPreset: (PipAspectPreset) -> Unit,
    onWidthChange: (Float, Boolean) -> Unit,
) {
    Column(
        modifier = Modifier
            .width(214.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(ObsidianSurface.copy(alpha = 0.96f))
            .border(1.dp, CinemaAmber.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
            .padding(12.dp)
            .testTag("pip_adjust_panel"),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Text(
            text = "ADJUSTABLE PIP & SIZE",
            style = MaterialTheme.typography.labelSmall,
            color = TungstenMuted,
        )

        // Dual Mode Launch Row
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(CinemaAmber)
                    .clickable(onClick = onEnterInAppPip)
                    .padding(vertical = 10.dp)
                    .testTag("launch_in_app_pip_button"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "In-App PiP",
                    style = MaterialTheme.typography.labelMedium,
                    color = AmberOnPrimary,
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(CharcoalElevated)
                    .border(1.dp, CinemaAmber.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    .clickable(onClick = onEnterSystemPip)
                    .padding(vertical = 10.dp)
                    .testTag("launch_system_pip_button"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "System PiP",
                    style = MaterialTheme.typography.labelMedium,
                    color = CinemaWhite,
                )
            }
        }

        // Size Preset Pills (S / M / L) + live dp width
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PipSizePreset.entries.forEach { preset ->
                val isSelected = kotlin.math.abs(pipState.inAppWidthDp - preset.widthDp) < 16f
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) CinemaAmber else CharcoalElevated)
                        .clickable { onSelectSizePreset(preset) }
                        .padding(vertical = 7.dp)
                        .testTag("pip_size_preset_${preset.shortLabel}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "${preset.shortLabel} · ${preset.widthDp.toInt()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) AmberOnPrimary else CinemaWhite,
                    )
                }
            }
        }

        Slider(
            value = pipState.inAppWidthDp,
            onValueChange = { onWidthChange(it, false) },
            onValueChangeFinished = { onWidthChange(pipState.inAppWidthDp, true) },
            valueRange = PipState.MIN_PIP_WIDTH_DP..PipState.MAX_PIP_WIDTH_DP,
            colors = SliderDefaults.colors(
                thumbColor = CinemaAmber,
                activeTrackColor = CinemaAmber,
                inactiveTrackColor = CharcoalHigh,
            ),
            modifier = Modifier.testTag("pip_width_slider"),
        )

        // Aspect Ratio Selector (applies to both In-App & System PiP)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            PipAspectPreset.entries.forEach { aspect ->
                val selected = pipState.aspectPreset == aspect
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (selected) CinemaAmber else CharcoalElevated)
                        .clickable { onSelectAspectPreset(aspect) }
                        .padding(vertical = 6.dp)
                        .testTag("pip_aspect_${aspect.label}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = aspect.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) AmberOnPrimary else CinemaWhite,
                    )
                }
            }
        }
    }
}

@Composable
private fun SmallSquareAction(
    icon: ImageVector,
    description: String,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(CharcoalElevated)
            .border(1.dp, HairlineBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = CinemaWhite,
            modifier = Modifier.size(18.dp),
        )
    }
}
