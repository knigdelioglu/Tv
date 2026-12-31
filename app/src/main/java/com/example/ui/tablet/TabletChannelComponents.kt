package com.example.ui.tablet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CategoryCatalog
import com.example.model.CategoryItem
import com.example.model.Channel
import com.example.ui.components.BroadcastLoadingRing
import com.example.ui.components.ChannelLogo
import com.example.ui.components.LivePulseDot
import com.example.ui.theme.LocalBroadcastPalette

@Composable
fun TabletSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalBroadcastPalette.current

    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.testTag("tablet_search_input"),
        placeholder = {
            Text(
                text = stringResource(R.string.search_placeholder),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = stringResource(R.string.cd_search),
                tint = palette.textSecondary,
            )
        },
        trailingIcon = if (query.isNotEmpty()) {
            {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.testTag("tablet_search_clear_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.cd_clear_search),
                        tint = palette.textSecondary,
                    )
                }
            }
        } else {
            null
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = palette.surfaceCard,
            unfocusedContainerColor = palette.surfaceCard,
            focusedBorderColor = palette.accent,
            unfocusedBorderColor = palette.outlineSubtle,
            focusedTextColor = palette.textPrimary,
            unfocusedTextColor = palette.textPrimary,
            cursorColor = palette.accent,
        ),
    )
}

@Composable
fun TabletCategoryChipRow(
    categories: List<CategoryItem>,
    selectedCategoryKey: String,
    onSelectCategory: (String) -> Unit,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp),
    modifier: Modifier = Modifier,
) {
    val palette = LocalBroadcastPalette.current

    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .testTag("tablet_category_tabs"),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(
            items = categories,
            key = { it.key },
        ) { category ->
            val isSelected = category.key == selectedCategoryKey
            val isFavTab = category.key == CategoryCatalog.KEY_FAVORITES
            FilterChip(
                selected = isSelected,
                onClick = { onSelectCategory(category.key) },
                modifier = Modifier.testTag("tablet_category_${category.key}"),
                label = {
                    Text(
                        text = "${category.labelTr} (${category.count})",
                        style = MaterialTheme.typography.labelLarge,
                    )
                },
                leadingIcon = if (isFavTab) {
                    {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = palette.favorite,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                } else {
                    null
                },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = palette.surfaceCard,
                    labelColor = palette.textSecondary,
                    selectedContainerColor = palette.accentContainer,
                    selectedLabelColor = palette.accentSoft,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSelected,
                    borderColor = palette.outlineSubtle,
                    selectedBorderColor = palette.accent,
                ),
            )
        }
    }
}

@Composable
fun TabletChannelRow(
    channel: Channel,
    isSelected: Boolean,
    isFavorite: Boolean,
    showCountry: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    dragHandleModifier: Modifier? = null,
    isDragging: Boolean = false,
) {
    val palette = LocalBroadcastPalette.current
    val shape = RoundedCornerShape(14.dp)

    Surface(
        shape = shape,
        color = when {
            isDragging -> palette.surfaceElevated
            isSelected -> palette.accentContainer.copy(alpha = 0.78f)
            else -> palette.surfaceCard
        },
        border = BorderStroke(
            width = if (isSelected || isDragging) 1.5.dp else 1.dp,
            color = if (isSelected || isDragging) palette.accent else palette.outlineSubtle,
        ),
        shadowElevation = if (isDragging) 8.dp else 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick)
            .testTag("tablet_channel_row_${channel.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = if (dragHandleModifier != null) 2.dp else 10.dp,
                    end = 4.dp,
                    top = 8.dp,
                    bottom = 8.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (dragHandleModifier != null) {
                Box(
                    modifier = Modifier
                        .size(width = 40.dp, height = 48.dp)
                        .then(dragHandleModifier)
                        .testTag("drag_handle_${channel.id}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.DragHandle,
                        contentDescription = "Sıralamak için sürükleyin",
                        tint = if (isDragging) palette.accent else palette.textMuted,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            ChannelLogo(
                logoUrl = channel.logoUrl,
                channelName = channel.name,
                cornerRadius = 10.dp,
                modifier = Modifier.size(width = 56.dp, height = 40.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = String.format("%03d", channel.channelNumber),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accentSoft,
                    )
                    Text(
                        text = channel.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = CategoryCatalog.labelFor(channel.primaryCategory),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (showCountry) {
                        Text(
                            text = "• ${channel.country}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted,
                        )
                    }
                    if (isSelected) {
                        LivePulseDot(modifier = Modifier.size(6.dp))
                    }
                }
            }

            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.testTag("tablet_favorite_star_${channel.id}"),
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                    contentDescription = if (isFavorite) {
                        stringResource(R.string.cd_favorite_remove)
                    } else {
                        stringResource(R.string.cd_favorite_add)
                    },
                    tint = if (isFavorite) palette.favorite else palette.textMuted,
                )
            }
        }
    }
}

@Composable
fun TabletChannelGridCard(
    channel: Channel,
    isSelected: Boolean,
    isFavorite: Boolean,
    showCountry: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalBroadcastPalette.current
    val shape = RoundedCornerShape(18.dp)

    Surface(
        shape = shape,
        color = if (isSelected) palette.accentContainer.copy(alpha = 0.85f) else palette.surface,
        border = BorderStroke(
            width = if (isSelected) 1.75.dp else 1.dp,
            color = if (isSelected) palette.accent else palette.outlineSubtle,
        ),
        tonalElevation = if (isSelected) 6.dp else 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick)
            .testTag("tablet_grid_card_${channel.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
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
                        text = "#${String.format("%03d", channel.channelNumber)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.accentSoft,
                    )
                    if (isSelected) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(palette.liveBadgeBg)
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            LivePulseDot(modifier = Modifier.size(5.dp))
                            Text(
                                text = stringResource(R.string.live_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.liveBadgeText,
                            )
                        }
                    } else if (showCountry) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(palette.surfaceCard)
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

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.testTag("tablet_grid_fav_${channel.id}"),
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = if (isFavorite) {
                            stringResource(R.string.cd_favorite_remove)
                        } else {
                            stringResource(R.string.cd_favorite_add)
                        },
                        tint = if (isFavorite) palette.favorite else palette.textMuted,
                    )
                }
            }

            ChannelLogo(
                logoUrl = channel.logoUrl,
                channelName = channel.name,
                cornerRadius = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 6.dp)
                    .height(64.dp),
            )

            Column(modifier = Modifier.padding(end = 6.dp)) {
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = CategoryCatalog.labelFor(channel.primaryCategory),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun TabletQuickZapStrip(
    title: String,
    channels: List<Channel>,
    activeChannelId: String?,
    onSelectChannel: (Channel) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (channels.isEmpty()) return
    val palette = LocalBroadcastPalette.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = palette.textSecondary,
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.testTag("tablet_quick_zap_strip"),
        ) {
            items(
                items = channels,
                key = { it.id },
            ) { channel ->
                val isSelected = channel.id == activeChannelId
                val shape = RoundedCornerShape(12.dp)
                Surface(
                    shape = shape,
                    color = if (isSelected) palette.accentContainer else palette.surface,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) palette.accent else palette.outline.copy(alpha = 0.65f),
                    ),
                    modifier = Modifier
                        .clip(shape)
                        .clickable { onSelectChannel(channel) }
                        .testTag("tablet_quick_zap_${channel.id}"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ChannelLogo(
                            logoUrl = channel.logoUrl,
                            channelName = channel.name,
                            cornerRadius = 6.dp,
                            modifier = Modifier.size(width = 36.dp, height = 26.dp),
                        )
                        Text(
                            text = channel.name,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isSelected) palette.accentSoft else palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TabletStatusPlaceholder(
    isLoading: Boolean,
    errorMessage: String?,
    emptyMessage: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalBroadcastPalette.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(28.dp),
        contentAlignment = Alignment.Center,
    ) {
        when {
            isLoading -> {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    BroadcastLoadingRing(
                        modifier = Modifier.size(44.dp),
                        color = palette.accent,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.channels_loading),
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                    )
                }
            }
            errorMessage != null -> {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = onRetry,
                        modifier = Modifier.testTag("tablet_retry_load_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent,
                        ),
                    ) {
                        Text(text = stringResource(R.string.retry))
                    }
                }
            }
            else -> {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.LiveTv,
                        contentDescription = null,
                        tint = palette.textMuted,
                        modifier = Modifier.size(38.dp),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = emptyMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}
