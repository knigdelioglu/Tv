package com.example.ui.tv

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Theaters
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.outlined.Category
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import com.example.R
import com.example.model.CategoryCatalog
import com.example.model.CategoryItem
import com.example.model.Channel
import com.example.model.ThemeModePreference
import com.example.model.UiModePreference
import com.example.player.IptvPlayerController
import com.example.ui.IptvUiState
import com.example.ui.components.BroadcastLoadingRing
import com.example.ui.components.ChannelLogo
import com.example.ui.components.LivePulseDot
import com.example.ui.theme.CanliTvTelevisionTheme
import com.example.ui.theme.LocalBroadcastPalette

@Composable
fun TvApp(
    uiState: IptvUiState,
    playerController: IptvPlayerController,
    darkTheme: Boolean,
    onOpenChannel: (Channel) -> Unit,
    onZapNext: () -> Unit,
    onZapPrevious: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onMoveFavoriteChannelStep: (String, Int) -> Unit,
    onSelectCategory: (String) -> Unit,
    onToggleCountry: (String) -> Unit,
    onSelectUiMode: (UiModePreference) -> Unit,
    onSelectThemeMode: (ThemeModePreference) -> Unit,
    onSetPipEnabled: (Boolean) -> Unit,
    onSetBackgroundPlaybackEnabled: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    onCheckRepoUpdates: () -> Unit,
    onOpenSettings: () -> Unit,
    onCloseSettings: () -> Unit,
    onOpenFavoritesManager: () -> Unit,
    onCloseFavoritesManager: () -> Unit,
    onClosePlayer: () -> Unit,
) {
    var favManagerInitialTab by remember { mutableStateOf(TvFavoritesManagerTab.ADD_REMOVE) }

    CanliTvTelevisionTheme(darkTheme = darkTheme) {
        when {
            uiState.isSettingsOpen -> {
                TvSettingsScreen(
                    uiState = uiState,
                    onToggleCountry = onToggleCountry,
                    onSelectUiMode = onSelectUiMode,
                    onSelectThemeMode = onSelectThemeMode,
                    onSetPipEnabled = onSetPipEnabled,
                    onSetBackgroundPlaybackEnabled = onSetBackgroundPlaybackEnabled,
                    onOpenFavoritesManager = {
                        favManagerInitialTab = TvFavoritesManagerTab.ADD_REMOVE
                        onOpenFavoritesManager()
                    },
                    onRefresh = onRefresh,
                    onCheckRepoUpdates = onCheckRepoUpdates,
                    onClose = onCloseSettings,
                )
            }

            uiState.isTvFavoritesManagerOpen -> {
                TvFavoritesManagerScreen(
                    uiState = uiState,
                    initialTab = favManagerInitialTab,
                    onToggleFavorite = onToggleFavorite,
                    onMoveFavoriteChannelStep = onMoveFavoriteChannelStep,
                    onClose = onCloseFavoritesManager,
                )
            }

            uiState.isTvPlayerOpen && uiState.currentChannel != null -> {
                TvFullscreenPlayer(
                    channel = uiState.currentChannel,
                    favoriteChannels = uiState.favoriteChannels,
                    allChannels = uiState.allChannels,
                    favoriteIds = uiState.favoriteIds,
                    playerController = playerController,
                    onSelectChannel = onOpenChannel,
                    onZapNext = onZapNext,
                    onZapPrevious = onZapPrevious,
                    onExitPlayer = onClosePlayer,
                )
            }

            else -> {
                TvBrowseScreen(
                    uiState = uiState,
                    onOpenChannel = onOpenChannel,
                    onSelectCategory = onSelectCategory,
                    onRefresh = onRefresh,
                    onOpenSettings = onOpenSettings,
                    onOpenFavoritesManager = { tab ->
                        favManagerInitialTab = tab
                        onOpenFavoritesManager()
                    },
                )
            }
        }
    }
}

@Composable
private fun TvBrowseScreen(
    uiState: IptvUiState,
    onOpenChannel: (Channel) -> Unit,
    onSelectCategory: (String) -> Unit,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenFavoritesManager: (TvFavoritesManagerTab) -> Unit,
) {
    val palette = LocalBroadcastPalette.current
    val firstCategoryFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        try {
            firstCategoryFocusRequester.requestFocus()
        } catch (_: Exception) {
            // Focus may already be held by a child
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            // Android TV overscan-safe padding (5% horizontal & vertical)
            .padding(horizontal = 48.dp, vertical = 27.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            // Left D-pad Navigation Rail
            TvSidebarRail(
                uiState = uiState,
                firstFocusRequester = firstCategoryFocusRequester,
                onSelectCategory = onSelectCategory,
                onOpenFavoritesManager = { onOpenFavoritesManager(TvFavoritesManagerTab.ADD_REMOVE) },
                onRefresh = onRefresh,
                onOpenSettings = onOpenSettings,
                modifier = Modifier
                    .width(248.dp)
                    .fillMaxHeight(),
            )

            // Main Channel Grid Area
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            ) {
                TvBrowseHeader(
                    uiState = uiState,
                    onOpenReorderFavorites = { onOpenFavoritesManager(TvFavoritesManagerTab.REORDER) },
                    onResumeChannel = onOpenChannel,
                )

                Spacer(modifier = Modifier.height(14.dp))

                when {
                    uiState.isLoadingChannels -> {
                        TvCenterStatusBox {
                            BroadcastLoadingRing(modifier = Modifier.size(48.dp))
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = stringResource(R.string.channels_loading),
                                style = MaterialTheme.typography.titleLarge,
                                color = palette.textPrimary,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "iptv-org üzerinden seçili ülkelerin canlı yayınları hazırlanıyor…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary,
                            )
                        }
                    }

                    uiState.loadError != null && uiState.allChannels.isEmpty() -> {
                        TvCenterStatusBox {
                            Text(
                                text = uiState.loadError,
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            Button(
                                onClick = onRefresh,
                                modifier = Modifier.testTag("tv_retry_load_button"),
                                colors = ButtonDefaults.colors(
                                    containerColor = palette.accent,
                                    contentColor = palette.onAccent,
                                    focusedContainerColor = palette.accentSoft,
                                    focusedContentColor = palette.onAccent,
                                ),
                            ) {
                                Text(text = stringResource(R.string.retry))
                            }
                        }
                    }

                    uiState.filteredChannels.isEmpty() -> {
                        TvCenterStatusBox {
                            val message = if (uiState.selectedCategoryKey == CategoryCatalog.KEY_FAVORITES) {
                                stringResource(R.string.favorites_empty)
                            } else {
                                stringResource(R.string.channels_empty)
                            }
                            Text(
                                text = message,
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textSecondary,
                            )
                            if (uiState.selectedCategoryKey == CategoryCatalog.KEY_FAVORITES) {
                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    onClick = { onOpenFavoritesManager(TvFavoritesManagerTab.ADD_REMOVE) },
                                    modifier = Modifier.testTag("tv_empty_favorites_manage_button"),
                                    colors = ButtonDefaults.colors(
                                        containerColor = palette.accent,
                                        contentColor = palette.onAccent,
                                        focusedContainerColor = palette.accentSoft,
                                        focusedContentColor = palette.onAccent,
                                    ),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Star,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(text = "Favori Kanal Ekle")
                                }
                            }
                        }
                    }

                    else -> {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 210.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("tv_channel_grid"),
                            contentPadding = PaddingValues(
                                start = 4.dp,
                                end = 4.dp,
                                top = 4.dp,
                                bottom = 24.dp,
                            ),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            items(
                                items = uiState.filteredChannels,
                                key = { it.id },
                                contentType = { "tv_channel_card" },
                            ) { channel ->
                                TvChannelCard(
                                    channel = channel,
                                    isFavorite = channel.id in uiState.favoriteIds,
                                    isCurrent = uiState.currentChannel?.id == channel.id,
                                    showCountryBadge = uiState.selectedCountries.size > 1,
                                    onClick = { onOpenChannel(channel) },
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
private fun TvSidebarRail(
    uiState: IptvUiState,
    firstFocusRequester: FocusRequester,
    onSelectCategory: (String) -> Unit,
    onOpenFavoritesManager: () -> Unit,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalBroadcastPalette.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = SurfaceDefaults.colors(containerColor = palette.surface),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
        ) {
            // App Brand Header (static dot -> zero idle frame ticks)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.accentContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.LiveTv,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(20.dp),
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
                        LivePulseDot(modifier = Modifier.size(8.dp), animated = false)
                    }
                    Text(
                        text = uiState.selectedCountries.sorted().joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accentSoft,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(palette.outlineSubtle),
            )
            Spacer(modifier = Modifier.height(8.dp))

            // Scrollable Category List
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("tv_category_list"),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
            ) {
                items(
                    items = uiState.categories,
                    key = { it.key },
                    contentType = { "tv_category" },
                ) { category ->
                    val isSelected = category.key == uiState.selectedCategoryKey
                    val itemModifier = if (isSelected) {
                        Modifier
                            .focusRequester(firstFocusRequester)
                            .testTag("tv_category_${category.key}")
                    } else {
                        Modifier.testTag("tv_category_${category.key}")
                    }
                    TvRailNavItem(
                        label = category.labelTr,
                        count = category.count,
                        icon = tvIconForCategory(category),
                        isSelected = isSelected,
                        accentTint = if (category.key == CategoryCatalog.KEY_FAVORITES) {
                            palette.favorite
                        } else {
                            palette.accent
                        },
                        onClick = { onSelectCategory(category.key) },
                        modifier = itemModifier,
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(palette.outlineSubtle),
            )
            Spacer(modifier = Modifier.height(8.dp))

            // Bottom Utility Actions: Manage Favorites, Refresh, Settings
            TvRailNavItem(
                label = "Favorileri Yönet",
                count = uiState.favoriteChannels.size,
                icon = Icons.Filled.Edit,
                isSelected = false,
                accentTint = palette.favorite,
                onClick = onOpenFavoritesManager,
                modifier = Modifier.testTag("tv_manage_favorites_button"),
            )
            Spacer(modifier = Modifier.height(4.dp))
            TvRailNavItem(
                label = if (uiState.isRefreshing) "Yenileniyor…" else "Listeyi Yenile",
                count = null,
                icon = Icons.Filled.Refresh,
                isSelected = false,
                accentTint = palette.accent,
                onClick = onRefresh,
                modifier = Modifier.testTag("tv_refresh_button"),
            )
            Spacer(modifier = Modifier.height(4.dp))
            TvRailNavItem(
                label = "Ülkeler ve Ayarlar",
                count = uiState.selectedCountries.size,
                icon = Icons.Filled.Settings,
                isSelected = false,
                accentTint = palette.accent,
                onClick = onOpenSettings,
                modifier = Modifier.testTag("tv_settings_button"),
            )
        }
    }
}

@Composable
private fun TvRailNavItem(
    label: String,
    count: Int?,
    icon: ImageVector,
    isSelected: Boolean,
    accentTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalBroadcastPalette.current
    val shape = remember { RoundedCornerShape(10.dp) }
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = ClickableSurfaceDefaults.shape(shape = shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (isSelected) palette.accentContainer.copy(alpha = 0.78f) else Color.Transparent,
            contentColor = if (isSelected) palette.textPrimary else palette.textSecondary,
            focusedContainerColor = palette.surfaceElevated,
            focusedContentColor = palette.textPrimary,
            pressedContainerColor = palette.accentContainer,
            pressedContentColor = palette.textPrimary,
        ),
        border = ClickableSurfaceDefaults.border(
            border = if (isSelected) {
                Border(BorderStroke(1.dp, palette.accent.copy(alpha = 0.5f)), shape = shape)
            } else {
                Border.None
            },
            focusedBorder = Border(
                BorderStroke(2.dp, palette.accent),
                shape = shape,
            ),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.0f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) accentTint else palette.textSecondary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (count != null) {
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) palette.accentSoft else palette.textMuted,
                )
            }
        }
    }
}

@Composable
private fun TvBrowseHeader(
    uiState: IptvUiState,
    onOpenReorderFavorites: () -> Unit,
    onResumeChannel: (Channel) -> Unit,
) {
    val palette = LocalBroadcastPalette.current
    val activeCategory = uiState.categories.firstOrNull {
        it.key == uiState.selectedCategoryKey
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = activeCategory?.labelTr ?: stringResource(R.string.category_all),
                style = MaterialTheme.typography.headlineLarge,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(3.dp))
            val subtitle = if (uiState.isRefreshing) {
                stringResource(R.string.channels_updating)
            } else {
                "${uiState.filteredChannels.size} canlı kanal hazır"
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (uiState.selectedCategoryKey == CategoryCatalog.KEY_FAVORITES &&
                uiState.favoriteChannels.size > 1
            ) {
                Button(
                    onClick = onOpenReorderFavorites,
                    modifier = Modifier.testTag("tv_reorder_favorites_button"),
                    colors = ButtonDefaults.colors(
                        containerColor = palette.surfaceCard,
                        contentColor = palette.textPrimary,
                        focusedContainerColor = palette.favorite,
                        focusedContentColor = palette.onAccent,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Filled.SwapVert,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Favorileri Sırala")
                }
            }

            val resumeChannel = uiState.currentChannel
            if (resumeChannel != null && !uiState.isLoadingChannels) {
                val pillShape = remember { RoundedCornerShape(12.dp) }
                Surface(
                    onClick = { onResumeChannel(resumeChannel) },
                    modifier = Modifier.testTag("tv_resume_channel_button"),
                    shape = ClickableSurfaceDefaults.shape(shape = pillShape),
                    colors = ClickableSurfaceDefaults.colors(
                        containerColor = palette.surfaceCard,
                        contentColor = palette.textPrimary,
                        focusedContainerColor = palette.accentContainer,
                        focusedContentColor = palette.textPrimary,
                    ),
                    border = ClickableSurfaceDefaults.border(
                        border = Border(BorderStroke(1.dp, palette.outline), shape = pillShape),
                        focusedBorder = Border(BorderStroke(2.5.dp, palette.accent), shape = pillShape),
                    ),
                    scale = ClickableSurfaceDefaults.scale(focusedScale = 1.0f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "CANLI İZLE",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accentSoft,
                            )
                            Text(
                                text = resumeChannel.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TvChannelCard(
    channel: Channel,
    isFavorite: Boolean,
    isCurrent: Boolean,
    showCountryBadge: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalBroadcastPalette.current
    val cardShape = remember { RoundedCornerShape(14.dp) }
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(144.dp)
            .testTag("tv_channel_card_${channel.id}"),
        shape = ClickableSurfaceDefaults.shape(shape = cardShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = palette.surfaceCard,
            contentColor = palette.textPrimary,
            focusedContainerColor = palette.surfaceElevated,
            focusedContentColor = palette.textPrimary,
            pressedContainerColor = palette.accentContainer,
            pressedContentColor = palette.textPrimary,
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(
                BorderStroke(
                    width = if (isCurrent) 1.5.dp else 1.dp,
                    color = if (isCurrent) palette.accent.copy(alpha = 0.6f) else palette.outlineSubtle,
                ),
                shape = cardShape,
            ),
            focusedBorder = Border(
                BorderStroke(2.5.dp, palette.accent),
                shape = cardShape,
            ),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.0f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = String.format("%03d", channel.channelNumber),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.accentSoft,
                    )
                    if (showCountryBadge) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(palette.surface)
                                .padding(horizontal = 5.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = channel.country,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary,
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (isCurrent) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(palette.accent),
                        )
                    }
                    if (isFavorite) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = stringResource(R.string.category_favorites),
                            tint = palette.favorite,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }

            ChannelLogo(
                logoUrl = channel.logoUrl,
                channelName = channel.name,
                cornerRadius = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            )

            Column {
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = CategoryCatalog.labelFor(channel.primaryCategory),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun TvCenterStatusBox(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            content()
        }
    }
}

private fun tvIconForCategory(category: CategoryItem): ImageVector {
    return when (category.key) {
        CategoryCatalog.KEY_ALL -> Icons.Filled.Tv
        CategoryCatalog.KEY_FAVORITES -> Icons.Filled.Star
        "news" -> Icons.Filled.Newspaper
        "sports" -> Icons.Filled.SportsSoccer
        "documentary", "science", "education" -> Icons.Filled.Public
        "music" -> Icons.Filled.MusicNote
        "movies", "series" -> Icons.Filled.Movie
        "entertainment", "comedy", "kids", "animation" -> Icons.Filled.Theaters
        else -> Icons.Outlined.Category
    }
}
