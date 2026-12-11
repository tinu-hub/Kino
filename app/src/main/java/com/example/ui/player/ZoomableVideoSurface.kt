package com.example.ui.player

import android.view.LayoutInflater
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CenterFocusStrong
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.model.ZoomViewportState
import com.example.ui.theme.CharcoalContainer
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.CinemaWhite
import com.example.ui.theme.GoldTelemetry
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MonoTelemetryStyle
import com.example.ui.theme.OledBlack
import kotlin.math.abs

@Composable
fun ZoomableVideoSurface(
    exoPlayer: ExoPlayer,
    viewportState: ZoomViewportState,
    gesturesEnabled: Boolean,
    isControlsLocked: Boolean,
    modifier: Modifier = Modifier,
    onSingleTap: () -> Unit = {},
    onDoubleTap: (tapX: Float, tapY: Float, width: Float, height: Float) -> Unit = { _, _, _, _ -> },
    onTransform: (zoom: Float, panX: Float, panY: Float, cx: Float, cy: Float, w: Float, h: Float) -> Unit = { _, _, _, _, _, _, _ -> },
    onHorizontalSeekDelta: (deltaMs: Long) -> Unit = {},
    onContainerMeasured: (width: Float, height: Float) -> Unit = { _, _ -> },
) {
    var containerSize by remember { mutableStateOf(IntSize(1080, 1920)) }
    var scrubAccumulatorPx by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .background(OledBlack)
            .clipToBounds()
            .onSizeChanged { size ->
                if (size.width > 0 && size.height > 0) {
                    containerSize = size
                    onContainerMeasured(size.width.toFloat(), size.height.toFloat())
                }
            }
            .then(
                if (gesturesEnabled) {
                    Modifier
                        .pointerInput(isControlsLocked, containerSize) {
                            detectTapGestures(
                                onTap = { onSingleTap() },
                                onDoubleTap = { offset ->
                                    if (!isControlsLocked) {
                                        onDoubleTap(
                                            offset.x,
                                            offset.y,
                                            containerSize.width.toFloat(),
                                            containerSize.height.toFloat(),
                                        )
                                    }
                                },
                            )
                        }
                        .pointerInput(isControlsLocked, containerSize, viewportState.scale) {
                            detectTransformGestures(panZoomLock = false) { centroid, pan, zoom, _ ->
                                if (isControlsLocked) return@detectTransformGestures
                                val w = containerSize.width.toFloat().coerceAtLeast(1f)
                                val h = containerSize.height.toFloat().coerceAtLeast(1f)

                                val isPinching = abs(zoom - 1f) > 0.002f
                                if (isPinching || viewportState.scale > 1.02f) {
                                    scrubAccumulatorPx = 0f
                                    onTransform(zoom, pan.x, pan.y, centroid.x, centroid.y, w, h)
                                } else if (abs(pan.x) > abs(pan.y) * 1.25f) {
                                    // At 1x scale, smooth single-finger horizontal drag scrubs playback
                                    scrubAccumulatorPx += pan.x
                                    val thresholdPx = 28f
                                    if (abs(scrubAccumulatorPx) >= thresholdPx) {
                                        val steps = (scrubAccumulatorPx / thresholdPx).toInt()
                                        scrubAccumulatorPx -= steps * thresholdPx
                                        onHorizontalSeekDelta(steps * 1000L)
                                    }
                                }
                            }
                        }
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center,
    ) {
        AndroidView(
            factory = { context ->
                val view = LayoutInflater.from(context)
                    .inflate(R.layout.kino_texture_player_view, null, false) as PlayerView
                view.player = exoPlayer
                view.keepScreenOn = true
                view
            },
            update = { playerView ->
                if (playerView.player !== exoPlayer) {
                    playerView.player = exoPlayer
                }
            },
            onRelease = { playerView ->
                playerView.player = null
            },
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = viewportState.scale
                    scaleY = viewportState.scale
                    translationX = viewportState.offsetX
                    translationY = viewportState.offsetY
                },
        )
    }
}

@Composable
fun ZoomMiniMapOverlay(
    viewportState: ZoomViewportState,
    containerWidthPx: Float,
    containerHeightPx: Float,
    onResetZoom: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = viewportState.isZoomed,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(CharcoalContainer.copy(alpha = 0.84f))
                .border(1.dp, CinemaAmber.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (viewportState.showMiniMap) {
                Canvas(
                    modifier = Modifier
                        .width(96.dp)
                        .height(58.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(OledBlack.copy(alpha = 0.9f)),
                ) {
                    val mapW = size.width
                    val mapH = size.height

                    // Subtle cinema framing grid
                    drawLine(
                        color = HairlineBorder.copy(alpha = 0.5f),
                        start = Offset(mapW / 3f, 0f),
                        end = Offset(mapW / 3f, mapH),
                        strokeWidth = 1f,
                    )
                    drawLine(
                        color = HairlineBorder.copy(alpha = 0.5f),
                        start = Offset(2f * mapW / 3f, 0f),
                        end = Offset(2f * mapW / 3f, mapH),
                        strokeWidth = 1f,
                    )
                    drawLine(
                        color = HairlineBorder.copy(alpha = 0.5f),
                        start = Offset(0f, mapH / 2f),
                        end = Offset(mapW, mapH / 2f),
                        strokeWidth = 1f,
                    )

                    val scale = viewportState.scale.coerceAtLeast(1f)
                    val rectW = (mapW / scale).coerceAtLeast(6f)
                    val rectH = (mapH / scale).coerceAtLeast(5f)

                    val maxOffsetX = ((containerWidthPx * (scale - 1f)) / 2f).coerceAtLeast(1f)
                    val maxOffsetY = ((containerHeightPx * (scale - 1f)) / 2f).coerceAtLeast(1f)

                    // Positive offsetX shifts image right, meaning we are inspecting left side of frame
                    val normX = (-viewportState.offsetX / maxOffsetX).coerceIn(-1f, 1f)
                    val normY = (-viewportState.offsetY / maxOffsetY).coerceIn(-1f, 1f)

                    val centerX = (mapW / 2f) + normX * ((mapW - rectW) / 2f)
                    val centerY = (mapH / 2f) + normY * ((mapH - rectH) / 2f)

                    val topLeft = Offset(
                        (centerX - rectW / 2f).coerceIn(0f, mapW - rectW),
                        (centerY - rectH / 2f).coerceIn(0f, mapH - rectH),
                    )

                    drawRect(
                        color = CinemaAmber.copy(alpha = 0.22f),
                        topLeft = topLeft,
                        size = Size(rectW, rectH),
                    )
                    drawRect(
                        color = CinemaAmber,
                        topLeft = topLeft,
                        size = Size(rectW, rectH),
                        style = Stroke(width = 2.5f),
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = ZoomViewportState.formatScale(viewportState.scale),
                    style = MonoTelemetryStyle,
                    color = GoldTelemetry,
                    modifier = Modifier.testTag("zoom_multiplier_readout"),
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(CinemaAmber.copy(alpha = 0.18f))
                        .clickable(onClick = onResetZoom)
                        .padding(horizontal = 7.dp, vertical = 4.dp)
                        .testTag("zoom_reset_chip"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CenterFocusStrong,
                        contentDescription = "Reset zoom to 1x",
                        tint = CinemaAmber,
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "1x",
                        style = MaterialTheme.typography.labelSmall,
                        color = CinemaWhite,
                    )
                }
            }
        }
    }
}
