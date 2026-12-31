package com.example

import android.Manifest
import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.ActiveMediaKind
import com.example.model.DeviceFormFactor
import com.example.player.IptvPlayerController
import com.example.player.MediaPlaybackService
import com.example.player.PlaybackStatus
import com.example.player.PlayerHostHolder
import com.example.ui.DeviceUtils
import com.example.ui.IptvViewModel
import com.example.ui.components.Media3PlayerSurface
import com.example.ui.phone.PhoneApp
import com.example.ui.tablet.TabletApp
import com.example.ui.theme.resolveIsDarkTheme
import com.example.ui.tv.TvApp

class MainActivity : ComponentActivity() {

    private val viewModel: IptvViewModel by viewModels()
    private lateinit var playerController: IptvPlayerController

    private var isInPipMode by mutableStateOf(false)
    private var stoppedByPipClose by mutableStateOf(false)
    private var exitingPipPendingStopCheck = false
    private var shouldEnterPipOnBackground = false
    private var keepAliveInBackground = false
    private var latestVideoWidth = 16
    private var latestVideoHeight = 9
    private var latestIsPlaying = false

    private val pipActionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == ACTION_PIP_TOGGLE_PLAY_PAUSE && ::playerController.isInitialized) {
                playerController.togglePlayPause()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    updatePipParams()
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )

        playerController = PlayerHostHolder.get(applicationContext)
        playerController.onExternalNext = { viewModel.zapActiveNext() }
        playerController.onExternalPrevious = { viewModel.zapActivePrevious() }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ContextCompat.registerReceiver(
                this,
                pipActionReceiver,
                IntentFilter(ACTION_PIP_TOGGLE_PLAY_PAUSE),
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
        }

        setContent {
            val context = LocalContext.current
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val playerState by playerController.state.collectAsStateWithLifecycle()

            val isDarkTheme = resolveIsDarkTheme(uiState.themeModePreference)
            val formFactor = DeviceUtils.resolveDeviceFormFactor(
                context = context,
                preference = uiState.uiModePreference,
            )
            val isTvUi = formFactor == DeviceFormFactor.TV

            // On Android TV startup, immediately play the last watched channel in fullscreen
            LaunchedEffect(isTvUi, uiState.isLoadingChannels, uiState.currentChannel?.id) {
                if (isTvUi && !uiState.isLoadingChannels && uiState.currentChannel != null) {
                    viewModel.autoOpenTvPlayerIfReady()
                }
            }

            // Request POST_NOTIFICATIONS gracefully once on API 33+ for Phone & Tablet media controls
            var notificationPermissionRequested by rememberSaveable { mutableStateOf(false) }
            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission(),
            ) { _ ->
                // Foreground media service still runs cleanly even if notification permission is denied
            }

            LaunchedEffect(formFactor, uiState.backgroundPlaybackEnabled) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !isTvUi &&
                    uiState.backgroundPlaybackEnabled &&
                    !notificationPermissionRequested
                ) {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS,
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!granted) {
                        notificationPermissionRequested = true
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            }

            // Load Turkish & Religious radio catalog ONLY on Android Phone; keep TV/Tablet strictly TV-only
            LaunchedEffect(formFactor) {
                if (formFactor == DeviceFormFactor.PHONE) {
                    viewModel.ensureRadiosLoaded()
                } else {
                    viewModel.ensureTvMediaMode()
                }
            }

            // Sync system status/navigation bar icon contrast with Day/Night mode
            LaunchedEffect(isDarkTheme) {
                if (isDarkTheme) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                    )
                }
            }

            // Immersive full-screen system bars handling
            val immersiveActive = !isInPipMode && (
                (isTvUi && uiState.isTvPlayerOpen) ||
                    (!isTvUi && uiState.isTabletFullscreen && uiState.activeMediaKind == ActiveMediaKind.TV)
                )
            LaunchedEffect(immersiveActive) {
                setImmersiveSystemBars(immersiveActive)
            }

            // Synchronize Media3 playback with active UI mode and selected TV channel or Phone radio
            val isPhoneRadioActive = formFactor == DeviceFormFactor.PHONE &&
                uiState.activeMediaKind == ActiveMediaKind.RADIO
            val channelToPlay = when {
                isPhoneRadioActive -> null
                isTvUi && uiState.isTvPlayerOpen -> uiState.currentChannel
                !isTvUi -> uiState.currentChannel
                else -> null
            }
            val radioToPlay = if (isPhoneRadioActive) uiState.currentRadioStation else null

            LaunchedEffect(
                stoppedByPipClose,
                isPhoneRadioActive,
                channelToPlay?.id,
                channelToPlay?.streamUrl,
                radioToPlay?.id,
                radioToPlay?.streamUrl,
            ) {
                if (stoppedByPipClose) return@LaunchedEffect
                if (isPhoneRadioActive) {
                    if (radioToPlay != null) {
                        if (playerState.activeMediaKind != ActiveMediaKind.RADIO ||
                            playerState.activeChannelId != radioToPlay.id ||
                            playerState.status == PlaybackStatus.IDLE
                        ) {
                            playerController.playRadio(radioToPlay)
                        }
                    } else {
                        playerController.stopPlayback()
                    }
                } else {
                    if (channelToPlay != null) {
                        if (playerState.activeMediaKind != ActiveMediaKind.TV ||
                            playerState.activeChannelId != channelToPlay.id ||
                            playerState.status == PlaybackStatus.IDLE
                        ) {
                            playerController.playChannel(channelToPlay)
                        }
                    } else {
                        playerController.stopPlayback()
                    }
                }
            }

            // Background Playback Service synchronization (Tablet & Phone)
            val isActivePlayback = playerState.isPlaying || playerState.status == PlaybackStatus.BUFFERING
            val shouldKeepAliveInBackground = !stoppedByPipClose &&
                !isTvUi &&
                uiState.backgroundPlaybackEnabled &&
                isActivePlayback

            LaunchedEffect(
                stoppedByPipClose,
                shouldKeepAliveInBackground,
                playerState.activeTitle,
                playerState.activeSubtitle,
                playerState.isPlaying,
                playerState.status,
            ) {
                if (stoppedByPipClose) {
                    keepAliveInBackground = false
                    MediaPlaybackService.stop(context)
                    return@LaunchedEffect
                }
                keepAliveInBackground = shouldKeepAliveInBackground
                if (shouldKeepAliveInBackground) {
                    MediaPlaybackService.sync(context)
                } else if (isTvUi || !uiState.backgroundPlaybackEnabled || playerState.status == PlaybackStatus.IDLE) {
                    MediaPlaybackService.stop(context)
                }
            }

            // Keep native Android PiP parameters synchronized for Tablet/Phone video playback (never for Radio)
            val canEnterPip = !stoppedByPipClose &&
                !isTvUi &&
                uiState.pipEnabled &&
                uiState.activeMediaKind == ActiveMediaKind.TV &&
                channelToPlay != null &&
                isActivePlayback

            LaunchedEffect(
                canEnterPip,
                playerState.isPlaying,
                playerState.videoWidth,
                playerState.videoHeight,
            ) {
                shouldEnterPipOnBackground = canEnterPip
                latestIsPlaying = playerState.isPlaying
                if (playerState.videoWidth > 0 && playerState.videoHeight > 0) {
                    latestVideoWidth = playerState.videoWidth
                    latestVideoHeight = playerState.videoHeight
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && supportsPip()) {
                    updatePipParams()
                }
            }

            DisposableEffect(Unit) {
                onDispose {
                    setImmersiveSystemBars(false)
                }
            }

            if (isInPipMode) {
                // Clean, chrome-free video surface inside the floating PiP window
                Media3PlayerSurface(
                    player = playerController.exoPlayer,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                when (formFactor) {
                    DeviceFormFactor.TV -> {
                        TvApp(
                            uiState = uiState,
                            playerController = playerController,
                            darkTheme = isDarkTheme,
                            onOpenChannel = { channel -> viewModel.openTvPlayer(channel) },
                            onZapNext = { viewModel.zapNext() },
                            onZapPrevious = { viewModel.zapPrevious() },
                            onToggleFavorite = { channelId -> viewModel.toggleFavorite(channelId) },
                            onMoveFavoriteChannelStep = { channelId, delta ->
                                viewModel.moveFavoriteChannelByStep(channelId, delta)
                            },
                            onSelectCategory = { key -> viewModel.selectCategory(key) },
                            onToggleCountry = { code -> viewModel.toggleCountry(code) },
                            onSelectUiMode = { mode -> viewModel.setUiModePreference(mode) },
                            onSelectThemeMode = { mode -> viewModel.setThemeModePreference(mode) },
                            onSetPipEnabled = { enabled -> viewModel.setPipEnabled(enabled) },
                            onSetBackgroundPlaybackEnabled = { enabled ->
                                viewModel.setBackgroundPlaybackEnabled(enabled)
                            },
                            onRefresh = { viewModel.loadChannels(forceRefresh = true) },
                            onCheckRepoUpdates = { viewModel.checkForRepoUpdates() },
                            onOpenSettings = { viewModel.setSettingsOpen(true) },
                            onCloseSettings = { viewModel.setSettingsOpen(false) },
                            onOpenFavoritesManager = { viewModel.setTvFavoritesManagerOpen(true) },
                            onCloseFavoritesManager = { viewModel.setTvFavoritesManagerOpen(false) },
                            onClosePlayer = { viewModel.closeTvPlayer() },
                        )
                    }

                    DeviceFormFactor.TABLET -> {
                        TabletApp(
                            uiState = uiState,
                            playerState = playerState,
                            playerController = playerController,
                            darkTheme = isDarkTheme,
                            onSelectChannel = { channel ->
                                stoppedByPipClose = false
                                viewModel.selectChannel(channel)
                            },
                            onZapNext = { viewModel.zapNext() },
                            onZapPrevious = { viewModel.zapPrevious() },
                            onToggleFavorite = { channelId -> viewModel.toggleFavorite(channelId) },
                            onReorderFavoriteChannel = { fromId, toId ->
                                viewModel.reorderFavoriteChannel(fromId, toId)
                            },
                            onSelectCategory = { key -> viewModel.selectCategory(key) },
                            onSearchQueryChange = { query -> viewModel.updateSearchQuery(query) },
                            onToggleCountry = { code -> viewModel.toggleCountry(code) },
                            onSelectUiMode = { mode -> viewModel.setUiModePreference(mode) },
                            onSelectThemeMode = { mode -> viewModel.setThemeModePreference(mode) },
                            onSetPipEnabled = { enabled -> viewModel.setPipEnabled(enabled) },
                            onSetBackgroundPlaybackEnabled = { enabled ->
                                viewModel.setBackgroundPlaybackEnabled(enabled)
                            },
                            onRefresh = { viewModel.loadChannels(forceRefresh = true) },
                            onCheckRepoUpdates = { viewModel.checkForRepoUpdates() },
                            onOpenSettings = { viewModel.setSettingsOpen(true) },
                            onCloseSettings = { viewModel.setSettingsOpen(false) },
                            onSetFullscreen = { fullscreen -> viewModel.setTabletFullscreen(fullscreen) },
                        )
                    }

                    DeviceFormFactor.PHONE -> {
                        PhoneApp(
                            uiState = uiState,
                            playerState = playerState,
                            playerController = playerController,
                            darkTheme = isDarkTheme,
                            onSelectChannel = { channel ->
                                stoppedByPipClose = false
                                viewModel.selectChannel(channel)
                            },
                            onZapNextChannel = { viewModel.zapNext() },
                            onZapPreviousChannel = { viewModel.zapPrevious() },
                            onToggleChannelFavorite = { channelId -> viewModel.toggleFavorite(channelId) },
                            onReorderFavoriteChannel = { fromId, toId ->
                                viewModel.reorderFavoriteChannel(fromId, toId)
                            },
                            onSelectChannelCategory = { key -> viewModel.selectCategory(key) },
                            onChannelSearchChange = { query -> viewModel.updateSearchQuery(query) },
                            onSelectRadioStation = { station ->
                                stoppedByPipClose = false
                                viewModel.selectRadioStation(station)
                            },
                            onZapNextRadio = { religiousOnly -> viewModel.zapNextRadio(religiousOnly) },
                            onZapPreviousRadio = { religiousOnly -> viewModel.zapPreviousRadio(religiousOnly) },
                            onToggleRadioFavorite = { radioId -> viewModel.toggleRadioFavorite(radioId) },
                            onReorderFavoriteRadio = { fromId, toId ->
                                viewModel.reorderFavoriteRadio(fromId, toId)
                            },
                            onSelectGeneralRadioCategory = { key ->
                                viewModel.selectGeneralRadioCategory(key)
                            },
                            onGeneralRadioSearchChange = { query ->
                                viewModel.updateGeneralRadioSearchQuery(query)
                            },
                            onSelectReligiousRadioCategory = { key ->
                                viewModel.selectReligiousRadioCategory(key)
                            },
                            onReligiousRadioSearchChange = { query ->
                                viewModel.updateReligiousRadioSearchQuery(query)
                            },
                            onRefreshChannels = { viewModel.loadChannels(forceRefresh = true) },
                            onRefreshRadios = { viewModel.loadRadios(forceRefresh = true) },
                            onToggleCountry = { code -> viewModel.toggleCountry(code) },
                            onSelectUiMode = { mode -> viewModel.setUiModePreference(mode) },
                            onSelectThemeMode = { mode -> viewModel.setThemeModePreference(mode) },
                            onSetPipEnabled = { enabled -> viewModel.setPipEnabled(enabled) },
                            onSetBackgroundPlaybackEnabled = { enabled ->
                                viewModel.setBackgroundPlaybackEnabled(enabled)
                            },
                            onCheckRepoUpdates = { viewModel.checkForRepoUpdates() },
                            onOpenSettings = { viewModel.setSettingsOpen(true) },
                            onCloseSettings = { viewModel.setSettingsOpen(false) },
                            onSetFullscreen = { fullscreen -> viewModel.setTabletFullscreen(fullscreen) },
                        )
                    }
                }
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            Build.VERSION.SDK_INT < Build.VERSION_CODES.S &&
            shouldEnterPipOnBackground &&
            supportsPip()
        ) {
            enterPictureInPictureMode(buildPipParams())
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration,
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPipMode = isInPictureInPictureMode
        if (isInPictureInPictureMode) {
            exitingPipPendingStopCheck = false
        } else {
            // When user taps X (close) or swipes away the floating PiP window, lifecycle drops to CREATED
            // instead of expanding back to STARTED/RESUMED. Completely stop video & background playback!
            if (lifecycle.currentState == Lifecycle.State.CREATED) {
                closeVideoFromPipDismiss()
            } else {
                // Fallback for OEM skins where onStop arrives right after onPictureInPictureModeChanged(false)
                exitingPipPendingStopCheck = true
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (::playerController.isInitialized && !stoppedByPipClose) {
            playerController.onHostStart()
        }
    }

    override fun onResume() {
        super.onResume()
        // Activity expanded back to foreground -> user did NOT dismiss PiP via X
        exitingPipPendingStopCheck = false
        if (stoppedByPipClose) {
            stoppedByPipClose = false
        }
    }

    override fun onStop() {
        super.onStop()
        if (exitingPipPendingStopCheck) {
            exitingPipPendingStopCheck = false
            closeVideoFromPipDismiss()
            return
        }
        if (::playerController.isInitialized && !isInPictureInPictureMode && !keepAliveInBackground) {
            playerController.onHostStop()
            MediaPlaybackService.stop(applicationContext)
        }
    }

    private fun closeVideoFromPipDismiss() {
        stoppedByPipClose = true
        keepAliveInBackground = false
        shouldEnterPipOnBackground = false
        if (::playerController.isInitialized) {
            playerController.stopPlayback()
        }
        MediaPlaybackService.stop(applicationContext)
        if (!isFinishing) {
            finish()
        }
    }

    override fun onDestroy() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                unregisterReceiver(pipActionReceiver)
            } catch (_: IllegalArgumentException) {
                // Already unregistered
            }
        }
        if (::playerController.isInitialized && isFinishing && !keepAliveInBackground) {
            playerController.stopPlayback()
            MediaPlaybackService.stop(applicationContext)
        }
        super.onDestroy()
    }

    private fun supportsPip(): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun updatePipParams() {
        try {
            setPictureInPictureParams(buildPipParams())
        } catch (_: Exception) {
            // Ignore if window is not ready for PiP params update
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun buildPipParams(): PictureInPictureParams {
        val safeRatio = computeClampedAspectRatio(latestVideoWidth, latestVideoHeight)
        val playPauseIntent = PendingIntent.getBroadcast(
            this,
            101,
            Intent(ACTION_PIP_TOGGLE_PLAY_PAUSE).setPackage(packageName),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val actionIconRes = if (latestIsPlaying) {
            android.R.drawable.ic_media_pause
        } else {
            android.R.drawable.ic_media_play
        }
        val actionTitle = if (latestIsPlaying) "Duraklat" else "Oynat"
        val playPauseAction = RemoteAction(
            Icon.createWithResource(this, actionIconRes),
            actionTitle,
            actionTitle,
            playPauseIntent,
        )

        val builder = PictureInPictureParams.Builder()
            .setAspectRatio(safeRatio)
            .setActions(listOf(playPauseAction))

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setAutoEnterEnabled(shouldEnterPipOnBackground)
            builder.setSeamlessResizeEnabled(true)
        }
        return builder.build()
    }

    private fun computeClampedAspectRatio(width: Int, height: Int): Rational {
        if (width <= 0 || height <= 0) return Rational(16, 9)
        val ratio = width.toFloat() / height.toFloat()
        return when {
            ratio < 0.5f -> Rational(1, 2)
            ratio > 2.35f -> Rational(235, 100)
            else -> Rational(width, height)
        }
    }

    private fun setImmersiveSystemBars(immersive: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (immersive) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    companion object {
        private const val ACTION_PIP_TOGGLE_PLAY_PAUSE = "com.example.action.PIP_TOGGLE_PLAY_PAUSE"
    }
}
