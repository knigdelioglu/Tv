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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SystemUpdateAlt
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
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
import com.example.data.IptvRepository
import com.example.data.RepoUpdateStatus
import com.example.model.CountryCatalog
import com.example.model.ThemeModePreference
import com.example.model.UiModePreference
import com.example.ui.DeviceUtils
import com.example.ui.IptvUiState
import com.example.ui.components.BroadcastLoadingRing
import com.example.ui.theme.LocalBroadcastPalette

@Composable
fun TvSettingsScreen(
    uiState: IptvUiState,
    onToggleCountry: (String) -> Unit,
    onSelectUiMode: (UiModePreference) -> Unit,
    onSelectThemeMode: (ThemeModePreference) -> Unit,
    onSetPipEnabled: (Boolean) -> Unit,
    onSetBackgroundPlaybackEnabled: (Boolean) -> Unit,
    onOpenFavoritesManager: () -> Unit,
    onRefresh: () -> Unit,
    onCheckRepoUpdates: () -> Unit,
    onClose: () -> Unit,
) {
    val palette = LocalBroadcastPalette.current
    val backButtonFocusRequester = remember { FocusRequester() }

    BackHandler {
        onClose()
    }

    LaunchedEffect(Unit) {
        try {
            backButtonFocusRequester.requestFocus()
        } catch (_: Exception) {
            // Ignore initial focus race
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .padding(horizontal = 48.dp, vertical = 27.dp)
            .testTag("tv_settings_screen"),
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = onClose,
                    modifier = Modifier
                        .focusRequester(backButtonFocusRequester)
                        .testTag("tv_settings_back_button"),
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
                Spacer(modifier = Modifier.width(20.dp))
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = palette.textPrimary,
                )
            }

            Button(
                onClick = onRefresh,
                modifier = Modifier.testTag("tv_settings_refresh_button"),
                colors = ButtonDefaults.colors(
                    containerColor = palette.accent,
                    contentColor = palette.onAccent,
                    focusedContainerColor = palette.accentSoft,
                    focusedContentColor = palette.onAccent,
                ),
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (uiState.isRefreshing) {
                        "Yenileniyor…"
                    } else {
                        stringResource(R.string.refresh_channels_now)
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 210.dp),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 28.dp, start = 4.dp, end = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Section 0: Favorite Channels Management Shortcut
            item(span = { GridItemSpan(maxLineSpan) }) {
                val shape = remember { RoundedCornerShape(16.dp) }
                Surface(
                    onClick = onOpenFavoritesManager,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tv_settings_manage_favorites"),
                    shape = ClickableSurfaceDefaults.shape(shape = shape),
                    colors = ClickableSurfaceDefaults.colors(
                        containerColor = palette.surfaceCard,
                        contentColor = palette.textPrimary,
                        focusedContainerColor = palette.surfaceElevated,
                        focusedContentColor = palette.textPrimary,
                    ),
                    border = ClickableSurfaceDefaults.border(
                        border = Border(BorderStroke(1.dp, palette.favorite.copy(alpha = 0.5f)), shape = shape),
                        focusedBorder = Border(BorderStroke(2.5.dp, palette.accent), shape = shape),
                    ),
                    scale = ClickableSurfaceDefaults.scale(focusedScale = 1.0f),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = palette.favorite,
                                modifier = Modifier.size(24.dp),
                            )
                            Column {
                                Text(
                                    text = "Favori Kanalları Yönet",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary,
                                )
                                Text(
                                    text = "Favori kanalları ekleyin, çıkarın veya kumanda yön tuşlarıyla sıralayın.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                )
                            }
                        }
                        Text(
                            text = "${uiState.favoriteChannels.size} favori",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.favorite,
                        )
                    }
                }
            }

            // Section 1: UI Mode Preference
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    Text(
                        text = stringResource(R.string.ui_mode_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Cihaz algılamasını test etmek için Android TV, Tablet veya Telefon arayüzüne geçebilirsiniz.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        UiModePreference.entries.forEach { mode ->
                            val selected = uiState.uiModePreference == mode
                            val shape = RoundedCornerShape(14.dp)
                            Surface(
                                onClick = { onSelectUiMode(mode) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("tv_ui_mode_${mode.storageValue}"),
                                shape = ClickableSurfaceDefaults.shape(shape = shape),
                                colors = ClickableSurfaceDefaults.colors(
                                    containerColor = if (selected) palette.accentContainer else palette.surfaceCard,
                                    contentColor = palette.textPrimary,
                                    focusedContainerColor = palette.surfaceElevated,
                                    focusedContentColor = palette.textPrimary,
                                ),
                                border = ClickableSurfaceDefaults.border(
                                    border = Border(
                                        BorderStroke(
                                            if (selected) 1.5.dp else 1.dp,
                                            if (selected) palette.accent else palette.outlineSubtle,
                                        ),
                                        shape = shape,
                                    ),
                                    focusedBorder = Border(
                                        BorderStroke(2.5.dp, palette.accent),
                                        shape = shape,
                                    ),
                                ),
                                scale = ClickableSurfaceDefaults.scale(focusedScale = 1.03f),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = mode.labelTr,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.textPrimary,
                                    )
                                    Icon(
                                        imageVector = if (selected) {
                                            Icons.Filled.CheckCircle
                                        } else {
                                            Icons.Outlined.RadioButtonUnchecked
                                        },
                                        contentDescription = null,
                                        tint = if (selected) palette.accent else palette.textMuted,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Section 2: Day/Night Theme Mode Selector
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(modifier = Modifier.padding(top = 6.dp)) {
                    Text(
                        text = stringResource(R.string.theme_mode_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Uygulama görünümünü gece, gündüz veya sistem temasına göre ayarlayın.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        ThemeModePreference.entries.forEach { mode ->
                            val selected = uiState.themeModePreference == mode
                            val shape = RoundedCornerShape(14.dp)
                            val modeIcon = when (mode) {
                                ThemeModePreference.DARK -> Icons.Filled.DarkMode
                                ThemeModePreference.LIGHT -> Icons.Filled.LightMode
                                ThemeModePreference.SYSTEM -> Icons.Filled.SettingsBrightness
                            }
                            Surface(
                                onClick = { onSelectThemeMode(mode) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("tv_theme_mode_${mode.storageValue}"),
                                shape = ClickableSurfaceDefaults.shape(shape = shape),
                                colors = ClickableSurfaceDefaults.colors(
                                    containerColor = if (selected) palette.accentContainer else palette.surfaceCard,
                                    contentColor = palette.textPrimary,
                                    focusedContainerColor = palette.surfaceElevated,
                                    focusedContentColor = palette.textPrimary,
                                ),
                                border = ClickableSurfaceDefaults.border(
                                    border = Border(
                                        BorderStroke(
                                            if (selected) 1.5.dp else 1.dp,
                                            if (selected) palette.accent else palette.outlineSubtle,
                                        ),
                                        shape = shape,
                                    ),
                                    focusedBorder = Border(
                                        BorderStroke(2.5.dp, palette.accent),
                                        shape = shape,
                                    ),
                                ),
                                scale = ClickableSurfaceDefaults.scale(focusedScale = 1.03f),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Icon(
                                            imageVector = modeIcon,
                                            contentDescription = null,
                                            tint = if (selected) palette.accent else palette.textSecondary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Text(
                                            text = mode.labelTr,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = palette.textPrimary,
                                        )
                                    }
                                    Icon(
                                        imageVector = if (selected) {
                                            Icons.Filled.CheckCircle
                                        } else {
                                            Icons.Outlined.RadioButtonUnchecked
                                        },
                                        contentDescription = null,
                                        tint = if (selected) palette.accent else palette.textMuted,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Section 3: Floating Window (PiP) Toggle
            item(span = { GridItemSpan(maxLineSpan) }) {
                val shape = RoundedCornerShape(16.dp)
                val pipEnabled = uiState.pipEnabled
                Surface(
                    onClick = { onSetPipEnabled(!pipEnabled) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tv_pip_toggle"),
                    shape = ClickableSurfaceDefaults.shape(shape = shape),
                    colors = ClickableSurfaceDefaults.colors(
                        containerColor = if (pipEnabled) palette.accentContainer.copy(alpha = 0.65f) else palette.surfaceCard,
                        contentColor = palette.textPrimary,
                        focusedContainerColor = palette.surfaceElevated,
                        focusedContentColor = palette.textPrimary,
                    ),
                    border = ClickableSurfaceDefaults.border(
                        border = Border(
                            BorderStroke(
                                if (pipEnabled) 1.5.dp else 1.dp,
                                if (pipEnabled) palette.accent else palette.outlineSubtle,
                            ),
                            shape = shape,
                        ),
                        focusedBorder = Border(
                            BorderStroke(2.5.dp, palette.accent),
                            shape = shape,
                        ),
                    ),
                    scale = ClickableSurfaceDefaults.scale(focusedScale = 1.02f),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PictureInPictureAlt,
                                contentDescription = null,
                                tint = if (pipEnabled) palette.accent else palette.textSecondary,
                                modifier = Modifier.size(24.dp),
                            )
                            Column {
                                Text(
                                    text = stringResource(R.string.pip_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary,
                                )
                                Text(
                                    text = stringResource(R.string.pip_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = if (pipEnabled) "Açık" else "Kapalı",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (pipEnabled) palette.accent else palette.textMuted,
                            )
                            Icon(
                                imageVector = if (pipEnabled) {
                                    Icons.Filled.CheckCircle
                                } else {
                                    Icons.Outlined.RadioButtonUnchecked
                                },
                                contentDescription = null,
                                tint = if (pipEnabled) palette.accent else palette.textMuted,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }

            // Section 3b: Background Audio Playback Toggle (Tablet & Phone)
            item(span = { GridItemSpan(maxLineSpan) }) {
                val shape = RoundedCornerShape(16.dp)
                val bgEnabled = uiState.backgroundPlaybackEnabled
                Surface(
                    onClick = { onSetBackgroundPlaybackEnabled(!bgEnabled) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tv_background_play_toggle"),
                    shape = ClickableSurfaceDefaults.shape(shape = shape),
                    colors = ClickableSurfaceDefaults.colors(
                        containerColor = if (bgEnabled) palette.accentContainer.copy(alpha = 0.65f) else palette.surfaceCard,
                        contentColor = palette.textPrimary,
                        focusedContainerColor = palette.surfaceElevated,
                        focusedContentColor = palette.textPrimary,
                    ),
                    border = ClickableSurfaceDefaults.border(
                        border = Border(
                            BorderStroke(
                                if (bgEnabled) 1.5.dp else 1.dp,
                                if (bgEnabled) palette.accent else palette.outlineSubtle,
                            ),
                            shape = shape,
                        ),
                        focusedBorder = Border(
                            BorderStroke(2.5.dp, palette.accent),
                            shape = shape,
                        ),
                    ),
                    scale = ClickableSurfaceDefaults.scale(focusedScale = 1.02f),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Headphones,
                                contentDescription = null,
                                tint = if (bgEnabled) palette.accent else palette.textSecondary,
                                modifier = Modifier.size(24.dp),
                            )
                            Column {
                                Text(
                                    text = stringResource(R.string.background_play_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary,
                                )
                                Text(
                                    text = stringResource(R.string.background_play_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = if (bgEnabled) "Açık" else "Kapalı",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (bgEnabled) palette.accent else palette.textMuted,
                            )
                            Icon(
                                imageVector = if (bgEnabled) {
                                    Icons.Filled.CheckCircle
                                } else {
                                    Icons.Outlined.RadioButtonUnchecked
                                },
                                contentDescription = null,
                                tint = if (bgEnabled) palette.accent else palette.textMuted,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }

            // Section 4: GitHub IPTV Repo Update & Cache Card
            item(span = { GridItemSpan(maxLineSpan) }) {
                TvGithubRepoUpdateCard(
                    uiState = uiState,
                    onCheckRepoUpdates = onCheckRepoUpdates,
                    onApplyUpdate = onRefresh,
                )
            }

            // Section 5: Countries Header
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(modifier = Modifier.padding(top = 8.dp)) {
                    Text(
                        text = "${stringResource(R.string.countries_title)} (${uiState.selectedCountries.size} seçili)",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.countries_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                    )
                }
            }

            // Country Multi-Select Grid
            items(
                items = CountryCatalog.supportedCountries,
                key = { it.code },
            ) { country ->
                val isSelected = country.code in uiState.selectedCountries
                val shape = RoundedCornerShape(14.dp)
                Surface(
                    onClick = { onToggleCountry(country.code) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tv_country_${country.code}"),
                    shape = ClickableSurfaceDefaults.shape(shape = shape),
                    colors = ClickableSurfaceDefaults.colors(
                        containerColor = if (isSelected) palette.accentContainer.copy(alpha = 0.78f) else palette.surfaceCard,
                        contentColor = palette.textPrimary,
                        focusedContainerColor = palette.surfaceElevated,
                        focusedContentColor = palette.textPrimary,
                    ),
                    border = ClickableSurfaceDefaults.border(
                        border = Border(
                            BorderStroke(
                                if (isSelected) 1.5.dp else 1.dp,
                                if (isSelected) palette.accent else palette.outlineSubtle,
                            ),
                            shape = shape,
                        ),
                        focusedBorder = Border(
                            BorderStroke(2.5.dp, palette.accent),
                            shape = shape,
                        ),
                    ),
                    scale = ClickableSurfaceDefaults.scale(focusedScale = 1.04f),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier
                                    .background(palette.surface, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 7.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = country.code,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isSelected) palette.accent else palette.textSecondary,
                                )
                            }
                            Text(
                                text = country.nameTr,
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = if (isSelected) {
                                Icons.Filled.CheckCircle
                            } else {
                                Icons.Outlined.RadioButtonUnchecked
                            },
                            contentDescription = null,
                            tint = if (isSelected) palette.accent else palette.textMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TvGithubRepoUpdateCard(
    uiState: IptvUiState,
    onCheckRepoUpdates: () -> Unit,
    onApplyUpdate: () -> Unit,
) {
    val palette = LocalBroadcastPalette.current
    val repoStatus = uiState.repoUpdateStatus
    val isUpdateAvailable = repoStatus is RepoUpdateStatus.UpdateAvailable
    val isChecking = repoStatus is RepoUpdateStatus.Checking

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tv_repo_update_card"),
        shape = RoundedCornerShape(16.dp),
        colors = SurfaceDefaults.colors(
            containerColor = if (isUpdateAvailable) {
                palette.accentContainer.copy(alpha = 0.65f)
            } else {
                palette.surface
            },
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.CloudSync,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(22.dp),
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.repo_update_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                        )
                        val localShortSha = uiState.localRepoVersion?.shortSha
                        val cacheLine = buildString {
                            append(DeviceUtils.formatCacheTimestampTr(uiState.cacheTimestampMillis))
                            if (localShortSha != null) {
                                append(" • #$localShortSha")
                            }
                        }
                        Text(
                            text = cacheLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )
                    }
                }

                Text(
                    text = "${uiState.allChannels.size} kanal (24 sa. önbellek)",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.accentSoft,
                )
            }

            // Live Repo Status Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.background.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (repoStatus) {
                    RepoUpdateStatus.Idle -> {
                        Icon(
                            imageVector = Icons.Filled.CloudSync,
                            contentDescription = null,
                            tint = palette.textSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "GitHub deposu (${IptvRepository.GITHUB_REPO_SLUG}) henüz kontrol edilmedi.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                        )
                    }
                    RepoUpdateStatus.Checking -> {
                        BroadcastLoadingRing(modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp)
                        Text(
                            text = stringResource(R.string.repo_checking),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.accentSoft,
                        )
                    }
                    is RepoUpdateStatus.UpToDate -> {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = palette.success,
                            modifier = Modifier.size(20.dp),
                        )
                        Column {
                            Text(
                                text = uiState.lastUpdateNotice
                                    ?: stringResource(R.string.repo_up_to_date),
                                style = MaterialTheme.typography.titleSmall,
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
                            modifier = Modifier.size(22.dp),
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.repo_update_available),
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.accentSoft,
                            )
                            val remoteDate = DeviceUtils.formatRemoteDateTr(
                                repoStatus.remoteInfo.commitDateIso
                                    ?: repoStatus.remoteInfo.lastModifiedHeader
                            )
                            val detail = listOfNotNull(
                                repoStatus.remoteInfo.shortSha?.let { "Yeni sürüm #$it" },
                                remoteDate,
                                repoStatus.remoteInfo.commitMessage?.take(72),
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
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = repoStatus.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary,
                        )
                    }
                }
            }

            // D-pad Action Row: Left = Update (enabled ONLY when update available), Right = Check Updates
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onApplyUpdate,
                    enabled = isUpdateAvailable && !uiState.isRefreshing,
                    modifier = Modifier.testTag("tv_apply_repo_update_button"),
                    colors = ButtonDefaults.colors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent,
                        focusedContainerColor = palette.accentSoft,
                        focusedContentColor = palette.onAccent,
                        disabledContainerColor = palette.surfaceCard,
                        disabledContentColor = palette.textMuted,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Filled.CloudDownload,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (uiState.isRefreshing) {
                            "Güncelleniyor…"
                        } else {
                            stringResource(R.string.repo_apply_update)
                        }
                    )
                }

                OutlinedButton(
                    onClick = onCheckRepoUpdates,
                    enabled = !isChecking && !uiState.isRefreshing,
                    modifier = Modifier.testTag("tv_check_repo_updates_button"),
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
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.repo_check_updates))
                }
            }
        }
    }
}

