package com.example.ui.tv

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.OutlinedButtonDefaults
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import com.example.R
import com.example.model.CategoryCatalog
import com.example.model.Channel
import com.example.model.CountryCatalog
import com.example.player.IptvPlayerController
import com.example.player.PlaybackStatus
import com.example.ui.components.BroadcastLoadingRing
import com.example.ui.components.ChannelLogo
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
import com.example.ui.theme.SlateSurfaceElevated
import kotlinx.coroutines.delay

private enum class TvQuickListTab {
    FAVORITES,
    ALL,
}

@Composable
fun TvFullscreenPlayer(
    channel: Channel,
    favoriteChannels: List<Channel>,
    allChannels: List<Channel>,
    favoriteIds: Set<String>,
    playerController: IptvPlayerController,
    onSelectChannel: (Channel) -> Unit,
    onZapNext: () -> Unit,
    onZapPrevious: () -> Unit,
    onExitPlayer: () -> Unit,
) {
    // Collect player state locally so playback ticks never recompose TV browse/settings
    val playerState by playerController.state.collectAsStateWithLifecycle()

    var isInfoBannerVisible by remember { mutableStateOf(true) }
    var infoBannerNonce by remember { mutableIntStateOf(0) }
    var isQuickListOpen by remember { mutableStateOf(false) }
    var quickListTab by remember { mutableStateOf(TvQuickListTab.FAVORITES) }

    val rootFocusRequester = remember { FocusRequester() }
    val retryButtonFocusRequester = remember { FocusRequester() }

    fun revealInfoBanner() {
        isInfoBannerVisible = true
        infoBannerNonce += 1
    }

    fun openQuickChannelList() {
        // Always open on Favoriler first; user presses D-pad Right to switch to Tüm Kanallar
        quickListTab = TvQuickListTab.FAVORITES
        isInfoBannerVisible = false
        isQuickListOpen = true
    }

    // Back closes quick channel list first; when closed, exits fullscreen to TV Home/Settings
    BackHandler {
        if (isQuickListOpen) {
            isQuickListOpen = false
        } else {
            onExitPlayer()
        }
    }

    // Show brief info banner whenever the active channel changes
    LaunchedEffect(channel.id) {
        if (!isQuickListOpen) {
            revealInfoBanner()
        }
    }

    // Auto-hide non-interactive info banner after 3.2 seconds
    LaunchedEffect(isInfoBannerVisible, infoBannerNonce, isQuickListOpen, playerState.status) {
        if (isInfoBannerVisible && !isQuickListOpen && playerState.status != PlaybackStatus.ERROR) {
            delay(3_200L)
            isInfoBannerVisible = false
        }
    }

    // Restore root D-pad focus cleanly when error overlay or quick channel list toggles
    LaunchedEffect(playerState.status, isQuickListOpen) {
        if (isQuickListOpen) return@LaunchedEffect
        try {
            if (playerState.status == PlaybackStatus.ERROR) {
                retryButtonFocusRequester.requestFocus()
            } else {
                rootFocusRequester.requestFocus()
            }
        } catch (_: Exception) {
            // Focus tree may still be settling
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(rootFocusRequester)
            .focusable()
            .onPreviewKeyEvent { keyEvent ->
                if (isQuickListOpen) return@onPreviewKeyEvent false
                if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false

                when (keyEvent.key) {
                    Key.DirectionUp, Key.ChannelUp -> {
                        onZapNext()
                        revealInfoBanner()
                        true
                    }
                    Key.DirectionDown, Key.ChannelDown -> {
                        onZapPrevious()
                        revealInfoBanner()
                        true
                    }
                    Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                        if (playerState.status == PlaybackStatus.ERROR) {
                            false // Let focused error button execute click
                        } else {
                            openQuickChannelList()
                            true
                        }
                    }
                    Key.DirectionLeft, Key.DirectionRight -> {
                        if (playerState.status == PlaybackStatus.ERROR) {
                            false
                        } else {
                            revealInfoBanner()
                            true
                        }
                    }
                    else -> false
                }
            }
            .testTag("tv_fullscreen_player"),
    ) {
        // Full-bleed Media3 video surface (single tap toggles play/pause for pointer/air-mouse)
        Media3PlayerSurface(
            player = playerController.exoPlayer,
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {
                    if (isQuickListOpen) {
                        isQuickListOpen = false
                    } else if (playerState.status != PlaybackStatus.ERROR) {
                        playerController.togglePlayPause()
                        revealInfoBanner()
                    }
                },
        )

        // Paused center indicator
        AnimatedVisibility(
            visible = playerState.status == PlaybackStatus.PAUSED && !isQuickListOpen,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Surface(
                shape = CircleShape,
                colors = SurfaceDefaults.colors(containerColor = ObsidianBackground.copy(alpha = 0.78f)),
                modifier = Modifier.size(72.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Pause,
                        contentDescription = stringResource(R.string.cd_play_pause),
                        tint = BroadcastCyan,
                        modifier = Modifier.size(36.dp),
                    )
                }
            }
        }

        // Buffering Indicator
        AnimatedVisibility(
            visible = playerState.status == PlaybackStatus.BUFFERING && !isQuickListOpen,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                colors = SurfaceDefaults.colors(
                    containerColor = ObsidianBackground.copy(alpha = 0.86f),
                ),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    BroadcastLoadingRing(modifier = Modifier.size(32.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.stream_loading),
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPrimary,
                        )
                        Text(
                            text = channel.name,
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary,
                        )
                    }
                }
            }
        }

        // Error Overlay with D-pad Focusable Retry, Next Channel, and Quick Channel List
        AnimatedVisibility(
            visible = playerState.status == PlaybackStatus.ERROR && !isQuickListOpen,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBackground.copy(alpha = 0.84f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 48.dp, vertical = 27.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    modifier = Modifier.widthIn(max = 580.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = SurfaceDefaults.colors(containerColor = MidnightSurface),
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(LiveCrimsonDark),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ErrorOutline,
                                contentDescription = null,
                                tint = LiveCrimson,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "#${String.format("%03d", channel.channelNumber)} • ${channel.name}",
                            style = MaterialTheme.typography.labelMedium,
                            color = BroadcastCyanSoft,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = playerState.errorMessage ?: "Yayın açılamadı.",
                            style = MaterialTheme.typography.titleLarge,
                            color = InkPrimary,
                        )
                        if (!playerState.errorDetail.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = playerState.errorDetail!!,
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkSecondary,
                            )
                        }
                        Spacer(modifier = Modifier.height(22.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Button(
                                onClick = { playerController.retry() },
                                modifier = Modifier
                                    .focusRequester(retryButtonFocusRequester)
                                    .testTag("tv_player_retry_button"),
                                colors = ButtonDefaults.colors(
                                    containerColor = BroadcastCyan,
                                    contentColor = InkOnCyan,
                                    focusedContainerColor = BroadcastCyanSoft,
                                    focusedContentColor = InkOnCyan,
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(text = stringResource(R.string.retry))
                            }

                            OutlinedButton(
                                onClick = onZapNext,
                                modifier = Modifier.testTag("tv_player_next_button"),
                                colors = OutlinedButtonDefaults.colors(
                                    contentColor = InkPrimary,
                                    focusedContainerColor = SlateSurfaceElevated,
                                    focusedContentColor = InkPrimary,
                                ),
                                border = OutlinedButtonDefaults.border(
                                    border = Border(BorderStroke(1.5.dp, SlateOutline)),
                                    focusedBorder = Border(BorderStroke(2.5.dp, BroadcastCyan)),
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SkipNext,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(text = stringResource(R.string.next_channel))
                            }

                            OutlinedButton(
                                onClick = { openQuickChannelList() },
                                modifier = Modifier.testTag("tv_player_error_list_button"),
                                colors = OutlinedButtonDefaults.colors(
                                    contentColor = InkPrimary,
                                    focusedContainerColor = SlateSurfaceElevated,
                                    focusedContentColor = InkPrimary,
                                ),
                                border = OutlinedButtonDefaults.border(
                                    border = Border(BorderStroke(1.5.dp, SlateOutline)),
                                    focusedBorder = Border(BorderStroke(2.5.dp, BroadcastCyan)),
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(text = "Kanal Listesi")
                            }
                        }
                    }
                }
            }
        }

        // Clean, Distraction-Free Info Banner (NO favorite toggle during playback!)
        AnimatedVisibility(
            visible = isInfoBannerVisible && !isQuickListOpen && playerState.status != PlaybackStatus.ERROR,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                ObsidianBackground.copy(alpha = 0.90f),
                            )
                        )
                    )
                    .padding(horizontal = 48.dp, vertical = 28.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        ChannelLogo(
                            logoUrl = channel.logoUrl,
                            channelName = channel.name,
                            cornerRadius = 10.dp,
                            modifier = Modifier.size(width = 68.dp, height = 46.dp),
                        )
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "#${String.format("%03d", channel.channelNumber)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = BroadcastCyan,
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(LiveCrimsonDark.copy(alpha = 0.9f))
                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                ) {
                                    LivePulseDot(modifier = Modifier.size(7.dp), animated = false)
                                    Text(
                                        text = stringResource(R.string.live_badge),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkPrimary,
                                    )
                                }
                                if (playerState.videoHeight > 0) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(SlateSurface)
                                            .padding(horizontal = 7.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            text = "${playerState.videoHeight}p",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = BroadcastCyanSoft,
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = channel.name,
                                style = MaterialTheme.typography.headlineSmall,
                                color = InkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${CategoryCatalog.labelFor(channel.primaryCategory)} • ${CountryCatalog.labelFor(channel.country)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary,
                            )
                        }
                    }

                    // Compact Remote Legend on Bottom-Right
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        colors = SurfaceDefaults.colors(containerColor = MidnightSurface.copy(alpha = 0.86f)),
                    ) {
                        Text(
                            text = "OK: Kanal Listesi  •  ▲▼: Kanal  •  Geri: Menü",
                            style = MaterialTheme.typography.labelMedium,
                            color = InkSecondary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        )
                    }
                }
            }
        }

        // Fast Left-Side Quick Channel List Overlay (Triggered by Center / OK)
        if (isQuickListOpen) {
            TvQuickChannelDrawer(
                activeTab = quickListTab,
                currentChannelId = channel.id,
                favoriteChannels = favoriteChannels,
                allChannels = allChannels,
                favoriteIds = favoriteIds,
                onSwitchTab = { nextTab -> quickListTab = nextTab },
                onSelectChannel = { chosen ->
                    isQuickListOpen = false
                    onSelectChannel(chosen)
                },
                onClose = { isQuickListOpen = false },
                modifier = Modifier.align(Alignment.CenterStart),
            )
        }
    }
}

@Composable
private fun TvQuickChannelDrawer(
    activeTab: TvQuickListTab,
    currentChannelId: String,
    favoriteChannels: List<Channel>,
    allChannels: List<Channel>,
    favoriteIds: Set<String>,
    onSwitchTab: (TvQuickListTab) -> Unit,
    onSelectChannel: (Channel) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val displayedChannels = if (activeTab == TvQuickListTab.FAVORITES) {
        favoriteChannels
    } else {
        allChannels
    }

    val listState = rememberLazyListState()
    val targetIndex = remember(activeTab, displayedChannels, currentChannelId) {
        val currentIdx = displayedChannels.indexOfFirst { it.id == currentChannelId }
        if (currentIdx >= 0) currentIdx else 0
    }
    val initialRowFocusRequester = remember { FocusRequester() }
    val emptyStateFocusRequester = remember { FocusRequester() }

    // Scroll immediately and place D-pad focus on the active channel whenever tab opens or switches
    LaunchedEffect(activeTab, displayedChannels.size) {
        if (displayedChannels.isNotEmpty()) {
            val safeIndex = targetIndex.coerceIn(0, displayedChannels.lastIndex)
            listState.scrollToItem((safeIndex - 2).coerceAtLeast(0))
            delay(30L)
            try {
                initialRowFocusRequester.requestFocus()
            } catch (_: Exception) {
                // Ignore transient layout focus race
            }
        } else {
            delay(30L)
            try {
                emptyStateFocusRequester.requestFocus()
            } catch (_: Exception) {
                // Ignore
            }
        }
    }

    Surface(
        modifier = modifier
            .width(420.dp)
            .fillMaxHeight()
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (keyEvent.key) {
                    Key.DirectionRight -> {
                        if (activeTab == TvQuickListTab.FAVORITES) {
                            onSwitchTab(TvQuickListTab.ALL)
                            true
                        } else {
                            true // Stay inside drawer on right edge
                        }
                    }
                    Key.DirectionLeft -> {
                        if (activeTab == TvQuickListTab.ALL) {
                            onSwitchTab(TvQuickListTab.FAVORITES)
                            true
                        } else {
                            true // Stay inside drawer on left edge
                        }
                    }
                    Key.Back, Key.Escape -> {
                        onClose()
                        true
                    }
                    else -> false
                }
            }
            .testTag("tv_quick_channel_drawer"),
        shape = RoundedCornerShape(topEnd = 22.dp, bottomEnd = 22.dp),
        colors = SurfaceDefaults.colors(containerColor = ObsidianBackground.copy(alpha = 0.94f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 36.dp, end = 20.dp, top = 28.dp, bottom = 24.dp),
        ) {
            // Segmented Tab Indicator: Favoriler (Left) <-> Tüm Kanallar (Right)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MidnightSurface)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                TvQuickTabBadge(
                    label = "Favoriler (${favoriteChannels.size})",
                    icon = Icons.Filled.Star,
                    isActive = activeTab == TvQuickListTab.FAVORITES,
                    accentColor = FavoriteGold,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tv_quick_tab_favorites"),
                )
                TvQuickTabBadge(
                    label = "Tüm Kanallar (${allChannels.size})",
                    icon = Icons.Filled.LiveTv,
                    isActive = activeTab == TvQuickListTab.ALL,
                    accentColor = BroadcastCyan,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tv_quick_tab_all"),
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = if (activeTab == TvQuickListTab.FAVORITES) {
                    "▶ Sağ tuş: Tüm Kanallar  •  OK: İzle  •  Geri: Kapat"
                } else {
                    "◀ Sol tuş: Favoriler  •  OK: İzle  •  Geri: Kapat"
                },
                style = MaterialTheme.typography.labelSmall,
                color = BroadcastCyanSoft,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (displayedChannels.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .focusRequester(emptyStateFocusRequester)
                        .focusable(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = FavoriteGold.copy(alpha = 0.7f),
                            modifier = Modifier.size(36.dp),
                        )
                        Text(
                            text = "Henüz favori kanal eklenmedi",
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPrimary,
                        )
                        Text(
                            text = "Tüm kanalları görmek için kumandada Sağ (▶) tuşa basın.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary,
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("tv_quick_channel_list"),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    itemsIndexed(
                        items = displayedChannels,
                        key = { _, item -> item.id },
                        contentType = { _, _ -> "tv_quick_channel" },
                    ) { index, item ->
                        val rowModifier = if (index == targetIndex) {
                            Modifier.focusRequester(initialRowFocusRequester)
                        } else {
                            Modifier
                        }
                        TvQuickChannelRow(
                            channel = item,
                            rankNumber = if (activeTab == TvQuickListTab.FAVORITES) index + 1 else item.channelNumber,
                            isCurrent = item.id == currentChannelId,
                            isFavorite = item.id in favoriteIds,
                            onClick = { onSelectChannel(item) },
                            modifier = rowModifier,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TvQuickTabBadge(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isActive: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(if (isActive) SlateSurfaceElevated else Color.Transparent)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isActive) accentColor else InkSecondary,
            modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (isActive) InkPrimary else InkSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TvQuickChannelRow(
    channel: Channel,
    rankNumber: Int,
    isCurrent: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rowShape = remember { RoundedCornerShape(12.dp) }
    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(58.dp)
            .testTag("tv_quick_channel_${channel.id}"),
        shape = ClickableSurfaceDefaults.shape(shape = rowShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (isCurrent) SlateSurfaceElevated else MidnightSurface,
            contentColor = InkPrimary,
            focusedContainerColor = BroadcastCyan.copy(alpha = 0.22f),
            focusedContentColor = InkPrimary,
            pressedContainerColor = BroadcastCyan.copy(alpha = 0.32f),
            pressedContentColor = InkPrimary,
        ),
        border = ClickableSurfaceDefaults.border(
            border = if (isCurrent) {
                Border(BorderStroke(1.dp, BroadcastCyan.copy(alpha = 0.55f)), shape = rowShape)
            } else {
                Border.None
            },
            focusedBorder = Border(BorderStroke(2.5.dp, BroadcastCyan), shape = rowShape),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.0f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = String.format("%03d", rankNumber),
                style = MaterialTheme.typography.labelMedium,
                color = if (isCurrent) BroadcastCyan else InkSecondary,
                modifier = Modifier.width(34.dp),
            )
            ChannelLogo(
                logoUrl = channel.logoUrl,
                channelName = channel.name,
                cornerRadius = 8.dp,
                modifier = Modifier.size(width = 44.dp, height = 30.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = CategoryCatalog.labelFor(channel.primaryCategory),
                    style = MaterialTheme.typography.labelSmall,
                    color = InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (isCurrent) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = BroadcastCyan,
                    modifier = Modifier.size(18.dp),
                )
            } else if (isFavorite) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = null,
                    tint = FavoriteGold,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
    }
}
