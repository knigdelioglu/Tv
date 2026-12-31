package com.example.ui.phone

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.RepoUpdateStatus
import com.example.model.ActiveMediaKind
import com.example.model.CategoryCatalog
import com.example.model.CategoryItem
import com.example.model.Channel
import com.example.model.RadioCategoryCatalog
import com.example.model.RadioStation
import com.example.model.ThemeModePreference
import com.example.model.UiModePreference
import com.example.player.IptvPlayerController
import com.example.player.PlayerUiState
import com.example.ui.IptvUiState
import com.example.ui.components.LivePulseDot
import com.example.ui.components.dragReorderHandle
import com.example.ui.components.dragReorderItem
import com.example.ui.components.rememberDragReorderController
import com.example.ui.tablet.TabletCategoryChipRow
import com.example.ui.tablet.TabletChannelRow
import com.example.ui.tablet.TabletPlayerSurfaceBox
import com.example.ui.tablet.TabletSearchField
import com.example.ui.tablet.TabletSettingsDialog
import com.example.ui.tablet.TabletStatusPlaceholder
import com.example.ui.theme.CanliTvTabletTheme
import com.example.ui.theme.LocalBroadcastPalette

private enum class PhoneTab {
    TV,
    RADIO,
    RELIGIOUS_RADIO,
}

@Composable
fun PhoneApp(
    uiState: IptvUiState,
    playerState: PlayerUiState,
    playerController: IptvPlayerController,
    darkTheme: Boolean,
    onSelectChannel: (Channel) -> Unit,
    onZapNextChannel: () -> Unit,
    onZapPreviousChannel: () -> Unit,
    onToggleChannelFavorite: (String) -> Unit,
    onReorderFavoriteChannel: (String, String) -> Unit,
    onSelectChannelCategory: (String) -> Unit,
    onChannelSearchChange: (String) -> Unit,
    onSelectRadioStation: (RadioStation) -> Unit,
    onZapNextRadio: (Boolean) -> Unit,
    onZapPreviousRadio: (Boolean) -> Unit,
    onToggleRadioFavorite: (String) -> Unit,
    onReorderFavoriteRadio: (String, String) -> Unit,
    onSelectGeneralRadioCategory: (String) -> Unit,
    onGeneralRadioSearchChange: (String) -> Unit,
    onSelectReligiousRadioCategory: (String) -> Unit,
    onReligiousRadioSearchChange: (String) -> Unit,
    onRefreshChannels: () -> Unit,
    onRefreshRadios: () -> Unit,
    onToggleCountry: (String) -> Unit,
    onSelectUiMode: (UiModePreference) -> Unit,
    onSelectThemeMode: (ThemeModePreference) -> Unit,
    onSetPipEnabled: (Boolean) -> Unit,
    onSetBackgroundPlaybackEnabled: (Boolean) -> Unit,
    onCheckRepoUpdates: () -> Unit,
    onOpenSettings: () -> Unit,
    onCloseSettings: () -> Unit,
    onSetFullscreen: (Boolean) -> Unit,
) {
    var activeTab by rememberSaveable { mutableStateOf(PhoneTab.TV) }

    CanliTvTabletTheme(darkTheme = darkTheme) {
        val palette = LocalBroadcastPalette.current

        if (uiState.isTabletFullscreen &&
            uiState.activeMediaKind == ActiveMediaKind.TV &&
            uiState.currentChannel != null
        ) {
            BackHandler {
                onSetFullscreen(false)
            }
            TabletPlayerSurfaceBox(
                channel = uiState.currentChannel,
                isFavorite = uiState.currentChannel.id in uiState.favoriteIds,
                isFullscreen = true,
                playerState = playerState,
                playerController = playerController,
                onToggleFullscreen = { onSetFullscreen(false) },
                onToggleFavorite = { onToggleChannelFavorite(uiState.currentChannel.id) },
                onZapPrevious = onZapPreviousChannel,
                onZapNext = onZapNextChannel,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            if (activeTab != PhoneTab.TV) {
                BackHandler {
                    activeTab = PhoneTab.TV
                }
            }

            val hasRepoUpdate = uiState.repoUpdateStatus is RepoUpdateStatus.UpdateAvailable
            val isRefreshingCurrent = when (activeTab) {
                PhoneTab.TV -> uiState.isRefreshing
                PhoneTab.RADIO, PhoneTab.RELIGIOUS_RADIO -> uiState.isRefreshingRadios
            }

            Scaffold(
                containerColor = palette.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    Column {
                        // Show cross-tab mini bar if Radio is playing while user is on TV tab
                        if (activeTab == PhoneTab.TV &&
                            uiState.activeMediaKind == ActiveMediaKind.RADIO &&
                            uiState.currentRadioStation != null
                        ) {
                            val activeRadio = uiState.currentRadioStation
                            PhoneCrossTabMiniBar(
                                title = activeRadio.name,
                                subtitle = if (activeRadio.isReligious) {
                                    "Dini Radyo • ${activeRadio.genreLabelTr}"
                                } else {
                                    "Türk Radyo • ${activeRadio.genreLabelTr}"
                                },
                                isPlaying = playerState.isPlaying,
                                isReligious = activeRadio.isReligious,
                                onOpenTab = {
                                    activeTab = if (activeRadio.isReligious) {
                                        PhoneTab.RELIGIOUS_RADIO
                                    } else {
                                        PhoneTab.RADIO
                                    }
                                },
                                onTogglePlayPause = { playerController.togglePlayPause() },
                            )
                        }

                        HorizontalDivider(color = palette.outlineSubtle)
                        NavigationBar(
                            containerColor = palette.surface,
                            tonalElevation = 0.dp,
                            modifier = Modifier.testTag("phone_bottom_nav"),
                        ) {
                            NavigationBarItem(
                                selected = activeTab == PhoneTab.TV,
                                onClick = { activeTab = PhoneTab.TV },
                                modifier = Modifier.testTag("phone_tab_tv"),
                                icon = {
                                    Icon(
                                        imageVector = Icons.Filled.LiveTv,
                                        contentDescription = stringResource(R.string.phone_tab_tv),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(R.string.phone_tab_tv),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = palette.accent,
                                    selectedTextColor = palette.accent,
                                    indicatorColor = palette.accentContainer,
                                    unselectedIconColor = palette.textSecondary,
                                    unselectedTextColor = palette.textSecondary,
                                ),
                            )

                            NavigationBarItem(
                                selected = activeTab == PhoneTab.RADIO,
                                onClick = { activeTab = PhoneTab.RADIO },
                                modifier = Modifier.testTag("phone_tab_radio"),
                                icon = {
                                    Icon(
                                        imageVector = Icons.Filled.Radio,
                                        contentDescription = stringResource(R.string.phone_tab_radio),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(R.string.phone_tab_radio),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = palette.accent,
                                    selectedTextColor = palette.accent,
                                    indicatorColor = palette.accentContainer,
                                    unselectedIconColor = palette.textSecondary,
                                    unselectedTextColor = palette.textSecondary,
                                ),
                            )

                            NavigationBarItem(
                                selected = activeTab == PhoneTab.RELIGIOUS_RADIO,
                                onClick = { activeTab = PhoneTab.RELIGIOUS_RADIO },
                                modifier = Modifier.testTag("phone_tab_religious_radio"),
                                icon = {
                                    Icon(
                                        imageVector = Icons.Filled.Mosque,
                                        contentDescription = stringResource(R.string.phone_tab_religious_radio),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(R.string.phone_tab_religious_radio),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = palette.success,
                                    selectedTextColor = palette.success,
                                    indicatorColor = palette.success.copy(alpha = if (palette.isDark) 0.22f else 0.16f),
                                    unselectedIconColor = palette.textSecondary,
                                    unselectedTextColor = palette.textSecondary,
                                ),
                            )
                        }
                    }
                },
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    // Compact Mobile Top Bar
                    PhoneTopBar(
                        activeTab = activeTab,
                        uiState = uiState,
                        hasRepoUpdate = hasRepoUpdate,
                        isRefreshing = isRefreshingCurrent,
                        onRefresh = {
                            if (activeTab == PhoneTab.TV) onRefreshChannels() else onRefreshRadios()
                        },
                        onOpenSettings = onOpenSettings,
                    )

                    if (isRefreshingCurrent) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = if (activeTab == PhoneTab.RELIGIOUS_RADIO) palette.success else palette.accent,
                            trackColor = palette.surfaceCard,
                        )
                    }

                    when (activeTab) {
                        PhoneTab.TV -> {
                            PhoneTvTabContent(
                                uiState = uiState,
                                playerState = playerState,
                                playerController = playerController,
                                onSelectChannel = onSelectChannel,
                                onZapPrevious = onZapPreviousChannel,
                                onZapNext = onZapNextChannel,
                                onToggleFavorite = onToggleChannelFavorite,
                                onReorderFavorite = onReorderFavoriteChannel,
                                onSelectCategory = onSelectChannelCategory,
                                onSearchQueryChange = onChannelSearchChange,
                                onRefresh = onRefreshChannels,
                                onEnterFullscreen = {
                                    if (uiState.currentChannel != null) {
                                        onSelectChannel(uiState.currentChannel)
                                        onSetFullscreen(true)
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }

                        PhoneTab.RADIO -> {
                            val activeStation = uiState.currentRadioStation?.takeIf { !it.isReligious }
                                ?: uiState.generalRadioStations.firstOrNull()
                            PhoneRadioTabContent(
                                isReligiousSection = false,
                                stations = uiState.filteredGeneralRadios,
                                totalCount = uiState.generalRadioStations.size,
                                categories = uiState.generalRadioCategories,
                                selectedCategoryKey = uiState.selectedGeneralRadioCategory,
                                searchQuery = uiState.generalRadioSearchQuery,
                                activeStation = activeStation,
                                favoriteIds = uiState.favoriteRadioIds,
                                isLoading = uiState.isLoadingRadios,
                                errorMessage = uiState.radioLoadError,
                                playerState = playerState,
                                playerController = playerController,
                                onSelectStation = onSelectRadioStation,
                                onZapPrevious = { onZapPreviousRadio(false) },
                                onZapNext = { onZapNextRadio(false) },
                                onToggleFavorite = onToggleRadioFavorite,
                                onReorderFavorite = onReorderFavoriteRadio,
                                onSelectCategory = onSelectGeneralRadioCategory,
                                onSearchQueryChange = onGeneralRadioSearchChange,
                                onRetryLoad = onRefreshRadios,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        PhoneTab.RELIGIOUS_RADIO -> {
                            val activeStation = uiState.currentRadioStation?.takeIf { it.isReligious }
                                ?: uiState.religiousRadioStations.firstOrNull()
                            PhoneRadioTabContent(
                                isReligiousSection = true,
                                stations = uiState.filteredReligiousRadios,
                                totalCount = uiState.religiousRadioStations.size,
                                categories = uiState.religiousRadioCategories,
                                selectedCategoryKey = uiState.selectedReligiousRadioCategory,
                                searchQuery = uiState.religiousRadioSearchQuery,
                                activeStation = activeStation,
                                favoriteIds = uiState.favoriteRadioIds,
                                isLoading = uiState.isLoadingRadios,
                                errorMessage = uiState.radioLoadError,
                                playerState = playerState,
                                playerController = playerController,
                                onSelectStation = onSelectRadioStation,
                                onZapPrevious = { onZapPreviousRadio(true) },
                                onZapNext = { onZapNextRadio(true) },
                                onToggleFavorite = onToggleRadioFavorite,
                                onReorderFavorite = onReorderFavoriteRadio,
                                onSelectCategory = onSelectReligiousRadioCategory,
                                onSearchQueryChange = onReligiousRadioSearchChange,
                                onRetryLoad = onRefreshRadios,
                                modifier = Modifier.weight(1f),
                            )
                        }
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
                onRefresh = onRefreshChannels,
                onCheckRepoUpdates = onCheckRepoUpdates,
                onDismiss = onCloseSettings,
            )
        }
    }
}

@Composable
private fun PhoneTopBar(
    activeTab: PhoneTab,
    uiState: IptvUiState,
    hasRepoUpdate: Boolean,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val palette = LocalBroadcastPalette.current
    val sectionAccent = if (activeTab == PhoneTab.RELIGIOUS_RADIO) palette.success else palette.accent
    val sectionSubtitle = when (activeTab) {
        PhoneTab.TV -> "${uiState.selectedCountries.sorted().joinToString(", ")} • ${uiState.filteredChannels.size} kanal"
        PhoneTab.RADIO -> "Türkiye • ${uiState.filteredGeneralRadios.size} radyo"
        PhoneTab.RELIGIOUS_RADIO -> "Türkiye • ${uiState.filteredReligiousRadios.size} dini radyo"
    }
    val sectionTitle = when (activeTab) {
        PhoneTab.TV -> stringResource(R.string.app_name)
        PhoneTab.RADIO -> "Türk Radyo"
        PhoneTab.RELIGIOUS_RADIO -> "Dini Radyo"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surface)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(sectionAccent.copy(alpha = if (palette.isDark) 0.22f else 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            when (activeTab) {
                PhoneTab.TV -> Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleSmall,
                    color = sectionAccent,
                )
                PhoneTab.RADIO -> Icon(
                    imageVector = Icons.Filled.Radio,
                    contentDescription = null,
                    tint = sectionAccent,
                    modifier = Modifier.size(20.dp),
                )
                PhoneTab.RELIGIOUS_RADIO -> Icon(
                    imageVector = Icons.Filled.Mosque,
                    contentDescription = null,
                    tint = sectionAccent,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = sectionTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary,
                )
                Spacer(modifier = Modifier.width(7.dp))
                LivePulseDot(modifier = Modifier.size(7.dp))
            }
            Text(
                text = sectionSubtitle,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        IconButton(
            onClick = onRefresh,
            enabled = !isRefreshing,
            modifier = Modifier.testTag("phone_refresh_button"),
        ) {
            Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = stringResource(R.string.cd_refresh),
                tint = palette.textSecondary,
            )
        }

        IconButton(
            onClick = onOpenSettings,
            modifier = Modifier.testTag("phone_settings_button"),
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
                    tint = sectionAccent,
                )
            }
        }
    }
}

@Composable
private fun PhoneTvTabContent(
    uiState: IptvUiState,
    playerState: PlayerUiState,
    playerController: IptvPlayerController,
    onSelectChannel: (Channel) -> Unit,
    onZapPrevious: () -> Unit,
    onZapNext: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onReorderFavorite: (String, String) -> Unit,
    onSelectCategory: (String) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onEnterFullscreen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalBroadcastPalette.current
    val isTvActive = uiState.activeMediaKind == ActiveMediaKind.TV
    val canDragReorder = uiState.selectedCategoryKey == CategoryCatalog.KEY_FAVORITES &&
        uiState.searchQuery.isBlank() &&
        uiState.filteredChannels.size > 1
    val listState = rememberLazyListState()
    val dragController = rememberDragReorderController(
        listState = listState,
        onMove = onReorderFavorite,
    )

    Column(modifier = modifier.fillMaxWidth()) {
        // Sticky 16:9 Live Video Player
        TabletPlayerSurfaceBox(
            channel = uiState.currentChannel,
            isFavorite = uiState.currentChannel?.id in uiState.favoriteIds,
            isFullscreen = false,
            playerState = if (isTvActive) playerState else PlayerUiState(),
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
            if (canDragReorder) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.DragHandle,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Sıralamak için tutamacı yukarı veya aşağı sürükleyin",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(6.dp))
            }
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
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("phone_tv_channel_list"),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(
                        items = uiState.filteredChannels,
                        key = { it.id },
                    ) { channel ->
                        TabletChannelRow(
                            channel = channel,
                            isSelected = isTvActive && uiState.currentChannel?.id == channel.id,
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

@Composable
private fun PhoneRadioTabContent(
    isReligiousSection: Boolean,
    stations: List<RadioStation>,
    totalCount: Int,
    categories: List<CategoryItem>,
    selectedCategoryKey: String,
    searchQuery: String,
    activeStation: RadioStation?,
    favoriteIds: Set<String>,
    isLoading: Boolean,
    errorMessage: String?,
    playerState: PlayerUiState,
    playerController: IptvPlayerController,
    onSelectStation: (RadioStation) -> Unit,
    onZapPrevious: () -> Unit,
    onZapNext: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onReorderFavorite: (String, String) -> Unit,
    onSelectCategory: (String) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onRetryLoad: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalBroadcastPalette.current
    val accentColor = if (isReligiousSection) palette.success else palette.accent
    val accentContainer = if (isReligiousSection) {
        palette.success.copy(alpha = if (palette.isDark) 0.22f else 0.14f)
    } else {
        palette.accentContainer
    }
    val canDragReorder = selectedCategoryKey == RadioCategoryCatalog.KEY_FAVORITES &&
        searchQuery.isBlank() &&
        stations.size > 1
    val listState = rememberLazyListState()
    val dragController = rememberDragReorderController(
        listState = listState,
        onMove = onReorderFavorite,
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.background),
    ) {
        // Now Playing Audio Deck
        PhoneRadioNowPlayingCard(
            station = activeStation,
            isReligiousSection = isReligiousSection,
            isFavorite = activeStation?.id in favoriteIds,
            playerState = playerState,
            onTogglePlayPause = {
                if (activeStation != null) {
                    val isCurrentlyLoaded = playerState.activeMediaKind == ActiveMediaKind.RADIO &&
                        playerState.activeChannelId == activeStation.id
                    if (isCurrentlyLoaded) {
                        playerController.togglePlayPause()
                    } else {
                        onSelectStation(activeStation)
                    }
                }
            },
            onPrevious = onZapPrevious,
            onNext = onZapNext,
            onToggleMute = { playerController.toggleMute() },
            onToggleFavorite = {
                activeStation?.let { onToggleFavorite(it.id) }
            },
            onRetry = { playerController.retry() },
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        )

        // Search input
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .testTag(if (isReligiousSection) "phone_religious_search" else "phone_radio_search"),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            placeholder = {
                Text(
                    text = stringResource(
                        if (isReligiousSection) R.string.religious_radio_search_placeholder
                        else R.string.radio_search_placeholder
                    ),
                    color = palette.textMuted,
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = palette.textSecondary,
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_clear_search),
                            tint = palette.textSecondary,
                        )
                    }
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = palette.surfaceCard,
                unfocusedContainerColor = palette.surfaceCard,
                focusedBorderColor = accentColor,
                unfocusedBorderColor = palette.outlineSubtle,
                focusedTextColor = palette.textPrimary,
                unfocusedTextColor = palette.textPrimary,
                cursorColor = accentColor,
            ),
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Category Filter Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(categories, key = { it.key }) { cat ->
                val selected = cat.key == selectedCategoryKey
                FilterChip(
                    selected = selected,
                    onClick = { onSelectCategory(cat.key) },
                    modifier = Modifier.testTag(
                        "${if (isReligiousSection) "rel" else "gen"}_radio_cat_${cat.key}"
                    ),
                    label = {
                        Text(
                            text = "${cat.labelTr} (${cat.count})",
                            style = MaterialTheme.typography.labelMedium,
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = palette.surfaceCard,
                        labelColor = palette.textSecondary,
                        selectedContainerColor = accentContainer,
                        selectedLabelColor = if (isReligiousSection) accentColor else palette.accentSoft,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = palette.outlineSubtle,
                        selectedBorderColor = accentColor,
                    ),
                )
            }
        }

        if (canDragReorder) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.DragHandle,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "Sıralamak için tutamacı yukarı veya aşağı sürükleyin",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                )
            }
        } else {
            Spacer(modifier = Modifier.height(6.dp))
        }
        HorizontalDivider(color = palette.outlineSubtle)

        if (isLoading || (errorMessage != null && totalCount == 0) || stations.isEmpty()) {
            val emptyText = if (selectedCategoryKey == RadioCategoryCatalog.KEY_FAVORITES) {
                stringResource(R.string.radio_favorites_empty)
            } else {
                stringResource(R.string.radio_empty)
            }
            PhoneRadioStatusPlaceholder(
                isLoading = isLoading,
                errorMessage = if (totalCount == 0) errorMessage else null,
                emptyMessage = emptyText,
                onRetry = onRetryLoad,
                modifier = Modifier.weight(1f),
            )
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag(if (isReligiousSection) "phone_religious_radio_list" else "phone_general_radio_list"),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(
                    items = stations,
                    key = { it.id },
                ) { station ->
                    val isCurrentActive = playerState.activeMediaKind == ActiveMediaKind.RADIO &&
                        playerState.activeChannelId == station.id
                    PhoneRadioStationRow(
                        station = station,
                        isSelected = isCurrentActive,
                        isPlaying = isCurrentActive && playerState.isPlaying,
                        isFavorite = station.id in favoriteIds,
                        isReligiousSection = isReligiousSection,
                        onClick = { onSelectStation(station) },
                        onToggleFavorite = { onToggleFavorite(station.id) },
                        modifier = if (canDragReorder) {
                            Modifier.dragReorderItem(dragController, station.id)
                        } else {
                            Modifier
                        },
                        dragHandleModifier = if (canDragReorder) {
                            Modifier.dragReorderHandle(dragController, station.id)
                        } else {
                            null
                        },
                        isDragging = canDragReorder && dragController.isDragging(station.id),
                    )
                }
            }
        }
    }
}
