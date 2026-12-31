package com.example.ui.tablet

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdateAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.IptvRepository
import com.example.data.RepoUpdateStatus
import com.example.model.CountryCatalog
import com.example.model.ThemeModePreference
import com.example.model.UiModePreference
import com.example.ui.DeviceUtils
import com.example.ui.IptvUiState
import com.example.ui.components.BroadcastLoadingRing
import com.example.ui.theme.LocalBroadcastPalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TabletSettingsDialog(
    uiState: IptvUiState,
    onToggleCountry: (String) -> Unit,
    onSelectUiMode: (UiModePreference) -> Unit,
    onSelectThemeMode: (ThemeModePreference) -> Unit,
    onSetPipEnabled: (Boolean) -> Unit,
    onSetBackgroundPlaybackEnabled: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    onCheckRepoUpdates: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalBroadcastPalette.current

    BackHandler {
        onDismiss()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 620.dp)
                .testTag("tablet_settings_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.outline),
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = palette.textPrimary,
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("tablet_settings_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.close),
                            tint = palette.textSecondary,
                        )
                    }
                }

                HorizontalDivider(color = palette.outlineSubtle)
                Spacer(modifier = Modifier.height(16.dp))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    // Section 1: Day / Night Theme Mode
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.theme_mode_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ThemeModePreference.entries.forEach { mode ->
                                val selected = uiState.themeModePreference == mode
                                val icon = when (mode) {
                                    ThemeModePreference.DARK -> Icons.Filled.DarkMode
                                    ThemeModePreference.LIGHT -> Icons.Filled.LightMode
                                    ThemeModePreference.SYSTEM -> Icons.Filled.BrightnessAuto
                                }
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectThemeMode(mode) },
                                    modifier = Modifier.testTag("tablet_theme_mode_${mode.storageValue}"),
                                    label = { Text(text = mode.labelTr) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = palette.surfaceCard,
                                        labelColor = palette.textSecondary,
                                        iconColor = palette.textSecondary,
                                        selectedContainerColor = palette.accentContainer,
                                        selectedLabelColor = palette.accentSoft,
                                        selectedLeadingIconColor = palette.accent,
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = palette.outline,
                                        selectedBorderColor = palette.accent,
                                    ),
                                )
                            }
                        }
                    }

                    // Section 2: Floating Window (Picture-in-Picture) Toggle
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.surfaceCard,
                        border = BorderStroke(1.dp, palette.outlineSubtle),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PictureInPictureAlt,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(22.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.pip_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.textPrimary,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.pip_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                )
                            }
                            Switch(
                                checked = uiState.pipEnabled,
                                onCheckedChange = onSetPipEnabled,
                                modifier = Modifier.testTag("tablet_pip_switch"),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = palette.onAccent,
                                    checkedTrackColor = palette.accent,
                                    uncheckedThumbColor = palette.textSecondary,
                                    uncheckedTrackColor = palette.surface,
                                    uncheckedBorderColor = palette.outline,
                                ),
                            )
                        }
                    }

                    // Section 2b: Background Audio Playback Toggle (Tablet & Phone)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.surfaceCard,
                        border = BorderStroke(1.dp, palette.outlineSubtle),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Headphones,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(22.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.background_play_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.textPrimary,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.background_play_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                )
                            }
                            Switch(
                                checked = uiState.backgroundPlaybackEnabled,
                                onCheckedChange = onSetBackgroundPlaybackEnabled,
                                modifier = Modifier.testTag("tablet_background_play_switch"),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = palette.onAccent,
                                    checkedTrackColor = palette.accent,
                                    uncheckedThumbColor = palette.textSecondary,
                                    uncheckedTrackColor = palette.surface,
                                    uncheckedBorderColor = palette.outline,
                                ),
                            )
                        }
                    }

                    // Section 3: UI Mode Preference
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.ui_mode_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                        )
                        Text(
                            text = "Test amacıyla arayüzü Otomatik, Android TV, Tablet veya Telefon olarak değiştirebilirsiniz.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            UiModePreference.entries.forEach { mode ->
                                val selected = uiState.uiModePreference == mode
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectUiMode(mode) },
                                    modifier = Modifier.testTag("tablet_ui_mode_${mode.storageValue}"),
                                    label = { Text(text = mode.labelTr) },
                                    leadingIcon = if (selected) {
                                        {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = null,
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
                                        selectedLeadingIconColor = palette.accent,
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = palette.outline,
                                        selectedBorderColor = palette.accent,
                                    ),
                                )
                            }
                        }
                    }

                    // Section 4: GitHub IPTV Repository Updates & Cache
                    TabletGithubRepoUpdateCard(
                        uiState = uiState,
                        onCheckRepoUpdates = onCheckRepoUpdates,
                        onApplyUpdate = onRefresh,
                    )

                    // Section 5: Countries Multi-select
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.countries_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                            )
                            Box(
                                modifier = Modifier
                                    .background(palette.accentContainer, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                            ) {
                                Text(
                                    text = "${uiState.selectedCountries.size} seçili",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.accentSoft,
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.countries_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            CountryCatalog.supportedCountries.forEach { country ->
                                val isSelected = country.code in uiState.selectedCountries
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { onToggleCountry(country.code) },
                                    modifier = Modifier.testTag("tablet_country_${country.code}"),
                                    label = {
                                        Text(text = "${country.code} • ${country.nameTr}")
                                    },
                                    leadingIcon = if (isSelected) {
                                        {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = null,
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
                                        selectedLabelColor = palette.textPrimary,
                                        selectedLeadingIconColor = palette.accent,
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = isSelected,
                                        borderColor = palette.outline,
                                        selectedBorderColor = palette.accent,
                                    ),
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
private fun TabletGithubRepoUpdateCard(
    uiState: IptvUiState,
    onCheckRepoUpdates: () -> Unit,
    onApplyUpdate: () -> Unit,
) {
    val palette = LocalBroadcastPalette.current
    val repoStatus = uiState.repoUpdateStatus
    val isUpdateAvailable = repoStatus is RepoUpdateStatus.UpdateAvailable
    val isChecking = repoStatus is RepoUpdateStatus.Checking

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.surfaceCard,
        border = BorderStroke(
            width = if (isUpdateAvailable) 1.5.dp else 1.dp,
            color = if (isUpdateAvailable) palette.accent else palette.outlineSubtle,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tablet_repo_update_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Filled.CloudSync,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = stringResource(R.string.repo_update_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier = Modifier
                        .background(palette.surface, RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = "${uiState.allChannels.size} kanal",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accentSoft,
                    )
                }
            }

            val localShortSha = uiState.localRepoVersion?.shortSha
            val localMetaLine = buildString {
                append(DeviceUtils.formatCacheTimestampTr(uiState.cacheTimestampMillis))
                if (localShortSha != null) {
                    append(" • #$localShortSha")
                }
            }
            Text(
                text = localMetaLine,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = when (repoStatus) {
                    is RepoUpdateStatus.UpdateAvailable -> palette.accentContainer
                    is RepoUpdateStatus.Error -> palette.liveDot.copy(alpha = 0.14f)
                    else -> palette.surface
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    when (repoStatus) {
                        RepoUpdateStatus.Idle -> {
                            Icon(
                                imageVector = Icons.Filled.CloudSync,
                                contentDescription = null,
                                tint = palette.textSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "GitHub deposu (${IptvRepository.GITHUB_REPO_SLUG}) henüz kontrol edilmedi.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                            )
                        }
                        RepoUpdateStatus.Checking -> {
                            BroadcastLoadingRing(
                                modifier = Modifier.size(18.dp),
                                color = palette.accent,
                                strokeWidth = 2.dp,
                            )
                            Text(
                                text = stringResource(R.string.repo_checking),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.accentSoft,
                            )
                        }
                        is RepoUpdateStatus.UpToDate -> {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = palette.success,
                                modifier = Modifier.size(18.dp),
                            )
                            Column {
                                Text(
                                    text = uiState.lastUpdateNotice
                                        ?: stringResource(R.string.repo_up_to_date),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.success,
                                )
                                val remoteDate = DeviceUtils.formatRemoteDateTr(
                                    repoStatus.remoteInfo.commitDateIso
                                        ?: repoStatus.remoteInfo.lastModifiedHeader
                                )
                                val detail = listOfNotNull(
                                    repoStatus.remoteInfo.shortSha?.let { "Sürüm #$it" },
                                    remoteDate?.let { "Son güncelleme: $it" },
                                ).joinToString(" • ")
                                if (detail.isNotEmpty()) {
                                    Text(
                                        text = detail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary,
                                    )
                                }
                            }
                        }
                        is RepoUpdateStatus.UpdateAvailable -> {
                            Icon(
                                imageVector = Icons.Filled.SystemUpdateAlt,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(20.dp),
                            )
                            Column {
                                Text(
                                    text = stringResource(R.string.repo_update_available),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.accentSoft,
                                )
                                val remoteDate = DeviceUtils.formatRemoteDateTr(
                                    repoStatus.remoteInfo.commitDateIso
                                        ?: repoStatus.remoteInfo.lastModifiedHeader
                                )
                                val detail = listOfNotNull(
                                    repoStatus.remoteInfo.shortSha?.let { "Yeni sürüm #$it" },
                                    remoteDate,
                                    repoStatus.remoteInfo.commitMessage?.take(60),
                                ).joinToString(" • ")
                                if (detail.isNotEmpty()) {
                                    Text(
                                        text = detail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                        is RepoUpdateStatus.Error -> {
                            Icon(
                                imageVector = Icons.Filled.ErrorOutline,
                                contentDescription = null,
                                tint = palette.liveDot,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = repoStatus.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textPrimary,
                            )
                        }
                    }
                }
            }

            // Action Buttons: Left = Update (enabled ONLY when update available), Right = Check Updates
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onApplyUpdate,
                    enabled = isUpdateAvailable && !uiState.isRefreshing,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tablet_settings_refresh_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent,
                        disabledContainerColor = palette.surface,
                        disabledContentColor = palette.textSecondary.copy(alpha = 0.45f),
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Filled.CloudDownload,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (uiState.isRefreshing) {
                            "Güncelleniyor…"
                        } else {
                            stringResource(R.string.repo_apply_update)
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                OutlinedButton(
                    onClick = onCheckRepoUpdates,
                    enabled = !isChecking && !uiState.isRefreshing,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tablet_check_repo_updates_button"),
                    border = BorderStroke(1.dp, palette.outline),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.textPrimary),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.repo_check_updates),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
