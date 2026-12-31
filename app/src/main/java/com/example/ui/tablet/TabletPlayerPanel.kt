package com.example.ui.tablet

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CategoryCatalog
import com.example.model.Channel
import com.example.model.CountryCatalog
import com.example.player.IptvPlayerController
import com.example.player.PlaybackStatus
import com.example.player.PlayerUiState
import com.example.ui.components.BroadcastLoadingRing
import com.example.ui.components.LivePulseDot
import com.example.ui.components.Media3PlayerSurface
import com.example.ui.theme.BroadcastCyan
import com.example.ui.theme.BroadcastCyanSoft
import com.example.ui.theme.FavoriteGold
import com.example.ui.theme.InkOnCyan
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.LiveCrimsonDark
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.SlateOutline
import com.example.ui.theme.SlateSurface
import kotlinx.coroutines.delay

@Composable
fun TabletPlayerSurfaceBox(
    channel: Channel?,
    isFavorite: Boolean,
    isFullscreen: Boolean,
    playerState: PlayerUiState,
    playerController: IptvPlayerController,
    onToggleFullscreen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onZapPrevious: () -> Unit,
    onZapNext: () -> Unit,
    isTheaterMode: Boolean = false,
    onToggleTheaterMode: (() -> Unit)? = null,
    onOpenChannelDrawer: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var controlsVisible by remember { mutableStateOf(true) }
    var interactionNonce by remember { mutableIntStateOf(0) }
    var centerBadgeNonce by remember { mutableIntStateOf(0) }
    var showCenterBadge by remember { mutableStateOf(false) }

    LaunchedEffect(channel?.id) {
        controlsVisible = true
        interactionNonce += 1
        showCenterBadge = false
    }

    LaunchedEffect(controlsVisible, interactionNonce, playerState.status, isFullscreen) {
        if (controlsVisible && playerState.status == PlaybackStatus.PLAYING) {
            delay(4_000L)
            controlsVisible = false
        }
    }

    LaunchedEffect(centerBadgeNonce) {
        if (centerBadgeNonce > 0) {
            showCenterBadge = true
            delay(850L)
            showCenterBadge = false
        }
    }

    Box(
        modifier = modifier
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                if (channel != null && playerState.status != PlaybackStatus.ERROR) {
                    playerController.togglePlayPause()
                    controlsVisible = true
                    interactionNonce += 1
                    centerBadgeNonce += 1
                } else {
                    controlsVisible = !controlsVisible
                    if (controlsVisible) {
                        interactionNonce += 1
                    }
                }
            }
            .testTag(if (isFullscreen) "tablet_fullscreen_player" else "tablet_preview_player"),
    ) {
        if (channel == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MidnightSurface),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = Icons.Filled.LiveTv,
                    contentDescription = null,
                    tint = BroadcastCyan.copy(alpha = 0.7f),
                    modifier = Modifier.size(44.dp),
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.no_channel_selected),
                    style = MaterialTheme.typography.titleMedium,
                    color = InkSecondary,
                )
            }
            return@Box
        }

        // Real Media3 video output
        Media3PlayerSurface(
            player = playerController.exoPlayer,
            modifier = Modifier.fillMaxSize(),
        )

        // Single-tap Play/Pause visual center feedback pill
        AnimatedVisibility(
            visible = (showCenterBadge || playerState.status == PlaybackStatus.PAUSED) &&
                playerState.status != PlaybackStatus.BUFFERING &&
                playerState.status != PlaybackStatus.ERROR,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Surface(
                shape = CircleShape,
                color = ObsidianBackground.copy(alpha = 0.76f),
                border = BorderStroke(1.5.dp, BroadcastCyan.copy(alpha = 0.7f)),
                modifier = Modifier.size(68.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (playerState.isPlaying) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                        contentDescription = stringResource(R.string.cd_play_pause),
                        tint = BroadcastCyan,
                        modifier = Modifier.size(34.dp),
                    )
                }
            }
        }

        // Buffering overlay
        AnimatedVisibility(
            visible = playerState.status == PlaybackStatus.BUFFERING,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ObsidianBackground.copy(alpha = 0.84f),
                border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.6f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    BroadcastLoadingRing(modifier = Modifier.size(30.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.stream_loading),
                            style = MaterialTheme.typography.titleSmall,
                            color = InkPrimary,
                        )
                        Text(
                            text = channel.name,
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // Error overlay with Turkish message + Retry & Next Channel buttons
        AnimatedVisibility(
            visible = playerState.status == PlaybackStatus.ERROR,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBackground.copy(alpha = 0.88f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (isFullscreen) Modifier.safeDrawingPadding() else Modifier)
                    .padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 460.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(LiveCrimsonDark),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = null,
                            tint = LiveCrimson,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = playerState.errorMessage ?: "Yayın açılamadı.",
                        style = MaterialTheme.typography.titleMedium,
                        color = InkPrimary,
                        textAlign = TextAlign.Center,
                    )
                    if (!playerState.errorDetail.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = playerState.errorDetail,
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = { playerController.retry() },
                            modifier = Modifier.testTag("tablet_player_retry_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BroadcastCyan,
                                contentColor = InkOnCyan,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = stringResource(R.string.retry))
                        }

                        OutlinedButton(
                            onClick = onZapNext,
                            modifier = Modifier.testTag("tablet_player_next_button"),
                            border = BorderStroke(1.dp, SlateOutline),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = InkPrimary),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SkipNext,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = stringResource(R.string.next_channel))
                        }
                    }
                }
            }
        }

        // Touch Controls Overlay
        AnimatedVisibility(
            visible = controlsVisible && playerState.status != PlaybackStatus.ERROR,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (isFullscreen) Modifier.safeDrawingPadding() else Modifier),
            ) {
                // Top gradient bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    ObsidianBackground.copy(alpha = 0.85f),
                                    Color.Transparent,
                                )
                            )
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isFullscreen) {
                        IconButton(
                            onClick = onToggleFullscreen,
                            modifier = Modifier.testTag("tablet_fullscreen_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.cd_fullscreen_exit),
                                tint = InkPrimary,
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(LiveCrimsonDark.copy(alpha = 0.9f))
                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                            ) {
                                LivePulseDot(modifier = Modifier.size(6.dp))
                                Text(
                                    text = stringResource(R.string.live_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkPrimary,
                                )
                            }
                            Text(
                                text = "#${String.format("%03d", channel.channelNumber)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = BroadcastCyanSoft,
                            )
                            if (playerState.videoHeight > 0) {
                                Text(
                                    text = "${playerState.videoHeight}p",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkSecondary,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = channel.name,
                            style = if (isFullscreen) {
                                MaterialTheme.typography.titleLarge
                            } else {
                                MaterialTheme.typography.titleMedium
                            },
                            color = InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (isFullscreen) {
                            Text(
                                text = "${CategoryCatalog.labelFor(channel.primaryCategory)} • ${CountryCatalog.labelFor(channel.country)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    if (isFullscreen && onOpenChannelDrawer != null) {
                        IconButton(
                            onClick = {
                                interactionNonce += 1
                                onOpenChannelDrawer()
                            },
                            modifier = Modifier.testTag("tablet_fullscreen_drawer_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ViewList,
                                contentDescription = "Kanal listesini aç",
                                tint = BroadcastCyan,
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            onToggleFavorite()
                            interactionNonce += 1
                        },
                        modifier = Modifier.testTag("tablet_player_favorite_button"),
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                            contentDescription = if (isFavorite) {
                                stringResource(R.string.cd_favorite_remove)
                            } else {
                                stringResource(R.string.cd_favorite_add)
                            },
                            tint = if (isFavorite) FavoriteGold else InkPrimary,
                        )
                    }
                }

                // Bottom gradient control bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    ObsidianBackground.copy(alpha = 0.88f),
                                )
                            )
                        )
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = {
                            onZapPrevious()
                            interactionNonce += 1
                        },
                        modifier = Modifier.testTag("tablet_player_prev_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipPrevious,
                            contentDescription = stringResource(R.string.cd_previous_channel),
                            tint = InkPrimary,
                        )
                    }

                    IconButton(
                        onClick = {
                            playerController.togglePlayPause()
                            interactionNonce += 1
                        },
                        modifier = Modifier.testTag("tablet_player_play_pause_button"),
                    ) {
                        Icon(
                            imageVector = if (playerState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = stringResource(R.string.cd_play_pause),
                            tint = InkPrimary,
                        )
                    }

                    IconButton(
                        onClick = {
                            onZapNext()
                            interactionNonce += 1
                        },
                        modifier = Modifier.testTag("tablet_player_skip_next_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipNext,
                            contentDescription = stringResource(R.string.cd_next_channel),
                            tint = InkPrimary,
                        )
                    }

                    IconButton(
                        onClick = {
                            playerController.toggleMute()
                            interactionNonce += 1
                        },
                        modifier = Modifier.testTag("tablet_player_mute_button"),
                    ) {
                        Icon(
                            imageVector = if (playerState.isMuted) {
                                Icons.AutoMirrored.Filled.VolumeOff
                            } else {
                                Icons.AutoMirrored.Filled.VolumeUp
                            },
                            contentDescription = if (playerState.isMuted) {
                                stringResource(R.string.cd_unmute)
                            } else {
                                stringResource(R.string.cd_mute)
                            },
                            tint = if (playerState.isMuted) LiveCrimson else InkPrimary,
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    if (!isFullscreen && onToggleTheaterMode != null) {
                        IconButton(
                            onClick = {
                                interactionNonce += 1
                                onToggleTheaterMode()
                            },
                            modifier = Modifier.testTag("tablet_player_theater_button"),
                        ) {
                            Icon(
                                imageVector = if (isTheaterMode) {
                                    Icons.Filled.CloseFullscreen
                                } else {
                                    Icons.Filled.OpenInFull
                                },
                                contentDescription = if (isTheaterMode) {
                                    "Kanal listesini göster"
                                } else {
                                    "Sinema moduna genişlet"
                                },
                                tint = InkPrimary,
                            )
                        }
                    }

                    // Prominent one-tap Fullscreen button (48.dp touch target)
                    Surface(
                        shape = CircleShape,
                        color = SlateSurface.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, BroadcastCyan.copy(alpha = 0.55f)),
                    ) {
                        IconButton(
                            onClick = onToggleFullscreen,
                            modifier = Modifier.testTag("tablet_player_fullscreen_button"),
                        ) {
                            Icon(
                                imageVector = if (isFullscreen) {
                                    Icons.Filled.FullscreenExit
                                } else {
                                    Icons.Filled.Fullscreen
                                },
                                contentDescription = if (isFullscreen) {
                                    stringResource(R.string.cd_fullscreen_exit)
                                } else {
                                    stringResource(R.string.cd_fullscreen_enter)
                                },
                                tint = BroadcastCyan,
                            )
                        }
                    }
                }
            }
        }

        // In fullscreen error state, still allow tapping back or opening drawer
        if (isFullscreen && playerState.status == PlaybackStatus.ERROR) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .safeDrawingPadding()
                    .padding(8.dp),
            ) {
                IconButton(
                    onClick = onToggleFullscreen,
                    modifier = Modifier.testTag("tablet_fullscreen_error_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_fullscreen_exit),
                        tint = InkPrimary,
                    )
                }
                if (onOpenChannelDrawer != null) {
                    IconButton(
                        onClick = onOpenChannelDrawer,
                        modifier = Modifier.testTag("tablet_fullscreen_error_drawer_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ViewList,
                            contentDescription = "Kanal listesini aç",
                            tint = BroadcastCyan,
                        )
                    }
                }
            }
        }
    }
}
