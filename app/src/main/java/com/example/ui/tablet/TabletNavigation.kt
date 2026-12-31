package com.example.ui.tablet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.RepoUpdateStatus
import com.example.model.CategoryCatalog
import com.example.model.Channel
import com.example.player.PlayerUiState
import com.example.ui.IptvUiState
import com.example.ui.components.BroadcastLoadingRing
import com.example.ui.components.ChannelLogo
import com.example.ui.components.LivePulseDot
import com.example.ui.theme.LocalBroadcastPalette

enum class TabletDestination(val labelTr: String, val tag: String) {
    STUDIO("Canlı", "studio"),
    GUIDE("Kanallar", "guide"),
    FAVORITES("Favoriler", "favorites"),
}

@Composable
fun TabletNavigationRail(
    selectedDestination: TabletDestination,
    uiState: IptvUiState,
    onSelectDestination: (TabletDestination) -> Unit,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalBroadcastPalette.current
    val hasRepoUpdate = uiState.repoUpdateStatus is RepoUpdateStatus.UpdateAvailable

    NavigationRail(
        modifier = modifier
            .fillMaxHeight()
            .testTag("tablet_navigation_rail"),
        containerColor = palette.surface,
        contentColor = palette.textPrimary,
        header = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 10.dp, bottom = 14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.accentContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.accent,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    LivePulseDot(modifier = Modifier.size(6.dp))
                    Text(
                        text = uiState.selectedCountries.sorted().take(2).joinToString("·"),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accentSoft,
                    )
                }
            }
        },
    ) {
        val navColors = NavigationRailItemDefaults.colors(
            selectedIconColor = palette.accent,
            selectedTextColor = palette.accentSoft,
            indicatorColor = palette.accentContainer,
            unselectedIconColor = palette.textSecondary,
            unselectedTextColor = palette.textSecondary,
        )

        NavigationRailItem(
            selected = selectedDestination == TabletDestination.STUDIO,
            onClick = { onSelectDestination(TabletDestination.STUDIO) },
            icon = {
                Icon(
                    imageVector = if (selectedDestination == TabletDestination.STUDIO) {
                        Icons.Filled.LiveTv
                    } else {
                        Icons.Outlined.LiveTv
                    },
                    contentDescription = TabletDestination.STUDIO.labelTr,
                )
            },
            label = { Text(text = TabletDestination.STUDIO.labelTr) },
            colors = navColors,
            modifier = Modifier.testTag("tablet_nav_studio"),
        )

        Spacer(modifier = Modifier.height(6.dp))

        NavigationRailItem(
            selected = selectedDestination == TabletDestination.GUIDE,
            onClick = { onSelectDestination(TabletDestination.GUIDE) },
            icon = {
                Icon(
                    imageVector = if (selectedDestination == TabletDestination.GUIDE) {
                        Icons.Filled.GridView
                    } else {
                        Icons.Outlined.GridView
                    },
                    contentDescription = TabletDestination.GUIDE.labelTr,
                )
            },
            label = { Text(text = TabletDestination.GUIDE.labelTr) },
            colors = navColors,
            modifier = Modifier.testTag("tablet_nav_guide"),
        )

        Spacer(modifier = Modifier.height(6.dp))

        NavigationRailItem(
            selected = selectedDestination == TabletDestination.FAVORITES,
            onClick = { onSelectDestination(TabletDestination.FAVORITES) },
            icon = {
                val favCount = uiState.favoriteIds.size
                if (favCount > 0) {
                    BadgedBox(
                        badge = {
                            Badge(
                                containerColor = palette.favorite,
                                contentColor = palette.onAccent,
                            ) {
                                Text(text = if (favCount > 99) "99+" else favCount.toString())
                            }
                        }
                    ) {
                        Icon(
                            imageVector = if (selectedDestination == TabletDestination.FAVORITES) {
                                Icons.Filled.Star
                            } else {
                                Icons.Outlined.StarBorder
                            },
                            contentDescription = TabletDestination.FAVORITES.labelTr,
                        )
                    }
                } else {
                    Icon(
                        imageVector = if (selectedDestination == TabletDestination.FAVORITES) {
                            Icons.Filled.Star
                        } else {
                            Icons.Outlined.StarBorder
                        },
                        contentDescription = TabletDestination.FAVORITES.labelTr,
                    )
                }
            },
            label = { Text(text = TabletDestination.FAVORITES.labelTr) },
            colors = navColors,
            modifier = Modifier.testTag("tablet_nav_favorites"),
        )

        Spacer(modifier = Modifier.weight(1f))

        // Bottom Utility Buttons: Refresh & Settings (with update indicator)
        IconButton(
            onClick = onRefresh,
            enabled = !uiState.isRefreshing,
            modifier = Modifier.testTag("tablet_rail_refresh_button"),
        ) {
            if (uiState.isRefreshing) {
                BroadcastLoadingRing(
                    modifier = Modifier.size(20.dp),
                    color = palette.accent,
                    strokeWidth = 2.dp,
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = stringResource(R.string.cd_refresh),
                    tint = palette.textSecondary,
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        IconButton(
            onClick = onOpenSettings,
            modifier = Modifier
                .padding(bottom = 12.dp)
                .testTag("tablet_settings_button"),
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
                    tint = if (hasRepoUpdate) palette.accent else palette.textSecondary,
                )
            }
        }
    }
}

@Composable
fun TabletMiniPlayerBar(
    channel: Channel,
    playerState: PlayerUiState,
    onOpenStudio: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onToggleMute: () -> Unit,
    onZapNext: () -> Unit,
    onEnterFullscreen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalBroadcastPalette.current

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("tablet_mini_player_bar"),
        shape = RoundedCornerShape(18.dp),
        color = palette.surfaceElevated,
        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f)),
        tonalElevation = 8.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenStudio)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ChannelLogo(
                logoUrl = channel.logoUrl,
                channelName = channel.name,
                cornerRadius = 10.dp,
                modifier = Modifier.size(width = 58.dp, height = 40.dp),
            )

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    LivePulseDot(modifier = Modifier.size(7.dp))
                    Text(
                        text = "CANLI OYNATILIYOR",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accentSoft,
                    )
                    Text(
                        text = "• #${String.format("%03d", channel.channelNumber)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${channel.name} — ${CategoryCatalog.labelFor(channel.primaryCategory)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            IconButton(
                onClick = onTogglePlayPause,
                modifier = Modifier.testTag("tablet_mini_play_pause"),
            ) {
                Icon(
                    imageVector = if (playerState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = stringResource(R.string.cd_play_pause),
                    tint = palette.textPrimary,
                )
            }

            IconButton(
                onClick = onZapNext,
                modifier = Modifier.testTag("tablet_mini_next"),
            ) {
                Icon(
                    imageVector = Icons.Filled.SkipNext,
                    contentDescription = stringResource(R.string.cd_next_channel),
                    tint = palette.textPrimary,
                )
            }

            IconButton(
                onClick = onToggleMute,
                modifier = Modifier.testTag("tablet_mini_mute"),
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
                    tint = if (playerState.isMuted) palette.liveDot else palette.textSecondary,
                )
            }

            Surface(
                shape = CircleShape,
                color = palette.accentContainer,
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.6f)),
            ) {
                IconButton(
                    onClick = onEnterFullscreen,
                    modifier = Modifier.testTag("tablet_mini_fullscreen"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Fullscreen,
                        contentDescription = stringResource(R.string.cd_fullscreen_enter),
                        tint = palette.accent,
                    )
                }
            }
        }
    }
}
