package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.ThemeModePreference
import com.example.model.UiModePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.iptvPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "canlitv_preferences"
)

class PreferencesStore(context: Context) {

    private val dataStore = context.applicationContext.iptvPreferencesDataStore

    val favoriteChannelOrder: Flow<List<String>> = dataStore.data.map { prefs ->
        decodeOrderedFavorites(
            encoded = prefs[KEY_FAVORITES_ORDER],
            legacySet = prefs[KEY_FAVORITES],
        )
    }

    val favoriteRadioOrder: Flow<List<String>> = dataStore.data.map { prefs ->
        decodeOrderedFavorites(
            encoded = prefs[KEY_FAVORITE_RADIOS_ORDER],
            legacySet = prefs[KEY_FAVORITE_RADIOS],
        )
    }

    val lastChannelId: Flow<String?> = dataStore.data.map { prefs ->
        prefs[KEY_LAST_CHANNEL_ID]
    }

    val lastRadioId: Flow<String?> = dataStore.data.map { prefs ->
        prefs[KEY_LAST_RADIO_ID]
    }

    val selectedCountries: Flow<Set<String>> = dataStore.data.map { prefs ->
        val saved = prefs[KEY_SELECTED_COUNTRIES]
        if (saved.isNullOrEmpty()) DEFAULT_COUNTRIES else saved
    }

    val uiModePreference: Flow<UiModePreference> = dataStore.data.map { prefs ->
        UiModePreference.fromStorage(prefs[KEY_UI_MODE])
    }

    val themeModePreference: Flow<ThemeModePreference> = dataStore.data.map { prefs ->
        ThemeModePreference.fromStorage(prefs[KEY_THEME_MODE])
    }

    val pipEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_PIP_ENABLED] ?: true
    }

    val backgroundPlaybackEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_BACKGROUND_PLAYBACK] ?: true
    }

    suspend fun toggleFavorite(channelId: String) {
        dataStore.edit { prefs ->
            val current = decodeOrderedFavorites(
                encoded = prefs[KEY_FAVORITES_ORDER],
                legacySet = prefs[KEY_FAVORITES],
            ).toMutableList()
            if (!current.remove(channelId)) {
                current.add(channelId)
            }
            prefs[KEY_FAVORITES_ORDER] = encodeOrderedFavorites(current)
            prefs[KEY_FAVORITES] = current.toSet()
        }
    }

    suspend fun reorderFavoriteChannels(orderedIds: List<String>) {
        val unique = orderedIds.filter { it.isNotBlank() }.distinct()
        dataStore.edit { prefs ->
            val existing = decodeOrderedFavorites(
                encoded = prefs[KEY_FAVORITES_ORDER],
                legacySet = prefs[KEY_FAVORITES],
            )
            // Preserve any favorites from other countries not currently in view at the end
            val merged = (unique + existing.filter { it !in unique }).distinct()
            prefs[KEY_FAVORITES_ORDER] = encodeOrderedFavorites(merged)
            prefs[KEY_FAVORITES] = merged.toSet()
        }
    }

    suspend fun toggleRadioFavorite(stationId: String) {
        dataStore.edit { prefs ->
            val current = decodeOrderedFavorites(
                encoded = prefs[KEY_FAVORITE_RADIOS_ORDER],
                legacySet = prefs[KEY_FAVORITE_RADIOS],
            ).toMutableList()
            if (!current.remove(stationId)) {
                current.add(stationId)
            }
            prefs[KEY_FAVORITE_RADIOS_ORDER] = encodeOrderedFavorites(current)
            prefs[KEY_FAVORITE_RADIOS] = current.toSet()
        }
    }

    suspend fun reorderFavoriteRadios(orderedIds: List<String>) {
        val unique = orderedIds.filter { it.isNotBlank() }.distinct()
        dataStore.edit { prefs ->
            val existing = decodeOrderedFavorites(
                encoded = prefs[KEY_FAVORITE_RADIOS_ORDER],
                legacySet = prefs[KEY_FAVORITE_RADIOS],
            )
            val merged = (unique + existing.filter { it !in unique }).distinct()
            prefs[KEY_FAVORITE_RADIOS_ORDER] = encodeOrderedFavorites(merged)
            prefs[KEY_FAVORITE_RADIOS] = merged.toSet()
        }
    }

    suspend fun setLastChannelId(channelId: String) {
        dataStore.edit { prefs ->
            prefs[KEY_LAST_CHANNEL_ID] = channelId
        }
    }

    suspend fun setLastRadioId(stationId: String) {
        dataStore.edit { prefs ->
            prefs[KEY_LAST_RADIO_ID] = stationId
        }
    }

    suspend fun setSelectedCountries(countries: Set<String>) {
        val normalized = countries.map { it.uppercase() }.filter { it.isNotBlank() }.toSet()
        if (normalized.isEmpty()) return
        dataStore.edit { prefs ->
            prefs[KEY_SELECTED_COUNTRIES] = normalized
        }
    }

    suspend fun setUiModePreference(mode: UiModePreference) {
        dataStore.edit { prefs ->
            prefs[KEY_UI_MODE] = mode.storageValue
        }
    }

    suspend fun setThemeModePreference(mode: ThemeModePreference) {
        dataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = mode.storageValue
        }
    }

    suspend fun setPipEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_PIP_ENABLED] = enabled
        }
    }

    suspend fun setBackgroundPlaybackEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_BACKGROUND_PLAYBACK] = enabled
        }
    }

    private fun decodeOrderedFavorites(
        encoded: String?,
        legacySet: Set<String>?,
    ): List<String> {
        val ordered = encoded
            ?.split(ORDER_DELIMITER)
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.distinct()
            ?: emptyList()
        if (legacySet.isNullOrEmpty()) return ordered
        if (ordered.isEmpty()) return legacySet.sorted()
        val extras = legacySet.filter { it !in ordered }.sorted()
        return ordered + extras
    }

    private fun encodeOrderedFavorites(ids: List<String>): String {
        return ids.distinct().joinToString(ORDER_DELIMITER)
    }

    companion object {
        val DEFAULT_COUNTRIES: Set<String> = setOf("TR")
        private const val ORDER_DELIMITER = "\n"

        private val KEY_FAVORITES = stringSetPreferencesKey("favorite_channel_ids")
        private val KEY_FAVORITES_ORDER = stringPreferencesKey("favorite_channel_order")
        private val KEY_FAVORITE_RADIOS = stringSetPreferencesKey("favorite_radio_ids")
        private val KEY_FAVORITE_RADIOS_ORDER = stringPreferencesKey("favorite_radio_order")
        private val KEY_LAST_CHANNEL_ID = stringPreferencesKey("last_channel_id")
        private val KEY_LAST_RADIO_ID = stringPreferencesKey("last_radio_id")
        private val KEY_SELECTED_COUNTRIES = stringSetPreferencesKey("selected_countries")
        private val KEY_UI_MODE = stringPreferencesKey("ui_mode_preference")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode_preference")
        private val KEY_PIP_ENABLED = booleanPreferencesKey("pip_enabled")
        private val KEY_BACKGROUND_PLAYBACK = booleanPreferencesKey("background_playback_enabled")
    }
}
