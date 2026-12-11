package com.example.model

import android.util.Rational
import androidx.annotation.DrawableRes
import com.example.R
import kotlin.math.exp
import kotlin.math.ln

enum class VideoSourceType(val label: String) {
    SAMPLE("SAMPLE"),
    LOCAL("LOCAL"),
    STREAM_URL("STREAM"),
}

data class VideoItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val uri: String,
    val sourceType: VideoSourceType,
    val durationLabel: String = "",
    val resolutionBadge: String = "HD",
    @DrawableRes val posterResId: Int? = null,
    val addedAtMillis: Long = System.currentTimeMillis(),
)

enum class HandSide(val label: String) {
    LEFT("Left"),
    RIGHT("Right"),
}

enum class PlayerMode {
    HIDDEN,
    FULLSCREEN,
    IN_APP_PIP,
    SYSTEM_PIP,
}

enum class ArcSubPanel {
    NONE,
    ZOOM,
    SPEED,
    PIP,
}

enum class PipSizePreset(val widthDp: Float, val shortLabel: String, val displayLabel: String) {
    SMALL(176f, "S", "Compact"),
    MEDIUM(248f, "M", "Balanced"),
    LARGE(332f, "L", "Theater"),
}

enum class PipAspectPreset(val label: String, val ratio: Float?) {
    AUTO("Auto", null),
    WIDE_16_9("16:9", 16f / 9f),
    CLASSIC_4_3("4:3", 4f / 3f),
    SQUARE_1_1("1:1", 1f),
    VERTICAL_9_16("9:16", 9f / 16f);

    fun resolveFloatRatio(videoWidth: Int, videoHeight: Int): Float {
        val raw = ratio ?: if (videoWidth > 0 && videoHeight > 0) {
            videoWidth.toFloat() / videoHeight.toFloat()
        } else {
            16f / 9f
        }
        // Safely inside Android System PiP bounds [1/2.39, 2.39]
        return raw.coerceIn(0.45f, 2.35f)
    }

    fun toSafeRational(videoWidth: Int, videoHeight: Int): Rational {
        val safeRatio = resolveFloatRatio(videoWidth, videoHeight)
        val numerator = (safeRatio * 1000f).toInt().coerceIn(450, 2350)
        return Rational(numerator, 1000)
    }
}

data class ZoomViewportState(
    val scale: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
) {
    val isZoomed: Boolean get() = scale > 1.02f || scale < 0.98f
    val showMiniMap: Boolean get() = scale >= 1.35f

    companion object {
        const val MIN_SCALE = 0.5f
        const val MAX_SCALE = 100.0f

        /**
         * Maps logarithmic scale [0.5x .. 100x] into normalized [0f .. 1f] for smooth single-hand control.
         */
        fun scaleToSlider(scale: Float): Float {
            val clamped = scale.coerceIn(MIN_SCALE, MAX_SCALE)
            val minLog = ln(MIN_SCALE.toDouble())
            val maxLog = ln(MAX_SCALE.toDouble())
            return ((ln(clamped.toDouble()) - minLog) / (maxLog - minLog)).toFloat().coerceIn(0f, 1f)
        }

        /**
         * Maps normalized [0f .. 1f] slider value back to continuous logarithmic zoom [0.5x .. 100x].
         */
        fun sliderToScale(progress: Float): Float {
            val p = progress.coerceIn(0f, 1f)
            val minLog = ln(MIN_SCALE.toDouble())
            val maxLog = ln(MAX_SCALE.toDouble())
            return exp(minLog + p * (maxLog - minLog)).toFloat().coerceIn(MIN_SCALE, MAX_SCALE)
        }

        fun formatScale(scale: Float): String = when {
            scale >= 10f -> String.format("%.1fx", scale)
            else -> String.format("%.2fx", scale)
        }
    }
}

data class PlaybackState(
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val bufferedPositionMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val videoWidth: Int = 1920,
    val videoHeight: Int = 1080,
    val isMuted: Boolean = false,
    val errorMessage: String? = null,
)

data class ThumbArcState(
    val handSide: HandSide = HandSide.RIGHT,
    val verticalBias: Float = 0.58f,
    val isExpanded: Boolean = true,
    val isLocked: Boolean = false,
    val activeSubPanel: ArcSubPanel = ArcSubPanel.NONE,
    val showHud: Boolean = true,
)

data class PipState(
    val mode: PlayerMode = PlayerMode.HIDDEN,
    val inAppWidthDp: Float = PipSizePreset.MEDIUM.widthDp,
    val aspectPreset: PipAspectPreset = PipAspectPreset.WIDE_16_9,
    val positionXFraction: Float = 0.92f,
    val positionYFraction: Float = 0.76f,
    val autoEnterSystemPip: Boolean = true,
    val showPipControls: Boolean = true,
) {
    companion object {
        const val MIN_PIP_WIDTH_DP = 152f
        const val MAX_PIP_WIDTH_DP = 368f
    }
}

data class UserPreferencesData(
    val handSide: HandSide = HandSide.RIGHT,
    val thumbVerticalBias: Float = 0.58f,
    val pipWidthDp: Float = PipSizePreset.MEDIUM.widthDp,
    val pipAspectPreset: PipAspectPreset = PipAspectPreset.WIDE_16_9,
    val autoEnterSystemPip: Boolean = true,
    val defaultSpeed: Float = 1.0f,
    val savedVideos: List<VideoItem> = emptyList(),
)

object SampleVideoCatalog {
    val samples: List<VideoItem> = listOf(
        VideoItem(
            id = "sample_bbb",
            title = "Big Buck Bunny",
            subtitle = "Blender Open Movie · Rich foliage detail ideal for testing 50x–100x zoom",
            uri = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
            sourceType = VideoSourceType.SAMPLE,
            durationLabel = "09:56",
            resolutionBadge = "1080p MP4",
            posterResId = R.drawable.img_poster_cinema_forest_1796871211283,
        ),
        VideoItem(
            id = "sample_tos",
            title = "Tears of Steel",
            subtitle = "Live-action sci-fi VFX showcase · High-contrast amber shadows for OLED",
            uri = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4",
            sourceType = VideoSourceType.SAMPLE,
            durationLabel = "12:14",
            resolutionBadge = "HD VFX",
            posterResId = R.drawable.img_poster_cyber_studio_1796871209942,
        ),
        VideoItem(
            id = "sample_escapes",
            title = "For Bigger Escapes",
            subtitle = "Fast-start cinema teaser · Instant buffer for PiP & zoom gesture testing",
            uri = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4",
            sourceType = VideoSourceType.SAMPLE,
            durationLabel = "00:15",
            resolutionBadge = "HD QUICK",
            posterResId = R.drawable.img_poster_desert_horizon_1796871210691,
        ),
        VideoItem(
            id = "sample_elephants",
            title = "Elephants Dream",
            subtitle = "Surreal animated mechanical world · Intricate textures for micro-panning",
            uri = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4",
            sourceType = VideoSourceType.SAMPLE,
            durationLabel = "10:53",
            resolutionBadge = "HD MP4",
            posterResId = R.drawable.img_poster_cyber_studio_1796871209942,
        ),
        VideoItem(
            id = "sample_hls",
            title = "Adaptive HLS Showcase",
            subtitle = "Multi-bitrate fMP4 HLS stream · Verifies live adaptive streaming & PiP",
            uri = "https://devstreaming-cdn.apple.com/videos/streaming/examples/img_bipbop_adv_example_fmp4/master.m3u8",
            sourceType = VideoSourceType.SAMPLE,
            durationLabel = "HLS",
            resolutionBadge = "M3U8 HLS",
            posterResId = R.drawable.img_poster_desert_horizon_1796871210691,
        ),
    )
}

fun formatTimecode(ms: Long): String {
    if (ms <= 0L) return "00:00"
    val totalSeconds = ms / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }
}
