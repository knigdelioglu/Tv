package com.example.ui.phone

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ActiveMediaKind
import com.example.model.RadioStation
import com.example.player.PlaybackStatus
import com.example.player.PlayerUiState
import com.example.ui.components.BroadcastLoadingRing
import com.example.ui.components.ChannelLogo
import com.example.ui.theme.LocalBroadcastPalette

@Composable
fun PhoneRadioNowPlayingCard(
    station: RadioStation?,
    isReligiousSection: Boolean,
    isFavorite: Boolean,
    playerState: PlayerUiState,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalBroadcastPalette.current
    val accentColor = if (isReligiousSection) palette.success else palette.accent
    val isThisRadioActive = station != null &&
        playerState.activeMediaKind == ActiveMediaKind.RADIO &&
        playerState.activeChannelId == station.id
    val isPlaying = isThisRadioActive && playerState.isPlaying
    val isBuffering = isThisRadioActive && playerState.status == PlaybackStatus.BUFFERING
    val isError = isThisRadioActive && playerState.status == PlaybackStatus.ERROR

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag(if (isReligiousSection) "phone_religious_now_playing" else "phone_radio_now_playing"),
        shape = RoundedCornerShape(20.dp),
        color = palette.surfaceCard,
        border = BorderStroke(
            width = if (isPlaying) 1.5.dp else 1.dp,
            color = if (isPlaying) accentColor.copy(alpha = 0.7f) else palette.outline,
        ),
        tonalElevation = 4.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            accentColor.copy(alpha = if (palette.isDark) 0.16f else 0.10f),
                            Color.Transparent,
                        )
                    )
                )
                .padding(14.dp),
        ) {
            if (station == null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(accentColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isReligiousSection) Icons.Filled.Mosque else Icons.Filled.Radio,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isReligiousSection) "Dini Radyolar" else "Türk Radyoları",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                        )
                        Text(
                            text = stringResource(R.string.radio_no_station_selected),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        ChannelLogo(
                            logoUrl = station.logoUrl,
                            channelName = station.name,
                            cornerRadius = 12.dp,
                            modifier = Modifier.size(56.dp),
                        )

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(accentColor.copy(alpha = 0.18f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = if (station.isReligious) "DİNİ RADYO" else "TÜRK RADYO",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accentColor,
                                    )
                                }
                                if (isPlaying) {
                                    RadioWaveBars(color = accentColor)
                                } else if (isBuffering) {
                                    BroadcastLoadingRing(
                                        modifier = Modifier.size(14.dp),
                                        color = accentColor,
                                        strokeWidth = 2.dp,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = station.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val techMeta = buildList {
                                add(station.genreLabelTr)
                                if (station.bitrate > 0) add("${station.bitrate} kbps")
                                if (station.codec.isNotBlank()) add(station.codec)
                            }.joinToString(" • ")
                            Text(
                                text = techMeta,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier.testTag("phone_radio_now_favorite"),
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
                    }

                    if (isError) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.liveDot.copy(alpha = 0.14f))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ErrorOutline,
                                contentDescription = null,
                                tint = palette.liveDot,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = playerState.errorMessage ?: "Radyo yayını açılamadı.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedButton(
                                onClick = onRetry,
                                border = BorderStroke(1.dp, palette.outline),
                                modifier = Modifier.testTag("phone_radio_retry_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(text = stringResource(R.string.retry))
                            }
                        }
                    }

                    // Tactile Transport Controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        IconButton(
                            onClick = onToggleMute,
                            modifier = Modifier.testTag("phone_radio_mute_button"),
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

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            IconButton(
                                onClick = onPrevious,
                                modifier = Modifier.testTag("phone_radio_prev_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SkipPrevious,
                                    contentDescription = "Önceki radyo",
                                    tint = palette.textPrimary,
                                )
                            }

                            Surface(
                                shape = CircleShape,
                                color = accentColor,
                            ) {
                                IconButton(
                                    onClick = onTogglePlayPause,
                                    modifier = Modifier.testTag("phone_radio_play_pause_button"),
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = stringResource(R.string.cd_play_pause),
                                        tint = palette.onAccent,
                                        modifier = Modifier.size(26.dp),
                                    )
                                }
                            }

                            IconButton(
                                onClick = onNext,
                                modifier = Modifier.testTag("phone_radio_next_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SkipNext,
                                    contentDescription = "Sonraki radyo",
                                    tint = palette.textPrimary,
                                )
                            }
                        }

                        // Spacer balancing mute button on the left
                        Spacer(modifier = Modifier.size(48.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun PhoneRadioStationRow(
    station: RadioStation,
    isSelected: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    isReligiousSection: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    dragHandleModifier: Modifier? = null,
    isDragging: Boolean = false,
) {
    val palette = LocalBroadcastPalette.current
    val accentColor = if (isReligiousSection) palette.success else palette.accent
    val accentBg = if (isReligiousSection) {
        palette.success.copy(alpha = if (palette.isDark) 0.18f else 0.13f)
    } else {
        palette.accentContainer.copy(alpha = 0.85f)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("phone_radio_row_${station.id}"),
        shape = RoundedCornerShape(14.dp),
        color = when {
            isDragging -> palette.surfaceElevated
            isSelected -> accentBg
            else -> palette.surfaceCard
        },
        border = BorderStroke(
            width = if (isSelected || isDragging) 1.5.dp else 1.dp,
            color = if (isSelected || isDragging) accentColor else palette.outlineSubtle,
        ),
        shadowElevation = if (isDragging) 8.dp else 0.dp,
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
                        .testTag("radio_drag_handle_${station.id}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.DragHandle,
                        contentDescription = "Sıralamak için sürükleyin",
                        tint = if (isDragging) accentColor else palette.textMuted,
                        modifier = Modifier.size(22.dp),
                    )
                }
            } else {
                Text(
                    text = String.format("%02d", station.stationNumber),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isSelected) accentColor else palette.textMuted,
                    modifier = Modifier.width(28.dp),
                )
            }

            ChannelLogo(
                logoUrl = station.logoUrl,
                channelName = station.name,
                cornerRadius = 10.dp,
                modifier = Modifier.size(42.dp),
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = station.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (isPlaying) {
                        RadioWaveBars(color = accentColor)
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                val meta = buildList {
                    add(station.genreLabelTr)
                    if (station.bitrate > 0) add("${station.bitrate}k")
                    if (station.codec.isNotBlank()) add(station.codec)
                }.joinToString(" • ")
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.testTag("phone_radio_fav_${station.id}"),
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
fun PhoneCrossTabMiniBar(
    title: String,
    subtitle: String,
    isPlaying: Boolean,
    isReligious: Boolean,
    onOpenTab: () -> Unit,
    onTogglePlayPause: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalBroadcastPalette.current
    val accentColor = if (isReligious) palette.success else palette.accent

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onOpenTab)
            .testTag("phone_cross_tab_mini_bar"),
        shape = RoundedCornerShape(14.dp),
        color = palette.surfaceElevated,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.6f)),
        tonalElevation = 4.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = if (isReligious) Icons.Filled.Mosque else Icons.Filled.Radio,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (isPlaying) {
                RadioWaveBars(color = accentColor)
            }
            IconButton(
                onClick = onTogglePlayPause,
                modifier = Modifier.testTag("phone_mini_bar_play_pause"),
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = stringResource(R.string.cd_play_pause),
                    tint = accentColor,
                )
            }
        }
    }
}

@Composable
fun RadioWaveBars(
    color: Color,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "radio_wave")
    val bar1 by transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(420, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "bar1",
    )
    val bar2 by transition.animateFloat(
        initialValue = 0.9f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(540, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "bar2",
    )
    val bar3 by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(370, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "bar3",
    )

    Row(
        modifier = modifier.height(14.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        listOf(bar1, bar2, bar3).forEach { fraction ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height((14f * fraction).dp.coerceAtLeast(3.dp))
                    .clip(RoundedCornerShape(2.dp))
                    .background(color),
            )
        }
    }
}

@Composable
fun PhoneRadioStatusPlaceholder(
    isLoading: Boolean,
    errorMessage: String?,
    emptyMessage: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalBroadcastPalette.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            when {
                isLoading -> {
                    BroadcastLoadingRing(modifier = Modifier.size(40.dp))
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.radio_loading),
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.textPrimary,
                    )
                }
                errorMessage != null -> {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onRetry,
                        modifier = Modifier.testTag("phone_radio_reload_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent,
                        ),
                    ) {
                        Text(text = stringResource(R.string.retry))
                    }
                }
                else -> {
                    Text(
                        text = emptyMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                    )
                }
            }
        }
    }
}
