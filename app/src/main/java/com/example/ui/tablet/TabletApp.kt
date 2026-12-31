package com.example.ui.tablet

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.RepoUpdateStatus
import com.example.model.CategoryCatalog
import com.example.model.Channel
import com.example.model.CountryCatalog
import com.example.model.ThemeModePreference
import com.example.model.UiModePreference
import com.example.player.IptvPlayerController
import com.example.player.PlayerUiState
import com.example.ui.IptvUiState
import com.example.ui.components.ChannelLogo
import com.example.ui.components.LivePulseDot
import com.example.ui.components.dragReorderHandle
import com.example.ui.components.dragReorderItem
import com.example.ui.components.rememberDragReorderController
import com.example.ui.theme.CanliTvTabletTheme
import com.example.ui.theme.LocalBroadcastPalette

@Composable
fun TabletApp(
    uiState: IptvUiState,
    playerState: PlayerUiState,
    playerController: IptvPlayerController,
    darkTheme: Boolean,
    onSelectChannel: (Channel) -> Unit,
    onZapNext: () -> Unit,
    onZapPrevious: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onReorderFavoriteChannel: (String, String) -> Unit,
    onSelectCategory: (String) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleCountry: (String) -> Unit,
    onSelectUiMode: (UiModePreference) -> Unit,
    onSelectThemeMode: (ThemeModePreference) -> Unit,
    onSetPipEnabled: (Boolean) -> Unit,
    onSetBackgroundPlaybackEnabled: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    onCheckRepoUpdates: () -> Unit,
    onOpenSettings: () -> Unit,
    onCloseSettings: () -> Unit,
    onSetFullscreen: (Boolean) -> Unit,
) {
    var selectedDestination by rememberSaveable { mutableStateOf(TabletDestination.STUDIO) }
    var isTheaterMode by rememberSaveable { mutableStateOf(false) }
    var isPortraitGridMode by rememberSaveable { mutableStateOf(false) }
    var isFullscreenDrawerOpen by remember { mutableStateOf(false) }

    CanliTvTabletTheme(darkTheme = darkTheme) {
        val palette = LocalBroadcastPalette.current
        if (uiState.isTabletFullscreen && uiState.currentChannel != null) {
            BackHandler {
                if (isFullscreenDrawerOpen) {
                    isFullscreenDrawerOpen = false
                } else {
                    onSetFullscreen(false)
                }
            }

            TabletFullscreenWithDrawer(
                uiState = uiState,
                playerState = playerState,
                playerController = playerController,
                isDrawerOpen = isFullscreenDrawerOpen,
                onOpenDrawer = { isFullscreenDrawerOpen = true },
                onCloseDrawer = { isFullscreenDrawerOpen = false },
                onExitFullscreen = {
                    isFullscreenDrawerOpen = false
                    onSetFullscreen(false)
                },
                onSelectChannel = { channel ->
                    onSelectChannel(channel)
                    isFullscreenDrawerOpen = false
                },
                onToggleFavorite = onToggleFavorite,
                onSearchQueryChange = onSearchQueryChange,
                onZapPrevious = onZapPrevious,
                onZapNext = onZapNext,
            )
        } else {
            if (selectedDestination != TabletDestination.STUDIO) {
                BackHandler {
                    selectedDestination = TabletDestination.STUDIO
                }
            }

            Scaffold(
                containerColor = palette.background,
                contentWindowInsets = WindowInsets.safeDrawing,
            ) { innerPadding ->
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .drawBehind {
                            drawRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        palette.accent.copy(alpha = if (palette.isDark) 0.08f else 0.06f),
                                        Color.Transparent,
                                    ),
                                    center = Offset(size.width * 0.72f, size.height * 0.06f),
                                    radius = size.maxDimension * 0.6f,
                                )
                            )
                        },
                ) {
                    val isWideLandscape = maxWidth >= 700.dp && maxWidth > maxHeight

                    if (isWideLandscape) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            // Canonical Tablet Navigation Rail
                            TabletNavigationRail(
                                selectedDestination = selectedDestination,
                                uiState = uiState,
                                onSelectDestination = { destination ->
                                    selectedDestination = destination
                                    if (destination == TabletDestination.FAVORITES) {
                                        onSelectCategory(CategoryCatalog.KEY_FAVORITES)
                                    } else if (destination == TabletDestination.GUIDE &&
                                        uiState.selectedCategoryKey == CategoryCatalog.KEY_FAVORITES
                                    ) {
                                        onSelectCategory(CategoryCatalog.KEY_ALL)
                                    }
                                },
                                onRefresh = onRefresh,
                                onOpenSettings = onOpenSettings,
                            )

                            VerticalDivider(color = palette.outlineSubtle)

                            // Main Workspace Canvas
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                            ) {
                                if (uiState.isRefreshing) {
                                    LinearProgressIndicator(
                                        modifier = Modifier.fillMaxWidth(),
                                        color = palette.accent,
                                        trackColor = palette.surfaceCard,
                                    )
                                }

                                when (selectedDestination) {
                                    TabletDestination.STUDIO -> {
                                        TabletStudioWorkspace(
                                            uiState = uiState,
                                            playerState = playerState,
                                            playerController = playerController,
                                            isTheaterMode = isTheaterMode,
                                            onToggleTheaterMode = { isTheaterMode = !isTheaterMode },
                                            onSelectChannel = onSelectChannel,
                                            onZapNext = onZapNext,
                                            onZapPrevious = onZapPrevious,
                                            onToggleFavorite = onToggleFavorite,
                                            onReorderFavoriteChannel = onReorderFavoriteChannel,
                                            onSelectCategory = onSelectCategory,
                                            onSearchQueryChange = onSearchQueryChange,
                                            onRefresh = onRefresh,
                                            onEnterFullscreen = {
                                                if (uiState.currentChannel != null) {
                                                    onSetFullscreen(true)
                                                }
                                            },
                                        )
                                    }

                                    TabletDestination.GUIDE, TabletDestination.FAVORITES -> {
                                        val isFavDestination = selectedDestination == TabletDestination.FAVORITES
                                        TabletVisualGridWorkspace(
                                            title = if (isFavDestination) "Favori Kanallar" else "Kanal Rehberi",
                                            isFavoritesOnly = isFavDestination,
                                            uiState = uiState,
                                            playerState = playerState,
                                            playerController = playerController,
                                            onSelectChannel = { channel ->
                                                onSelectChannel(channel)
                                                selectedDestination = TabletDestination.STUDIO
                                            },
                                            onToggleFavorite = onToggleFavorite,
                                            onReorderFavoriteChannel = onReorderFavoriteChannel,
                                            onSelectCategory = onSelectCategory,
                                            onSearchQueryChange = onSearchQueryChange,
                                            onRefresh = onRefresh,
                                            onOpenStudio = { selectedDestination = TabletDestination.STUDIO },
                                            onZapNext = onZapNext,
                                            onEnterFullscreen = {
                                                if (uiState.currentChannel != null) {
                                                    onSetFullscreen(true)
                                                }
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        // Portrait / Vertical Tablet Layout
                        TabletPortraitLayout(
                            uiState = uiState,
                            playerState = playerState,
                            playerController = playerController,
                            isGridMode = isPortraitGridMode,
                            onToggleGridMode = { isPortraitGridMode = !isPortraitGridMode },
                            onSelectChannel = onSelectChannel,
                            onZapNext = onZapNext,
                            onZapPrevious = onZapPrevious,
                            onToggleFavorite = onToggleFavorite,
                            onReorderFavoriteChannel = onReorderFavoriteChannel,
                            onSelectCategory = onSelectCategory,
                            onSearchQueryChange = onSearchQueryChange,
                            onRefresh = onRefresh,
                            onOpenSettings = onOpenSettings,
                            onEnterFullscreen = {
                                if (uiState.currentChannel != null) {
                                    onSetFullscreen(true)
                                }
                            },
                        )
                    }
                }
            }
        }

        if (uiState.isSettingsOpen) {
            TabletSettingsDialog(
                uiState = uiState,
                onToggleCountry = onToggleCountry,
                onSelectUiMode = onSelectUiMode,
                onSelectThemeMode = onSelectThemeMode,
                onSetPipEnabled = onSetPipEnabled,
                onSetBackgroundPlaybackEnabled = onSetBackgroundPlaybackEnabled,
                onRefresh = onRefresh,
                onCheckRepoUpdates = onCheckRepoUpdates,
                onDismiss = onCloseSettings,
            )
        }
    }
}

@Composable
private fun TabletStudioWorkspace(
    uiState: IptvUiState,
    playerState: PlayerUiState,
    playerController: IptvPlayerController,
    isTheaterMode: Boolean,
    onToggleTheaterMode: () -> Unit,
    onSelectChannel: (Channel) -> Unit,
    onZapNext: () -> Unit,
    onZapPrevious: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onReorderFavoriteChannel: (String, String) -> Unit,
    onSelectCategory: (String) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onEnterFullscreen: () -> Unit,
) {
    val palette = LocalBroadcastPalette.current
    val favoriteChannels = remember(uiState.allChannels, uiState.favoriteOrder, uiState.favoriteIds) {
        val rankMap = uiState.favoriteOrder.withIndex().associate { it.value to it.index }
        uiState.allChannels
            .filter { it.id in uiState.favoriteIds }
            .sortedBy { rankMap[it.id] ?: Int.MAX_VALUE }
    }
    val quickZapChannels = remember(favoriteChannels, uiState.filteredChannels) {
        if (favoriteChannels.isNotEmpty()) favoriteChannels.take(14)
        else uiState.filteredChannels.take(12)
    }
    val quickZapTitle = if (favoriteChannels.isNotEmpty()) {
        "HIZLI GEÇİŞ • FAVORİLER (${favoriteChannels.size})"
    } else {
        "HIZLI GEÇİŞ • KANALLAR"
    }

    Row(modifier = Modifier.fillMaxSize()) {
        // Left/Center Cinema Stage
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(22.dp),
                color = Color.Black,
                border = BorderStroke(1.dp, palette.outline),
                tonalElevation = 4.dp,
            ) {
                TabletPlayerSurfaceBox(
                    channel = uiState.currentChannel,
                    isFavorite = uiState.currentChannel?.id in uiState.favoriteIds,
                    isFullscreen = false,
                    playerState = playerState,
                    playerController = playerController,
                    onToggleFullscreen = onEnterFullscreen,
                    onToggleFavorite = {
                        uiState.currentChannel?.let { onToggleFavorite(it.id) }
                    },
                    onZapPrevious = onZapPrevious,
                    onZapNext = onZapNext,
                    isTheaterMode = isTheaterMode,
                    onToggleTheaterMode = onToggleTheaterMode,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            // Now Playing Control Deck
            uiState.currentChannel?.let { activeChannel ->
                TabletNowPlayingDeck(
                    channel = activeChannel,
                    isFavorite = activeChannel.id in uiState.favoriteIds,
                    isMuted = playerState.isMuted,
                    isTheaterMode = isTheaterMode,
                    onToggleFavorite = { onToggleFavorite(activeChannel.id) },
                    onToggleMute = { playerController.toggleMute() },
                    onToggleTheaterMode = onToggleTheaterMode,
                    onEnterFullscreen = onEnterFullscreen,
                )
            }

            // Quick-Zap Horizontal Strip directly beneath the cinema stage
            if (quickZapChannels.isNotEmpty()) {
                TabletQuickZapStrip(
                    title = quickZapTitle,
                    channels = quickZapChannels,
                    activeChannelId = uiState.currentChannel?.id,
                    onSelectChannel = onSelectChannel,
                )
            }
        }

        // Collapsible Right Channel Guide Panel
        AnimatedVisibility(
            visible = !isTheaterMode,
            enter = expandHorizontally(expandFrom = Alignment.End) + fadeIn(),
            exit = shrinkHorizontally(shrinkTowards = Alignment.End) + fadeOut(),
        ) {
            Row(modifier = Modifier.fillMaxHeight()) {
                VerticalDivider(color = palette.outlineSubtle)
                Column(
                    modifier = Modifier
                        .width(356.dp)
                        .fillMaxHeight()
                        .background(palette.surface),
                ) {
                    TabletSearchField(
                        query = uiState.searchQuery,
                        onQueryChange = onSearchQueryChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                    TabletCategoryChipRow(
                        categories = uiState.categories,
                        selectedCategoryKey = uiState.selectedCategoryKey,
                        onSelectCategory = onSelectCategory,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    HorizontalDivider(color = palette.outlineSubtle)

                    if (uiState.isLoadingChannels ||
                        (uiState.loadError != null && uiState.allChannels.isEmpty()) ||
                        uiState.filteredChannels.isEmpty()
                    ) {
                        val emptyText = if (uiState.selectedCategoryKey == CategoryCatalog.KEY_FAVORITES) {
                            stringResource(R.string.favorites_empty)
                        } else {
                            stringResource(R.string.channels_empty)
                        }
                        TabletStatusPlaceholder(
                            isLoading = uiState.isLoadingChannels,
                            errorMessage = if (uiState.allChannels.isEmpty()) uiState.loadError else null,
                            emptyMessage = emptyText,
                            onRetry = onRefresh,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        val canDragReorder = uiState.selectedCategoryKey == CategoryCatalog.KEY_FAVORITES &&
                            uiState.searchQuery.isBlank() &&
                            uiState.filteredChannels.size > 1
                        val listState = rememberLazyListState()
                        val dragController = rememberDragReorderController(
                            listState = listState,
                            onMove = onReorderFavoriteChannel,
                        )
                        if (canDragReorder) {
                            TabletDragReorderHintBanner()
                        }
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .testTag("tablet_channel_list"),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            items(
                                items = uiState.filteredChannels,
                                key = { it.id },
                            ) { channel ->
                                TabletChannelRow(
                                    channel = channel,
                                    isSelected = uiState.currentChannel?.id == channel.id,
                                    isFavorite = channel.id in uiState.favoriteIds,
                                    showCountry = uiState.selectedCountries.size > 1,
                                    onClick = { onSelectChannel(channel) },
                                    onToggleFavorite = { onToggleFavorite(channel.id) },
                                    modifier = if (canDragReorder) {
                                        Modifier.dragReorderItem(dragController, channel.id)
                                    } else {
                                        Modifier
                                    },
                                    dragHandleModifier = if (canDragReorder) {
                                        Modifier.dragReorderHandle(dragController, channel.id)
                                    } else {
                                        null
                                    },
                                    isDragging = canDragReorder && dragController.isDragging(channel.id),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabletVisualGridWorkspace(
    title: String,
    isFavoritesOnly: Boolean,
    uiState: IptvUiState,
    playerState: PlayerUiState,
    playerController: IptvPlayerController,
    onSelectChannel: (Channel) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onReorderFavoriteChannel: (String, String) -> Unit,
    onSelectCategory: (String) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onOpenStudio: () -> Unit,
    onZapNext: () -> Unit,
    onEnterFullscreen: () -> Unit,
) {
    val palette = LocalBroadcastPalette.current
    var isReorderListMode by rememberSaveable(isFavoritesOnly) { mutableStateOf(false) }

    val displayedChannels = remember(
        uiState.filteredChannels,
        uiState.allChannels,
        uiState.favoriteOrder,
        uiState.favoriteIds,
        isFavoritesOnly,
    ) {
        if (isFavoritesOnly) {
            val rankMap = uiState.favoriteOrder.withIndex().associate { it.value to it.index }
            uiState.filteredChannels
                .filter { it.id in uiState.favoriteIds }
                .sortedBy { rankMap[it.id] ?: Int.MAX_VALUE }
        } else {
            uiState.filteredChannels
        }
    }

    val canReorderFavorites = isFavoritesOnly && uiState.searchQuery.isBlank() && displayedChannels.size > 1
    if (!canReorderFavorites && isReorderListMode) {
        isReorderListMode = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 14.dp),
    ) {
        // Top Header Row with Title + Reorder toggle (on Favorites) + Integrated Wide Search Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.textPrimary,
                )
                Text(
                    text = "${displayedChannels.size} canlı yayın • ${uiState.selectedCountries.sorted().joinToString(", ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )
            }

            if (canReorderFavorites) {
                FilledTonalButton(
                    onClick = { isReorderListMode = !isReorderListMode },
                    modifier = Modifier.testTag("tablet_favorites_reorder_toggle"),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (isReorderListMode) palette.accent else palette.surfaceCard,
                        contentColor = if (isReorderListMode) palette.onAccent else palette.accentSoft,
                    ),
                ) {
                    Icon(
                        imageVector = if (isReorderListMode) Icons.Filled.Check else Icons.Filled.SwapVert,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = if (isReorderListMode) "Bitti" else "Sırala")
                }
            }

            TabletSearchField(
                query = uiState.searchQuery,
                onQueryChange = onSearchQueryChange,
                modifier = Modifier.width(300.dp),
            )
        }

        if (!isFavoritesOnly) {
            Spacer(modifier = Modifier.height(10.dp))
            TabletCategoryChipRow(
                categories = uiState.categories,
                selectedCategoryKey = uiState.selectedCategoryKey,
                onSelectCategory = onSelectCategory,
                contentPadding = PaddingValues(0.dp),
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (uiState.isLoadingChannels ||
            (uiState.loadError != null && uiState.allChannels.isEmpty()) ||
            displayedChannels.isEmpty()
        ) {
            val emptyText = if (isFavoritesOnly) {
                stringResource(R.string.favorites_empty)
            } else {
                stringResource(R.string.channels_empty)
            }
            TabletStatusPlaceholder(
                isLoading = uiState.isLoadingChannels,
                errorMessage = if (uiState.allChannels.isEmpty()) uiState.loadError else null,
                emptyMessage = emptyText,
                onRetry = onRefresh,
                modifier = Modifier.weight(1f),
            )
        } else if (isReorderListMode && canReorderFavorites) {
            val favListState = rememberLazyListState()
            val favDragController = rememberDragReorderController(
                listState = favListState,
                onMove = onReorderFavoriteChannel,
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                TabletDragReorderHintBanner(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp),
                )
                Spacer(modifier = Modifier.height(6.dp))
                LazyColumn(
                    state = favListState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .testTag("tablet_favorites_reorder_list"),
                    contentPadding = PaddingValues(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(
                        items = displayedChannels,
                        key = { it.id },
                    ) { channel ->
                        TabletChannelRow(
                            channel = channel,
                            isSelected = uiState.currentChannel?.id == channel.id,
                            isFavorite = channel.id in uiState.favoriteIds,
                            showCountry = uiState.selectedCountries.size > 1,
                            onClick = { onSelectChannel(channel) },
                            onToggleFavorite = { onToggleFavorite(channel.id) },
                            modifier = Modifier.dragReorderItem(favDragController, channel.id),
                            dragHandleModifier = Modifier.dragReorderHandle(favDragController, channel.id),
                            isDragging = favDragController.isDragging(channel.id),
                        )
                    }
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 188.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("tablet_channel_grid"),
                contentPadding = PaddingValues(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(
                    items = displayedChannels,
                    key = { it.id },
                ) { channel ->
                    TabletChannelGridCard(
                        channel = channel,
                        isSelected = uiState.currentChannel?.id == channel.id,
                        isFavorite = channel.id in uiState.favoriteIds,
                        showCountry = uiState.selectedCountries.size > 1,
                        onClick = { onSelectChannel(channel) },
                        onToggleFavorite = { onToggleFavorite(channel.id) },
                    )
                }
            }
        }

        // Docked Mini-Player Bar at bottom of Grid/Favorites Workspace
        uiState.currentChannel?.let { activeChannel ->
            Spacer(modifier = Modifier.height(10.dp))
            TabletMiniPlayerBar(
                channel = activeChannel,
                playerState = playerState,
                onOpenStudio = onOpenStudio,
                onTogglePlayPause = { playerController.togglePlayPause() },
                onToggleMute = { playerController.toggleMute() },
                onZapNext = onZapNext,
                onEnterFullscreen = onEnterFullscreen,
            )
        }
    }
}

@Composable
private fun TabletPortraitLayout(
    uiState: IptvUiState,
    playerState: PlayerUiState,
    playerController: IptvPlayerController,
    isGridMode: Boolean,
    onToggleGridMode: () -> Unit,
    onSelectChannel: (Channel) -> Unit,
    onZapNext: () -> Unit,
    onZapPrevious: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onReorderFavoriteChannel: (String, String) -> Unit,
    onSelectCategory: (String) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
    onEnterFullscreen: () -> Unit,
) {
    val palette = LocalBroadcastPalette.current
    val hasRepoUpdate = uiState.repoUpdateStatus is RepoUpdateStatus.UpdateAvailable

    Column(modifier = Modifier.fillMaxSize()) {
        // Portrait Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.surface)
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.accentContainer),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.accent,
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary,
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    LivePulseDot(modifier = Modifier.size(7.dp))
                }
                Text(
                    text = "${uiState.selectedCountries.sorted().joinToString(", ")} • ${uiState.filteredChannels.size} kanal",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            IconButton(
                onClick = onToggleGridMode,
                modifier = Modifier.testTag("tablet_portrait_layout_toggle"),
            ) {
                Icon(
                    imageVector = if (isGridMode) {
                        Icons.AutoMirrored.Filled.ViewList
                    } else {
                        Icons.Filled.GridView
                    },
                    contentDescription = if (isGridMode) "Liste görünümü" else "Izgara görünümü",
                    tint = palette.textSecondary,
                )
            }

            IconButton(
                onClick = onRefresh,
                enabled = !uiState.isRefreshing,
                modifier = Modifier.testTag("tablet_refresh_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = stringResource(R.string.cd_refresh),
                    tint = palette.textSecondary,
                )
            }

            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("tablet_settings_button"),
            ) {
                BadgedBox(
                    badge = {
                        if (hasRepoUpdate) {
                            Badge(
                                containerColor = palette.accent,
                                modifier = Modifier.size(8.dp),
                            )
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = stringResource(R.string.cd_settings),
                        tint = palette.accent,
                    )
                }
            }
        }

        if (uiState.isRefreshing) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = palette.accent,
                trackColor = palette.surfaceCard,
            )
        }

        // Sticky 16:9 Live Player
        TabletPlayerSurfaceBox(
            channel = uiState.currentChannel,
            isFavorite = uiState.currentChannel?.id in uiState.favoriteIds,
            isFullscreen = false,
            playerState = playerState,
            playerController = playerController,
            onToggleFullscreen = onEnterFullscreen,
            onToggleFavorite = {
                uiState.currentChannel?.let { onToggleFavorite(it.id) }
            },
            onZapPrevious = onZapPrevious,
            onZapNext = onZapNext,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f),
        )

        HorizontalDivider(color = palette.outlineSubtle)

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(palette.surface),
        ) {
            TabletSearchField(
                query = uiState.searchQuery,
                onQueryChange = onSearchQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            )
            TabletCategoryChipRow(
                categories = uiState.categories,
                selectedCategoryKey = uiState.selectedCategoryKey,
                onSelectCategory = onSelectCategory,
            )
            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(color = palette.outlineSubtle)

            if (uiState.isLoadingChannels ||
                (uiState.loadError != null && uiState.allChannels.isEmpty()) ||
                uiState.filteredChannels.isEmpty()
            ) {
                val emptyText = if (uiState.selectedCategoryKey == CategoryCatalog.KEY_FAVORITES) {
                    stringResource(R.string.favorites_empty)
                } else {
                    stringResource(R.string.channels_empty)
                }
                TabletStatusPlaceholder(
                    isLoading = uiState.isLoadingChannels,
                    errorMessage = if (uiState.allChannels.isEmpty()) uiState.loadError else null,
                    emptyMessage = emptyText,
                    onRetry = onRefresh,
                    modifier = Modifier.weight(1f),
                )
            } else if (isGridMode) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 168.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("tablet_channel_grid"),
                    contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(
                        items = uiState.filteredChannels,
                        key = { it.id },
                    ) { channel ->
                        TabletChannelGridCard(
                            channel = channel,
                            isSelected = uiState.currentChannel?.id == channel.id,
                            isFavorite = channel.id in uiState.favoriteIds,
                            showCountry = uiState.selectedCountries.size > 1,
                            onClick = { onSelectChannel(channel) },
                            onToggleFavorite = { onToggleFavorite(channel.id) },
                        )
                    }
                }
            } else {
                val canDragReorder = uiState.selectedCategoryKey == CategoryCatalog.KEY_FAVORITES &&
                    uiState.searchQuery.isBlank() &&
                    uiState.filteredChannels.size > 1
                val portraitListState = rememberLazyListState()
                val portraitDragController = rememberDragReorderController(
                    listState = portraitListState,
                    onMove = onReorderFavoriteChannel,
                )
                if (canDragReorder) {
                    TabletDragReorderHintBanner()
                }
                LazyColumn(
                    state = portraitListState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("tablet_channel_list"),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(
                        items = uiState.filteredChannels,
                        key = { it.id },
                    ) { channel ->
                        TabletChannelRow(
                            channel = channel,
                            isSelected = uiState.currentChannel?.id == channel.id,
                            isFavorite = channel.id in uiState.favoriteIds,
                            showCountry = uiState.selectedCountries.size > 1,
                            onClick = { onSelectChannel(channel) },
                            onToggleFavorite = { onToggleFavorite(channel.id) },
                            modifier = if (canDragReorder) {
                                Modifier.dragReorderItem(portraitDragController, channel.id)
                            } else {
                                Modifier
                            },
                            dragHandleModifier = if (canDragReorder) {
                                Modifier.dragReorderHandle(portraitDragController, channel.id)
                            } else {
                                null
                            },
                            isDragging = canDragReorder && portraitDragController.isDragging(channel.id),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TabletDragReorderHintBanner(modifier: Modifier = Modifier) {
    val palette = LocalBroadcastPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.accentContainer.copy(alpha = 0.45f))
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = Icons.Filled.DragHandle,
            contentDescription = null,
            tint = palette.accent,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = "Favorileri sıralamak için soldaki tutamacı yukarı veya aşağı sürükleyin",
            style = MaterialTheme.typography.labelSmall,
            color = palette.accentSoft,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TabletNowPlayingDeck(
    channel: Channel,
    isFavorite: Boolean,
    isMuted: Boolean,
    isTheaterMode: Boolean,
    onToggleFavorite: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleTheaterMode: () -> Unit,
    onEnterFullscreen: () -> Unit,
) {
    val palette = LocalBroadcastPalette.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = palette.surfaceCard,
        border = BorderStroke(1.dp, palette.outlineSubtle),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ChannelLogo(
                logoUrl = channel.logoUrl,
                channelName = channel.name,
                cornerRadius = 10.dp,
                modifier = Modifier.size(width = 60.dp, height = 42.dp),
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "#${String.format("%03d", channel.channelNumber)} • ${CategoryCatalog.labelFor(channel.primaryCategory)} • ${CountryCatalog.labelFor(channel.country)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.testTag("tablet_now_playing_favorite"),
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                    contentDescription = if (isFavorite) {
                        stringResource(R.string.cd_favorite_remove)
                    } else {
                        stringResource(R.string.cd_favorite_add)
                    },
                    tint = if (isFavorite) palette.favorite else palette.textSecondary,
                )
            }

            IconButton(
                onClick = onToggleMute,
                modifier = Modifier.testTag("tablet_now_playing_mute"),
            ) {
                Icon(
                    imageVector = if (isMuted) {
                        Icons.AutoMirrored.Filled.VolumeOff
                    } else {
                        Icons.AutoMirrored.Filled.VolumeUp
                    },
                    contentDescription = if (isMuted) {
                        stringResource(R.string.cd_unmute)
                    } else {
                        stringResource(R.string.cd_mute)
                    },
                    tint = if (isMuted) palette.liveDot else palette.textSecondary,
                )
            }

            IconButton(
                onClick = onToggleTheaterMode,
                modifier = Modifier.testTag("tablet_now_playing_theater"),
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
                        "Sinema moduna geç"
                    },
                    tint = if (isTheaterMode) palette.accent else palette.textSecondary,
                )
            }

            Button(
                onClick = onEnterFullscreen,
                modifier = Modifier.testTag("tablet_now_playing_fullscreen"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.onAccent,
                ),
            ) {
                Icon(
                    imageVector = Icons.Filled.Fullscreen,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = "Tam Ekran")
            }
        }
    }
}

@Composable
private fun TabletFullscreenWithDrawer(
    uiState: IptvUiState,
    playerState: PlayerUiState,
    playerController: IptvPlayerController,
    isDrawerOpen: Boolean,
    onOpenDrawer: () -> Unit,
    onCloseDrawer: () -> Unit,
    onExitFullscreen: () -> Unit,
    onSelectChannel: (Channel) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onZapPrevious: () -> Unit,
    onZapNext: () -> Unit,
) {
    val activeChannel = uiState.currentChannel ?: return
    val palette = LocalBroadcastPalette.current

    Box(modifier = Modifier.fillMaxSize()) {
        TabletPlayerSurfaceBox(
            channel = activeChannel,
            isFavorite = activeChannel.id in uiState.favoriteIds,
            isFullscreen = true,
            playerState = playerState,
            playerController = playerController,
            onToggleFullscreen = onExitFullscreen,
            onToggleFavorite = { onToggleFavorite(activeChannel.id) },
            onZapPrevious = onZapPrevious,
            onZapNext = onZapNext,
            onOpenChannelDrawer = onOpenDrawer,
            modifier = Modifier.fillMaxSize(),
        )

        // Tap-outside scrim when slide-over channel drawer is open
        AnimatedVisibility(
            visible = isDrawerOpen,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onCloseDrawer,
                    ),
            )
        }

        // Slide-over Tablet Channel Picker Drawer in Fullscreen
        AnimatedVisibility(
            visible = isDrawerOpen,
            enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
            exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut(),
            modifier = Modifier.align(Alignment.CenterEnd),
        ) {
            Surface(
                modifier = Modifier
                    .width(360.dp)
                    .fillMaxHeight()
                    .testTag("tablet_fullscreen_channel_drawer"),
                color = palette.surface.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, palette.outline),
                tonalElevation = 10.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .safeDrawingPadding(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Kanallar (${uiState.filteredChannels.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                        )
                        IconButton(
                            onClick = onCloseDrawer,
                            modifier = Modifier.testTag("tablet_fullscreen_drawer_close"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(R.string.close),
                                tint = palette.textSecondary,
                            )
                        }
                    }

                    TabletSearchField(
                        query = uiState.searchQuery,
                        onQueryChange = onSearchQueryChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    )

                    HorizontalDivider(color = palette.outlineSubtle)

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(
                            items = uiState.filteredChannels,
                            key = { it.id },
                        ) { channel ->
                            TabletChannelRow(
                                channel = channel,
                                isSelected = activeChannel.id == channel.id,
                                isFavorite = channel.id in uiState.favoriteIds,
                                showCountry = uiState.selectedCountries.size > 1,
                                onClick = { onSelectChannel(channel) },
                                onToggleFavorite = { onToggleFavorite(channel.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}
