package com.example.ui.tv

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.outlined.StarBorder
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
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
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
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.OutlinedButtonDefaults
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import com.example.R
import com.example.model.CategoryCatalog
import com.example.model.Channel
import com.example.ui.IptvUiState
import com.example.ui.components.ChannelLogo
import com.example.ui.theme.LocalBroadcastPalette

enum class TvFavoritesManagerTab {
    ADD_REMOVE,
    REORDER,
}

/**
 * Dedicated zero-lag Android TV screen for adding, removing, and reordering Favorite channels
 * outside of live video playback. Strictly uses androidx.tv.material3.* components.
 */
@Composable
fun TvFavoritesManagerScreen(
    uiState: IptvUiState,
    initialTab: TvFavoritesManagerTab = TvFavoritesManagerTab.ADD_REMOVE,
    onToggleFavorite: (String) -> Unit,
    onMoveFavoriteChannelStep: (String, Int) -> Unit,
    onClose: () -> Unit,
) {
    val palette = LocalBroadcastPalette.current
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    var grabbedChannelId by remember { mutableStateOf<String?>(null) }

    val backFocusRequester = remember { FocusRequester() }
    val reorderRowFocusRequesters = remember { mutableMapOf<String, FocusRequester>() }

    BackHandler {
        if (grabbedChannelId != null) {
            grabbedChannelId = null
        } else {
            onClose()
        }
    }

    LaunchedEffect(Unit) {
        try {
            backFocusRequester.requestFocus()
        } catch (_: Exception) {
            // Ignore initial focus race
        }
    }

    // Keep D-pad focus locked on the grabbed favorite row while moving up/down
    LaunchedEffect(grabbedChannelId, uiState.favoriteChannels) {
        val activeId = grabbedChannelId ?: return@LaunchedEffect
        val requester = reorderRowFocusRequesters[activeId]
        if (requester != null) {
            try {
                requester.requestFocus()
            } catch (_: Exception) {
                // Ignore
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .padding(horizontal = 48.dp, vertical = 27.dp)
            .testTag("tv_favorites_manager_screen"),
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = {
                        grabbedChannelId = null
                        onClose()
                    },
                    modifier = Modifier
                        .focusRequester(backFocusRequester)
                        .testTag("tv_fav_manager_back_button"),
                    colors = OutlinedButtonDefaults.colors(
                        contentColor = palette.textPrimary,
                        focusedContainerColor = palette.surfaceElevated,
                        focusedContentColor = palette.textPrimary,
                    ),
                    border = OutlinedButtonDefaults.border(
                        border = Border(BorderStroke(1.dp, palette.outline)),
                        focusedBorder = Border(BorderStroke(2.5.dp, palette.accent)),
                    ),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Geri")
                }
                Spacer(modifier = Modifier.width(18.dp))
                Column {
                    Text(
                        text = "Favori Kanalları Yönet",
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.textPrimary,
                    )
                    Text(
                        text = "${uiState.favoriteChannels.size} favori • ${uiState.allChannels.size} toplam kanal",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                    )
                }
            }

            // Tab Switcher Buttons
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        grabbedChannelId = null
                        activeTab = TvFavoritesManagerTab.ADD_REMOVE
                    },
                    modifier = Modifier.testTag("tv_fav_manager_tab_add_remove"),
                    colors = ButtonDefaults.colors(
                        containerColor = if (activeTab == TvFavoritesManagerTab.ADD_REMOVE) {
                            palette.accent
                        } else {
                            palette.surfaceCard
                        },
                        contentColor = if (activeTab == TvFavoritesManagerTab.ADD_REMOVE) {
                            palette.onAccent
                        } else {
                            palette.textPrimary
                        },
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
                    Text(text = "Favori Ekle / Çıkar")
                }

                Button(
                    onClick = {
                        grabbedChannelId = null
                        activeTab = TvFavoritesManagerTab.REORDER
                    },
                    modifier = Modifier.testTag("tv_fav_manager_tab_reorder"),
                    colors = ButtonDefaults.colors(
                        containerColor = if (activeTab == TvFavoritesManagerTab.REORDER) {
                            palette.favorite
                        } else {
                            palette.surfaceCard
                        },
                        contentColor = if (activeTab == TvFavoritesManagerTab.REORDER) {
                            palette.onAccent
                        } else {
                            palette.textPrimary
                        },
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
                    Text(text = "Favorileri Sırala (${uiState.favoriteChannels.size})")
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Concise Remote Instruction Bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = SurfaceDefaults.colors(containerColor = palette.surface),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = if (activeTab == TvFavoritesManagerTab.ADD_REMOVE) {
                        Icons.Filled.Star
                    } else {
                        Icons.Filled.OpenWith
                    },
                    contentDescription = null,
                    tint = if (activeTab == TvFavoritesManagerTab.ADD_REMOVE) palette.accent else palette.favorite,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = when {
                        activeTab == TvFavoritesManagerTab.ADD_REMOVE ->
                            "Herhangi bir kanalın üzerinde OK tuşuna basarak favorilere ekleyebilir veya çıkarabilirsiniz."
                        grabbedChannelId != null ->
                            "Taşınıyor: Kumandada Yukarı (▲) / Aşağı (▼) ile sırayı değiştirin • Sabitlemek için OK'a basın."
                        else ->
                            "Sıralamak istediğiniz kanalda OK tuşuna basıp tutun, ardından Yukarı (▲) / Aşağı (▼) ile taşıyın."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary,
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        when (activeTab) {
            TvFavoritesManagerTab.ADD_REMOVE -> {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("tv_fav_manager_all_list"),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(
                        items = uiState.allChannels,
                        key = { _, ch -> ch.id },
                        contentType = { _, _ -> "tv_fav_toggle_row" },
                    ) { _, channel ->
                        val isFav = channel.id in uiState.favoriteIds
                        TvFavoriteToggleRow(
                            channel = channel,
                            isFavorite = isFav,
                            onClick = { onToggleFavorite(channel.id) },
                        )
                    }
                }
            }

            TvFavoritesManagerTab.REORDER -> {
                if (uiState.favoriteChannels.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Henüz favori kanal yok. Önce 'Favori Ekle / Çıkar' sekmesinden kanal ekleyin.",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textSecondary,
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("tv_fav_manager_reorder_list"),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        itemsIndexed(
                            items = uiState.favoriteChannels,
                            key = { _, ch -> ch.id },
                            contentType = { _, _ -> "tv_fav_reorder_row" },
                        ) { index, channel ->
                            val isGrabbed = grabbedChannelId == channel.id
                            val rowRequester = remember(channel.id) {
                                reorderRowFocusRequesters.getOrPut(channel.id) { FocusRequester() }
                            }
                            TvFavoriteReorderRow(
                                channel = channel,
                                rank = index + 1,
                                isGrabbed = isGrabbed,
                                modifier = Modifier
                                    .focusRequester(rowRequester)
                                    .onPreviewKeyEvent { keyEvent ->
                                        if (!isGrabbed || keyEvent.type != KeyEventType.KeyDown) {
                                            return@onPreviewKeyEvent false
                                        }
                                        when (keyEvent.key) {
                                            Key.DirectionUp, Key.DirectionLeft -> {
                                                onMoveFavoriteChannelStep(channel.id, -1)
                                                true
                                            }
                                            Key.DirectionDown, Key.DirectionRight -> {
                                                onMoveFavoriteChannelStep(channel.id, +1)
                                                true
                                            }
                                            Key.Back, Key.Escape -> {
                                                grabbedChannelId = null
                                                true
                                            }
                                            else -> false
                                        }
                                    },
                                onClick = {
                                    grabbedChannelId = if (isGrabbed) null else channel.id
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TvFavoriteToggleRow(
    channel: Channel,
    isFavorite: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalBroadcastPalette.current
    val shape = remember { RoundedCornerShape(12.dp) }
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .testTag("tv_fav_toggle_${channel.id}"),
        shape = ClickableSurfaceDefaults.shape(shape = shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (isFavorite) palette.accentContainer.copy(alpha = 0.45f) else palette.surfaceCard,
            contentColor = palette.textPrimary,
            focusedContainerColor = palette.surfaceElevated,
            focusedContentColor = palette.textPrimary,
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(
                BorderStroke(
                    width = 1.dp,
                    color = if (isFavorite) palette.favorite.copy(alpha = 0.55f) else palette.outlineSubtle,
                ),
                shape = shape,
            ),
            focusedBorder = Border(BorderStroke(2.5.dp, palette.accent), shape = shape),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.0f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = String.format("%03d", channel.channelNumber),
                style = MaterialTheme.typography.labelMedium,
                color = palette.accentSoft,
                modifier = Modifier.width(38.dp),
            )
            ChannelLogo(
                logoUrl = channel.logoUrl,
                channelName = channel.name,
                cornerRadius = 8.dp,
                modifier = Modifier.size(width = 48.dp, height = 32.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = CategoryCatalog.labelFor(channel.primaryCategory),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = if (isFavorite) "Favoride" else "Ekle",
                style = MaterialTheme.typography.labelMedium,
                color = if (isFavorite) palette.favorite else palette.textMuted,
            )
            Icon(
                imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                contentDescription = if (isFavorite) {
                    stringResource(R.string.cd_favorite_remove)
                } else {
                    stringResource(R.string.cd_favorite_add)
                },
                tint = if (isFavorite) palette.favorite else palette.textSecondary,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun TvFavoriteReorderRow(
    channel: Channel,
    rank: Int,
    isGrabbed: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val palette = LocalBroadcastPalette.current
    val shape = remember { RoundedCornerShape(12.dp) }
    val borderColor = if (isGrabbed) palette.favorite else palette.accent
    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(62.dp)
            .testTag("tv_fav_reorder_${channel.id}"),
        shape = ClickableSurfaceDefaults.shape(shape = shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (isGrabbed) palette.accentContainer else palette.surfaceCard,
            contentColor = palette.textPrimary,
            focusedContainerColor = if (isGrabbed) palette.accentContainer else palette.surfaceElevated,
            focusedContentColor = palette.textPrimary,
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(
                BorderStroke(
                    width = if (isGrabbed) 2.5.dp else 1.dp,
                    color = if (isGrabbed) palette.favorite else palette.outlineSubtle,
                ),
                shape = shape,
            ),
            focusedBorder = Border(BorderStroke(2.5.dp, borderColor), shape = shape),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.0f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (isGrabbed) palette.favorite else palette.accentContainer)
                    .padding(horizontal = 9.dp, vertical = 4.dp),
            ) {
                Text(
                    text = "#$rank",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isGrabbed) palette.onAccent else palette.accentSoft,
                )
            }
            ChannelLogo(
                logoUrl = channel.logoUrl,
                channelName = channel.name,
                cornerRadius = 8.dp,
                modifier = Modifier.size(width = 48.dp, height = 32.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (isGrabbed) {
                        "▲ / ▼ ile taşıyın • OK ile sabitleyin"
                    } else {
                        "Taşımak için OK tuşuna basın"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isGrabbed) palette.favorite else palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (isGrabbed) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(palette.favorite)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "▲ ▼",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.onAccent,
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.Filled.SwapVert,
                    contentDescription = "Sırala",
                    tint = palette.textSecondary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
