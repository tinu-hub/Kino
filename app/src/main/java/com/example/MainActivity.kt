package com.example

import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.PipAspectPreset
import com.example.model.PlayerMode
import com.example.ui.PlayerViewModel
import com.example.ui.hub.AddStreamUrlSheet
import com.example.ui.hub.CinemaHubScreen
import com.example.ui.hub.ErgonomicsPipSettingsSheet
import com.example.ui.player.AdjustableInAppPipOverlay
import com.example.ui.player.FullScreenPlayerOverlay
import com.example.ui.theme.KinoArcTheme

class MainActivity : ComponentActivity() {

    private val viewModel: PlayerViewModel by viewModels()

    private val pipActionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                ACTION_PIP_PLAY_PAUSE -> viewModel.togglePlayPause()
                ACTION_PIP_REWIND -> viewModel.seekBy(-10_000L)
                ACTION_PIP_FORWARD -> viewModel.seekBy(10_000L)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )

        val filter = IntentFilter().apply {
            addAction(ACTION_PIP_PLAY_PAUSE)
            addAction(ACTION_PIP_REWIND)
            addAction(ACTION_PIP_FORWARD)
        }
        ContextCompat.registerReceiver(
            this,
            pipActionReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )

        setContent {
            KinoArcTheme {
                KinoArcApp(
                    viewModel = viewModel,
                    onUpdateSystemPipParams = { isPlaying, autoEnter, aspect, videoW, videoH ->
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            updateSystemPipParams(isPlaying, autoEnter, aspect, videoW, videoH)
                        }
                    },
                    onEnterSystemPip = {
                        enterSystemPipIfSupported()
                    },
                    onToggleImmersiveBars = { hideBars ->
                        setImmersiveSystemBars(hideBars)
                    },
                )
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (Build.VERSION.SDK_INT in Build.VERSION_CODES.O until Build.VERSION_CODES.S) {
            val hasVideo = viewModel.activeVideo.value != null
            val isPlaying = viewModel.playbackState.value.isPlaying
            val autoPip = viewModel.pipState.value.autoEnterSystemPip
            if (hasVideo && isPlaying && autoPip) {
                enterSystemPipIfSupported()
            }
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration,
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        viewModel.onSystemPipModeChanged(isInPictureInPictureMode)
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(pipActionReceiver) }
        super.onDestroy()
    }

    private fun setImmersiveSystemBars(hide: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (hide) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    private fun enterSystemPipIfSupported() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        if (viewModel.activeVideo.value == null) return
        val playback = viewModel.playbackState.value
        val pip = viewModel.pipState.value
        val params = buildPipParams(
            isPlaying = playback.isPlaying,
            autoEnter = pip.autoEnterSystemPip,
            aspectPreset = pip.aspectPreset,
            videoW = playback.videoWidth,
            videoH = playback.videoHeight,
        )
        runCatching { enterPictureInPictureMode(params) }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun updateSystemPipParams(
        isPlaying: Boolean,
        autoEnter: Boolean,
        aspectPreset: PipAspectPreset,
        videoW: Int,
        videoH: Int,
    ) {
        val params = buildPipParams(isPlaying, autoEnter, aspectPreset, videoW, videoH)
        runCatching { setPictureInPictureParams(params) }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun buildPipParams(
        isPlaying: Boolean,
        autoEnter: Boolean,
        aspectPreset: PipAspectPreset,
        videoW: Int,
        videoH: Int,
    ): PictureInPictureParams {
        val builder = PictureInPictureParams.Builder()
            .setAspectRatio(aspectPreset.toSafeRational(videoW, videoH))
            .setActions(buildPipRemoteActions(isPlaying))

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setSeamlessResizeEnabled(true)
            builder.setAutoEnterEnabled(autoEnter)
        }
        return builder.build()
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun buildPipRemoteActions(isPlaying: Boolean): List<RemoteAction> {
        val rewindIntent = PendingIntent.getBroadcast(
            this,
            101,
            Intent(ACTION_PIP_REWIND).setPackage(packageName),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val playPauseIntent = PendingIntent.getBroadcast(
            this,
            102,
            Intent(ACTION_PIP_PLAY_PAUSE).setPackage(packageName),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val forwardIntent = PendingIntent.getBroadcast(
            this,
            103,
            Intent(ACTION_PIP_FORWARD).setPackage(packageName),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val rewindAction = RemoteAction(
            Icon.createWithResource(this, android.R.drawable.ic_media_rew),
            getString(R.string.pip_action_rewind),
            getString(R.string.pip_action_rewind),
            rewindIntent,
        )
        val playPauseAction = RemoteAction(
            Icon.createWithResource(
                this,
                if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
            ),
            getString(if (isPlaying) R.string.pip_action_pause else R.string.pip_action_play),
            getString(if (isPlaying) R.string.pip_action_pause else R.string.pip_action_play),
            playPauseIntent,
        )
        val forwardAction = RemoteAction(
            Icon.createWithResource(this, android.R.drawable.ic_media_ff),
            getString(R.string.pip_action_forward),
            getString(R.string.pip_action_forward),
            forwardIntent,
        )

        return listOf(rewindAction, playPauseAction, forwardAction)
    }

    companion object {
        private const val ACTION_PIP_PLAY_PAUSE = "com.example.kinoarc.ACTION_PIP_PLAY_PAUSE"
        private const val ACTION_PIP_REWIND = "com.example.kinoarc.ACTION_PIP_REWIND"
        private const val ACTION_PIP_FORWARD = "com.example.kinoarc.ACTION_PIP_FORWARD"
    }
}

@Composable
private fun KinoArcApp(
    viewModel: PlayerViewModel,
    onUpdateSystemPipParams: (Boolean, Boolean, PipAspectPreset, Int, Int) -> Unit,
    onEnterSystemPip: () -> Unit,
    onToggleImmersiveBars: (Boolean) -> Unit,
) {
    val savedVideos by viewModel.savedVideos.collectAsStateWithLifecycle()
    val activeVideo by viewModel.activeVideo.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val viewportState by viewModel.viewportState.collectAsStateWithLifecycle()
    val thumbArcState by viewModel.thumbArcState.collectAsStateWithLifecycle()
    val pipState by viewModel.pipState.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    var showAddUrlSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }

    // Zero-permission Android Photo Picker for Local Videos
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                viewModel.addAndPlayLocalUri(uri)
            }
        },
    )

    // Zero-permission Storage Access Framework Picker for arbitrary video files (MP4/MKV/WEBM)
    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            if (uri != null) {
                runCatching {
                    viewModel.getApplication<android.app.Application>()
                        .contentResolver
                        .takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                viewModel.addAndPlayLocalUri(uri)
            }
        },
    )

    // Keep Android System PiP parameters synchronized with live playback & chosen aspect ratio
    LaunchedEffect(
        activeVideo,
        playbackState.isPlaying,
        playbackState.videoWidth,
        playbackState.videoHeight,
        pipState.aspectPreset,
        pipState.autoEnterSystemPip,
    ) {
        val shouldAutoEnter = activeVideo != null && playbackState.isPlaying && pipState.autoEnterSystemPip
        onUpdateSystemPipParams(
            playbackState.isPlaying,
            shouldAutoEnter,
            pipState.aspectPreset,
            playbackState.videoWidth,
            playbackState.videoHeight,
        )
    }

    // Hide system bars only when watching full-screen with HUD hidden
    LaunchedEffect(pipState.mode, thumbArcState.showHud) {
        val hideBars = pipState.mode == PlayerMode.FULLSCREEN && !thumbArcState.showHud
        onToggleImmersiveBars(hideBars)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Layer 1: Cinema Hub Library (visible at launch and underneath resizable In-App PiP)
        CinemaHubScreen(
            sampleVideos = viewModel.sampleVideos,
            savedVideos = savedVideos,
            activeVideo = activeVideo,
            handSide = thumbArcState.handSide,
            pipState = pipState,
            onPlayVideo = { item, inPip -> viewModel.playVideo(item, startInPip = inPip) },
            onPickPhotoPickerVideo = {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                )
            },
            onPickDocumentVideo = {
                openDocumentLauncher.launch(arrayOf("video/*"))
            },
            onOpenAddUrlSheet = { showAddUrlSheet = true },
            onOpenSettingsSheet = { showSettingsSheet = true },
            onRemoveSavedVideo = viewModel::removeSavedVideo,
        )

        // Layer 2: Active Video Player Surface (Fullscreen, System PiP, or Resizable In-App PiP)
        val currentVideo = activeVideo
        if (currentVideo != null) {
            when (pipState.mode) {
                PlayerMode.FULLSCREEN, PlayerMode.SYSTEM_PIP -> {
                    FullScreenPlayerOverlay(
                        exoPlayer = viewModel.exoPlayer,
                        videoItem = currentVideo,
                        playbackState = playbackState,
                        viewportState = viewportState,
                        thumbArcState = thumbArcState,
                        pipState = pipState,
                        isSystemPipMode = pipState.mode == PlayerMode.SYSTEM_PIP,
                        statusBanner = statusBanner,
                        onBackToHub = viewModel::enterInAppPip,
                        onTogglePlayPause = viewModel::togglePlayPause,
                        onSeekBy = viewModel::seekBy,
                        onSeekTo = viewModel::seekTo,
                        onToggleMute = viewModel::toggleMute,
                        onRetryPlayback = viewModel::retryPlayback,
                        onDoubleTapZoom = viewModel::cycleDoubleTapZoom,
                        onTransformZoom = viewModel::applyTransformGesture,
                        onSetZoomScale = viewModel::setZoomScale,
                        onStepZoom = viewModel::stepZoom,
                        onResetZoom = viewModel::resetZoom,
                        onToggleArcExpanded = viewModel::toggleArcExpanded,
                        onVerticalBiasChange = viewModel::setThumbVerticalBias,
                        onSelectArcSubPanel = viewModel::setArcSubPanel,
                        onSetSpeed = viewModel::setPlaybackSpeed,
                        onFlipHandSide = viewModel::flipHandSide,
                        onToggleLocked = viewModel::toggleControlsLocked,
                        onToggleHud = viewModel::toggleHudVisibility,
                        onEnterInAppPip = viewModel::enterInAppPip,
                        onEnterSystemPip = onEnterSystemPip,
                        onSelectPipSizePreset = viewModel::selectPipSizePreset,
                        onSelectPipAspectPreset = viewModel::selectPipAspectPreset,
                        onPipWidthChange = viewModel::setInAppPipWidth,
                    )
                }

                PlayerMode.IN_APP_PIP -> {
                    AdjustableInAppPipOverlay(
                        exoPlayer = viewModel.exoPlayer,
                        playbackState = playbackState,
                        viewportState = viewportState,
                        pipState = pipState,
                        onTogglePlayPause = viewModel::togglePlayPause,
                        onExpandFullscreen = viewModel::expandToFullscreen,
                        onPromoteToSystemPip = onEnterSystemPip,
                        onClosePip = viewModel::closePlayer,
                        onTogglePipControls = viewModel::toggleInAppPipControls,
                        onUpdatePosition = viewModel::updateInAppPipPosition,
                        onResizeWidthDp = viewModel::setInAppPipWidth,
                        onSelectSizePreset = viewModel::selectPipSizePreset,
                        onCycleAspectPreset = viewModel::selectPipAspectPreset,
                    )
                }

                PlayerMode.HIDDEN -> Unit
            }
        }

        // Modal Bottom Sheets
        if (showAddUrlSheet) {
            AddStreamUrlSheet(
                onDismiss = { showAddUrlSheet = false },
                onSubmitUrl = viewModel::addAndPlayStreamUrl,
            )
        }

        if (showSettingsSheet) {
            ErgonomicsPipSettingsSheet(
                thumbArcState = thumbArcState,
                pipState = pipState,
                onDismiss = { showSettingsSheet = false },
                onSelectHandSide = viewModel::setHandSide,
                onThumbBiasChange = viewModel::setThumbVerticalBias,
                onSelectPipSizePreset = viewModel::selectPipSizePreset,
                onPipWidthChange = viewModel::setInAppPipWidth,
                onSelectPipAspect = viewModel::selectPipAspectPreset,
                onToggleAutoSystemPip = viewModel::setAutoEnterSystemPip,
            )
        }
    }
}
