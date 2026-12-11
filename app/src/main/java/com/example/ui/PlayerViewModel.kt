package com.example.ui

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import com.example.data.KinoPreferencesRepository
import com.example.model.ArcSubPanel
import com.example.model.HandSide
import com.example.model.PipAspectPreset
import com.example.model.PipSizePreset
import com.example.model.PipState
import com.example.model.PlaybackState
import com.example.model.PlayerMode
import com.example.model.SampleVideoCatalog
import com.example.model.ThumbArcState
import com.example.model.VideoItem
import com.example.model.VideoSourceType
import com.example.model.ZoomViewportState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID

class PlayerViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = KinoPreferencesRepository(application)

    val exoPlayer: ExoPlayer = ExoPlayer.Builder(application).build().apply {
        repeatMode = Player.REPEAT_MODE_ONE
    }

    val sampleVideos: List<VideoItem> = SampleVideoCatalog.samples

    private val _savedVideos = MutableStateFlow<List<VideoItem>>(emptyList())
    val savedVideos: StateFlow<List<VideoItem>> = _savedVideos.asStateFlow()

    private val _activeVideo = MutableStateFlow<VideoItem?>(null)
    val activeVideo: StateFlow<VideoItem?> = _activeVideo.asStateFlow()

    private val _playbackState = MutableStateFlow(PlaybackState())
    val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    private val _viewportState = MutableStateFlow(ZoomViewportState())
    val viewportState: StateFlow<ZoomViewportState> = _viewportState.asStateFlow()

    private val _thumbArcState = MutableStateFlow(ThumbArcState())
    val thumbArcState: StateFlow<ThumbArcState> = _thumbArcState.asStateFlow()

    private val _pipState = MutableStateFlow(PipState())
    val pipState: StateFlow<PipState> = _pipState.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private var savedVolumeBeforeMute: Float = 1f
    private var lastNonSystemPipMode: PlayerMode = PlayerMode.FULLSCREEN

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _playbackState.update { it.copy(isPlaying = isPlaying) }
        }

        override fun onPlaybackStateChanged(state: Int) {
            val buffering = state == Player.STATE_BUFFERING
            val duration = exoPlayer.duration.coerceAtLeast(0L)
            _playbackState.update {
                it.copy(
                    isBuffering = buffering,
                    durationMs = if (duration > 0L) duration else it.durationMs,
                    errorMessage = if (state == Player.STATE_READY) null else it.errorMessage,
                )
            }
        }

        override fun onVideoSizeChanged(videoSize: VideoSize) {
            if (videoSize.width > 0 && videoSize.height > 0) {
                _playbackState.update {
                    it.copy(
                        videoWidth = videoSize.width,
                        videoHeight = videoSize.height,
                    )
                }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            _playbackState.update {
                it.copy(
                    isBuffering = false,
                    isPlaying = false,
                    errorMessage = error.localizedMessage ?: "Unable to play this media stream.",
                )
            }
        }
    }

    init {
        exoPlayer.addListener(playerListener)
        observePreferences()
        startPositionTicker()
    }

    private fun observePreferences() {
        viewModelScope.launch {
            repository.preferencesFlow.collect { prefs ->
                _savedVideos.value = prefs.savedVideos
                _thumbArcState.update {
                    it.copy(
                        handSide = prefs.handSide,
                        verticalBias = prefs.thumbVerticalBias,
                    )
                }
                _pipState.update {
                    it.copy(
                        inAppWidthDp = prefs.pipWidthDp,
                        aspectPreset = prefs.pipAspectPreset,
                        autoEnterSystemPip = prefs.autoEnterSystemPip,
                    )
                }
                _playbackState.update {
                    if (it.playbackSpeed == 1.0f && prefs.defaultSpeed != 1.0f) {
                        exoPlayer.playbackParameters = PlaybackParameters(prefs.defaultSpeed)
                        it.copy(playbackSpeed = prefs.defaultSpeed)
                    } else {
                        it
                    }
                }
            }
        }
    }

    private fun startPositionTicker() {
        viewModelScope.launch {
            while (isActive) {
                if (_activeVideo.value != null) {
                    val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                    val dur = exoPlayer.duration.coerceAtLeast(0L)
                    val buffered = exoPlayer.bufferedPosition.coerceAtLeast(0L)
                    _playbackState.update {
                        it.copy(
                            positionMs = pos,
                            durationMs = if (dur > 0L) dur else it.durationMs,
                            bufferedPositionMs = buffered,
                        )
                    }
                }
                delay(250L)
            }
        }
    }

    fun playVideo(item: VideoItem, startInPip: Boolean = false) {
        val isSameVideo = _activeVideo.value?.uri == item.uri
        _activeVideo.value = item
        if (!isSameVideo) {
            _viewportState.value = ZoomViewportState()
            _playbackState.update {
                it.copy(
                    isBuffering = true,
                    positionMs = 0L,
                    durationMs = 0L,
                    errorMessage = null,
                )
            }
            val mediaItem = MediaItem.fromUri(item.uri)
            exoPlayer.setMediaItem(mediaItem)
            exoPlayer.prepare()
        }
        exoPlayer.playWhenReady = true
        exoPlayer.play()

        val targetMode = if (startInPip) PlayerMode.IN_APP_PIP else PlayerMode.FULLSCREEN
        lastNonSystemPipMode = targetMode
        _pipState.update { it.copy(mode = targetMode, showPipControls = true) }
        _thumbArcState.update {
            it.copy(
                showHud = true,
                isLocked = false,
                activeSubPanel = ArcSubPanel.NONE,
            )
        }
    }

    fun retryPlayback() {
        val current = _activeVideo.value ?: return
        _playbackState.update { it.copy(errorMessage = null, isBuffering = true) }
        exoPlayer.setMediaItem(MediaItem.fromUri(current.uri))
        exoPlayer.prepare()
        exoPlayer.play()
    }

    fun togglePlayPause() {
        if (exoPlayer.isPlaying) {
            exoPlayer.pause()
        } else {
            if (exoPlayer.playbackState == Player.STATE_ENDED) {
                exoPlayer.seekTo(0L)
            }
            exoPlayer.play()
        }
    }

    fun seekBy(deltaMs: Long) {
        val dur = exoPlayer.duration.coerceAtLeast(0L)
        val next = (exoPlayer.currentPosition + deltaMs).coerceIn(0L, if (dur > 0L) dur else Long.MAX_VALUE)
        exoPlayer.seekTo(next)
        _playbackState.update { it.copy(positionMs = next) }
    }

    fun seekTo(positionMs: Long) {
        val dur = exoPlayer.duration.coerceAtLeast(0L)
        val clamped = positionMs.coerceIn(0L, if (dur > 0L) dur else Long.MAX_VALUE)
        exoPlayer.seekTo(clamped)
        _playbackState.update { it.copy(positionMs = clamped) }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.25f, 3.0f)
        exoPlayer.playbackParameters = PlaybackParameters(clamped)
        _playbackState.update { it.copy(playbackSpeed = clamped) }
        viewModelScope.launch { repository.saveDefaultSpeed(clamped) }
    }

    fun toggleMute() {
        val muted = !_playbackState.value.isMuted
        if (muted) {
            savedVolumeBeforeMute = exoPlayer.volume.coerceAtLeast(0.2f)
            exoPlayer.volume = 0f
        } else {
            exoPlayer.volume = savedVolumeBeforeMute
        }
        _playbackState.update { it.copy(isMuted = muted) }
    }

    // --- Infinite Zoom & Pan Engine ---

    fun setZoomScale(
        newScale: Float,
        containerWidthPx: Float = 1080f,
        containerHeightPx: Float = 1920f,
    ) {
        val clampedScale = newScale.coerceIn(ZoomViewportState.MIN_SCALE, ZoomViewportState.MAX_SCALE)
        _viewportState.update { current ->
            if (clampedScale <= 1.0f) {
                ZoomViewportState(scale = clampedScale, offsetX = 0f, offsetY = 0f)
            } else {
                val ratio = if (current.scale > 0f) clampedScale / current.scale else 1f
                val maxX = ((containerWidthPx * (clampedScale - 1f)) / 2f).coerceAtLeast(0f)
                val maxY = ((containerHeightPx * (clampedScale - 1f)) / 2f).coerceAtLeast(0f)
                ZoomViewportState(
                    scale = clampedScale,
                    offsetX = (current.offsetX * ratio).coerceIn(-maxX, maxX),
                    offsetY = (current.offsetY * ratio).coerceIn(-maxY, maxY),
                )
            }
        }
    }

    fun applyTransformGesture(
        zoomChange: Float,
        panX: Float,
        panY: Float,
        centroidX: Float,
        centroidY: Float,
        containerWidthPx: Float,
        containerHeightPx: Float,
    ) {
        _viewportState.update { current ->
            val newScale = (current.scale * zoomChange)
                .coerceIn(ZoomViewportState.MIN_SCALE, ZoomViewportState.MAX_SCALE)

            if (newScale <= 1.0f) {
                ZoomViewportState(scale = newScale, offsetX = 0f, offsetY = 0f)
            } else {
                val centerX = containerWidthPx / 2f
                val centerY = containerHeightPx / 2f
                val effectiveZoomFactor = newScale / current.scale

                // Focal-point zoom keeps the point under the user's fingers anchored
                val focalDeltaX = (centroidX - centerX) * (1f - effectiveZoomFactor)
                val focalDeltaY = (centroidY - centerY) * (1f - effectiveZoomFactor)

                val rawX = current.offsetX * effectiveZoomFactor + focalDeltaX + panX
                val rawY = current.offsetY * effectiveZoomFactor + focalDeltaY + panY

                val maxX = ((containerWidthPx * (newScale - 1f)) / 2f).coerceAtLeast(0f)
                val maxY = ((containerHeightPx * (newScale - 1f)) / 2f).coerceAtLeast(0f)

                ZoomViewportState(
                    scale = newScale,
                    offsetX = rawX.coerceIn(-maxX, maxX),
                    offsetY = rawY.coerceIn(-maxY, maxY),
                )
            }
        }
    }

    fun panViewport(
        deltaX: Float,
        deltaY: Float,
        containerWidthPx: Float,
        containerHeightPx: Float,
    ) {
        _viewportState.update { current ->
            if (current.scale <= 1.01f) return@update current
            val maxX = ((containerWidthPx * (current.scale - 1f)) / 2f).coerceAtLeast(0f)
            val maxY = ((containerHeightPx * (current.scale - 1f)) / 2f).coerceAtLeast(0f)
            current.copy(
                offsetX = (current.offsetX + deltaX).coerceIn(-maxX, maxX),
                offsetY = (current.offsetY + deltaY).coerceIn(-maxY, maxY),
            )
        }
    }

    fun stepZoom(multiplier: Float, containerWidthPx: Float = 1080f, containerHeightPx: Float = 1920f) {
        setZoomScale(_viewportState.value.scale * multiplier, containerWidthPx, containerHeightPx)
    }

    fun cycleDoubleTapZoom(
        tapX: Float,
        tapY: Float,
        containerWidthPx: Float,
        containerHeightPx: Float,
    ) {
        val current = _viewportState.value.scale
        val nextScale = when {
            current < 2.2f -> 3.0f
            current < 8.5f -> 10.0f
            current < 28.0f -> 32.0f
            else -> 1.0f
        }
        if (nextScale == 1.0f) {
            resetZoom()
        } else {
            applyTransformGesture(
                zoomChange = nextScale / current,
                panX = 0f,
                panY = 0f,
                centroidX = tapX,
                centroidY = tapY,
                containerWidthPx = containerWidthPx,
                containerHeightPx = containerHeightPx,
            )
        }
    }

    fun resetZoom() {
        _viewportState.value = ZoomViewportState(scale = 1f, offsetX = 0f, offsetY = 0f)
    }

    // --- Floating Side Thumb-Arc Single-Hand Controls ---

    fun flipHandSide() {
        val next = if (_thumbArcState.value.handSide == HandSide.RIGHT) HandSide.LEFT else HandSide.RIGHT
        _thumbArcState.update { it.copy(handSide = next) }
        viewModelScope.launch { repository.saveHandSide(next) }
        showBanner("Thumb-arc moved to ${next.label} side")
    }

    fun setHandSide(side: HandSide) {
        _thumbArcState.update { it.copy(handSide = side) }
        viewModelScope.launch { repository.saveHandSide(side) }
    }

    fun setThumbVerticalBias(bias: Float, persist: Boolean = false) {
        val clamped = bias.coerceIn(0.22f, 0.82f)
        _thumbArcState.update { it.copy(verticalBias = clamped) }
        if (persist) {
            viewModelScope.launch { repository.saveThumbVerticalBias(clamped) }
        }
    }

    fun toggleArcExpanded() {
        _thumbArcState.update {
            val nextExpanded = !it.isExpanded
            it.copy(
                isExpanded = nextExpanded,
                activeSubPanel = if (nextExpanded) it.activeSubPanel else ArcSubPanel.NONE,
            )
        }
    }

    fun setArcSubPanel(panel: ArcSubPanel) {
        _thumbArcState.update {
            it.copy(
                isExpanded = true,
                activeSubPanel = if (it.activeSubPanel == panel) ArcSubPanel.NONE else panel,
            )
        }
    }

    fun toggleControlsLocked() {
        _thumbArcState.update {
            val nextLocked = !it.isLocked
            it.copy(
                isLocked = nextLocked,
                isExpanded = if (nextLocked) false else it.isExpanded,
                activeSubPanel = ArcSubPanel.NONE,
            )
        }
    }

    fun toggleHudVisibility() {
        _thumbArcState.update { it.copy(showHud = !it.showHud) }
    }

    // --- Dual Adjustable PiP (In-App Resizable + System PiP) ---

    fun enterInAppPip() {
        if (_activeVideo.value == null) return
        lastNonSystemPipMode = PlayerMode.IN_APP_PIP
        _pipState.update { it.copy(mode = PlayerMode.IN_APP_PIP, showPipControls = true) }
        _thumbArcState.update { it.copy(activeSubPanel = ArcSubPanel.NONE) }
    }

    fun expandToFullscreen() {
        if (_activeVideo.value == null) return
        lastNonSystemPipMode = PlayerMode.FULLSCREEN
        _pipState.update { it.copy(mode = PlayerMode.FULLSCREEN) }
        _thumbArcState.update { it.copy(showHud = true, activeSubPanel = ArcSubPanel.NONE) }
    }

    fun closePlayer() {
        exoPlayer.pause()
        exoPlayer.stop()
        _activeVideo.value = null
        _viewportState.value = ZoomViewportState()
        _pipState.update { it.copy(mode = PlayerMode.HIDDEN) }
    }

    fun setInAppPipWidth(widthDp: Float, persist: Boolean = false) {
        val clamped = widthDp.coerceIn(PipState.MIN_PIP_WIDTH_DP, PipState.MAX_PIP_WIDTH_DP)
        _pipState.update { it.copy(inAppWidthDp = clamped) }
        if (persist) {
            viewModelScope.launch { repository.savePipWidthDp(clamped) }
        }
    }

    fun selectPipSizePreset(preset: PipSizePreset) {
        setInAppPipWidth(preset.widthDp, persist = true)
    }

    fun selectPipAspectPreset(preset: PipAspectPreset) {
        _pipState.update { it.copy(aspectPreset = preset) }
        viewModelScope.launch { repository.savePipAspectPreset(preset) }
    }

    fun updateInAppPipPosition(xFraction: Float, yFraction: Float) {
        _pipState.update {
            it.copy(
                positionXFraction = xFraction.coerceIn(0f, 1f),
                positionYFraction = yFraction.coerceIn(0f, 1f),
            )
        }
    }

    fun toggleInAppPipControls() {
        _pipState.update { it.copy(showPipControls = !it.showPipControls) }
    }

    fun setAutoEnterSystemPip(enabled: Boolean) {
        _pipState.update { it.copy(autoEnterSystemPip = enabled) }
        viewModelScope.launch { repository.saveAutoEnterSystemPip(enabled) }
    }

    fun onSystemPipModeChanged(isInSystemPip: Boolean) {
        if (_activeVideo.value == null) return
        if (isInSystemPip) {
            if (_pipState.value.mode != PlayerMode.SYSTEM_PIP) {
                lastNonSystemPipMode = _pipState.value.mode
            }
            _pipState.update { it.copy(mode = PlayerMode.SYSTEM_PIP) }
        } else {
            val restoreMode = if (lastNonSystemPipMode == PlayerMode.HIDDEN) {
                PlayerMode.FULLSCREEN
            } else {
                lastNonSystemPipMode
            }
            _pipState.update { it.copy(mode = restoreMode) }
        }
    }

    // --- Library & Source Management ---

    fun addAndPlayStreamUrl(rawUrl: String, customTitle: String): String? {
        val trimmed = rawUrl.trim()
        if (!trimmed.startsWith("http://", ignoreCase = true) &&
            !trimmed.startsWith("https://", ignoreCase = true)
        ) {
            return "Enter a valid http:// or https:// video stream URL."
        }
        val title = customTitle.trim().ifBlank {
            Uri.parse(trimmed).lastPathSegment
                ?.substringBefore("?")
                ?.ifBlank { null }
                ?: "Network Stream"
        }
        val badge = when {
            trimmed.contains(".m3u8", ignoreCase = true) -> "HLS STREAM"
            trimmed.contains(".mpd", ignoreCase = true) -> "DASH STREAM"
            trimmed.contains(".webm", ignoreCase = true) -> "WEBM"
            else -> "STREAM"
        }
        val item = VideoItem(
            id = "url_${UUID.randomUUID()}",
            title = title,
            subtitle = trimmed,
            uri = trimmed,
            sourceType = VideoSourceType.STREAM_URL,
            durationLabel = "URL",
            resolutionBadge = badge,
        )
        upsertSavedVideo(item)
        playVideo(item)
        return null
    }

    fun addAndPlayLocalUri(uri: Uri) {
        val displayName = queryDisplayName(uri) ?: "Local Video"
        val item = VideoItem(
            id = "local_${UUID.randomUUID()}",
            title = displayName.substringBeforeLast("."),
            subtitle = displayName,
            uri = uri.toString(),
            sourceType = VideoSourceType.LOCAL,
            durationLabel = "LOCAL",
            resolutionBadge = "DEVICE",
        )
        upsertSavedVideo(item)
        playVideo(item)
    }

    fun removeSavedVideo(id: String) {
        val updated = _savedVideos.value.filterNot { it.id == id }
        _savedVideos.value = updated
        viewModelScope.launch { repository.saveVideoList(updated) }
    }

    private fun upsertSavedVideo(item: VideoItem) {
        val existing = _savedVideos.value.filterNot { it.uri == item.uri }
        val updated = listOf(item) + existing
        _savedVideos.value = updated
        viewModelScope.launch { repository.saveVideoList(updated) }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            getApplication<Application>().contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else {
                    null
                }
            }
        }.getOrNull() ?: uri.lastPathSegment
    }

    private fun showBanner(message: String) {
        viewModelScope.launch {
            _statusBanner.value = message
            delay(2000L)
            if (_statusBanner.value == message) {
                _statusBanner.value = null
            }
        }
    }

    override fun onCleared() {
        exoPlayer.removeListener(playerListener)
        exoPlayer.release()
        super.onCleared()
    }
}
