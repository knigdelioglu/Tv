package com.example.ui

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.IptvRepository
import com.example.data.PreferencesStore
import com.example.data.RadioRepository
import com.example.data.RepoUpdateStatus
import com.example.data.RepoVersionInfo
import com.example.model.ActiveMediaKind
import com.example.model.CategoryCatalog
import com.example.model.CategoryItem
import com.example.model.Channel
import com.example.model.RadioCategoryCatalog
import com.example.model.RadioStation
import com.example.model.ThemeModePreference
import com.example.model.UiModePreference
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

@Immutable
data class IptvUiState(
    val allChannels: List<Channel> = emptyList(),
    val filteredChannels: List<Channel> = emptyList(),
    val favoriteChannels: List<Channel> = emptyList(),
    val categories: List<CategoryItem> = listOf(
        CategoryItem(CategoryCatalog.KEY_ALL, "Tümü", 0),
        CategoryItem(CategoryCatalog.KEY_FAVORITES, "Favoriler", 0),
    ),
    val selectedCategoryKey: String = CategoryCatalog.KEY_ALL,
    val searchQuery: String = "",
    val favoriteOrder: List<String> = emptyList(),
    val favoriteIds: Set<String> = emptySet(),
    val selectedCountries: Set<String> = PreferencesStore.DEFAULT_COUNTRIES,
    val uiModePreference: UiModePreference = UiModePreference.AUTO,
    val themeModePreference: ThemeModePreference = ThemeModePreference.DARK,
    val pipEnabled: Boolean = true,
    val backgroundPlaybackEnabled: Boolean = true,
    val currentChannel: Channel? = null,
    val lastChannelId: String? = null,
    val isLoadingChannels: Boolean = true,
    val isRefreshing: Boolean = false,
    val loadError: String? = null,
    val cacheTimestampMillis: Long? = null,
    val loadedFromCache: Boolean = false,
    val localRepoVersion: RepoVersionInfo? = null,
    val repoUpdateStatus: RepoUpdateStatus = RepoUpdateStatus.Idle,
    val lastUpdateNotice: String? = null,
    val isSettingsOpen: Boolean = false,
    val isTvFavoritesManagerOpen: Boolean = false,
    val isTvPlayerOpen: Boolean = false,
    val isTabletFullscreen: Boolean = false,
    // Phone-only Turkish Radio & Religious Radio state
    val activeMediaKind: ActiveMediaKind = ActiveMediaKind.TV,
    val allRadioStations: List<RadioStation> = emptyList(),
    val generalRadioStations: List<RadioStation> = emptyList(),
    val filteredGeneralRadios: List<RadioStation> = emptyList(),
    val generalRadioCategories: List<CategoryItem> = listOf(
        CategoryItem(RadioCategoryCatalog.KEY_ALL, "Tümü", 0),
        CategoryItem(RadioCategoryCatalog.KEY_FAVORITES, "Favoriler", 0),
    ),
    val selectedGeneralRadioCategory: String = RadioCategoryCatalog.KEY_ALL,
    val generalRadioSearchQuery: String = "",
    val religiousRadioStations: List<RadioStation> = emptyList(),
    val filteredReligiousRadios: List<RadioStation> = emptyList(),
    val religiousRadioCategories: List<CategoryItem> = listOf(
        CategoryItem(RadioCategoryCatalog.KEY_ALL, "Tümü", 0),
        CategoryItem(RadioCategoryCatalog.KEY_FAVORITES, "Favoriler", 0),
    ),
    val selectedReligiousRadioCategory: String = RadioCategoryCatalog.KEY_ALL,
    val religiousRadioSearchQuery: String = "",
    val favoriteRadioOrder: List<String> = emptyList(),
    val favoriteRadioIds: Set<String> = emptySet(),
    val currentRadioStation: RadioStation? = null,
    val lastRadioId: String? = null,
    val isLoadingRadios: Boolean = false,
    val isRefreshingRadios: Boolean = false,
    val radioLoadError: String? = null,
)

class IptvViewModel(application: Application) : AndroidViewModel(application) {

    private val preferencesStore = PreferencesStore(application)
    private val repository = IptvRepository(application)
    private val radioRepository = RadioRepository(application)

    private val _uiState = MutableStateFlow(IptvUiState())
    val uiState: StateFlow<IptvUiState> = _uiState.asStateFlow()

    private var fetchJob: Job? = null
    private var radioFetchJob: Job? = null
    private var updateCheckJob: Job? = null
    private var loadedCountries: Set<String>? = null
    private var radioInitialLoadTriggered = false
    private var hasAppliedInitialTvCategory = false
    private var hasAppliedInitialRadioCategory = false
    private var hasAutoOpenedTvPlayer = false

    init {
        observePreferences()
    }

    private fun observePreferences() {
        viewModelScope.launch {
            val tvPrefs = combine(
                preferencesStore.favoriteChannelOrder,
                preferencesStore.lastChannelId,
                preferencesStore.selectedCountries,
                preferencesStore.uiModePreference,
            ) { favoritesOrder, lastId, countries, uiMode ->
                TvPrefs(favoritesOrder, lastId, countries, uiMode)
            }

            val playbackPrefs = combine(
                preferencesStore.themeModePreference,
                preferencesStore.pipEnabled,
                preferencesStore.backgroundPlaybackEnabled,
                preferencesStore.favoriteRadioOrder,
                preferencesStore.lastRadioId,
            ) { themeMode, pipEnabled, backgroundEnabled, favRadiosOrder, lastRadioId ->
                PlaybackPrefs(
                    themeModePreference = themeMode,
                    pipEnabled = pipEnabled,
                    backgroundPlaybackEnabled = backgroundEnabled,
                    favoriteRadioOrder = favRadiosOrder,
                    lastRadioId = lastRadioId,
                )
            }

            combine(tvPrefs, playbackPrefs) { tv, playback ->
                PrefsSnapshot(
                    favoriteOrder = tv.favoriteOrder,
                    lastChannelId = tv.lastChannelId,
                    selectedCountries = tv.selectedCountries,
                    uiModePreference = tv.uiModePreference,
                    themeModePreference = playback.themeModePreference,
                    pipEnabled = playback.pipEnabled,
                    backgroundPlaybackEnabled = playback.backgroundPlaybackEnabled,
                    favoriteRadioOrder = playback.favoriteRadioOrder,
                    lastRadioId = playback.lastRadioId,
                )
            }.distinctUntilChanged().collectLatest { prefs ->
                val countriesChanged = loadedCountries != prefs.selectedCountries
                _uiState.update { current ->
                    val updated = current.copy(
                        favoriteOrder = prefs.favoriteOrder,
                        favoriteIds = prefs.favoriteOrder.toSet(),
                        lastChannelId = prefs.lastChannelId,
                        selectedCountries = prefs.selectedCountries,
                        uiModePreference = prefs.uiModePreference,
                        themeModePreference = prefs.themeModePreference,
                        pipEnabled = prefs.pipEnabled,
                        backgroundPlaybackEnabled = prefs.backgroundPlaybackEnabled,
                        favoriteRadioOrder = prefs.favoriteRadioOrder,
                        favoriteRadioIds = prefs.favoriteRadioOrder.toSet(),
                        lastRadioId = prefs.lastRadioId,
                    )
                    recomputeDerivedRadios(recomputeDerivedLists(updated))
                }

                if (countriesChanged) {
                    loadedCountries = prefs.selectedCountries
                    loadChannels(
                        countries = prefs.selectedCountries,
                        forceRefresh = false,
                    )
                }
            }
        }
    }

    fun loadChannels(
        countries: Set<String> = _uiState.value.selectedCountries,
        forceRefresh: Boolean = false,
    ) {
        fetchJob?.cancel()
        fetchJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingChannels = it.allChannels.isEmpty(),
                    isRefreshing = it.allChannels.isNotEmpty() || forceRefresh,
                    loadError = null,
                    lastUpdateNotice = if (forceRefresh) null else it.lastUpdateNotice,
                )
            }

            try {
                val result = repository.loadChannels(
                    selectedCountries = countries,
                    forceRefresh = forceRefresh,
                )
                _uiState.update { current ->
                    // Startup rule across all 3 devices: open Favorites first if user has defined favorites, else All
                    val initialCategory = if (!hasAppliedInitialTvCategory) {
                        hasAppliedInitialTvCategory = true
                        val hasDefinedFavorites = result.channels.any { it.id in current.favoriteIds }
                        if (hasDefinedFavorites) CategoryCatalog.KEY_FAVORITES else CategoryCatalog.KEY_ALL
                    } else {
                        current.selectedCategoryKey
                    }

                    val orderedFavorites = sortByOrder(
                        items = result.channels.filter { it.id in current.favoriteIds },
                        order = current.favoriteOrder,
                        idSelector = { it.id },
                    )
                    val restoredChannel = resolveActiveChannel(
                        channels = result.channels,
                        orderedFavorites = orderedFavorites,
                        currentChannelId = current.currentChannel?.id,
                        lastChannelId = current.lastChannelId,
                    )
                    val nextRepoStatus = if (!result.fromCache && result.versionInfo != null) {
                        RepoUpdateStatus.UpToDate(result.versionInfo)
                    } else {
                        current.repoUpdateStatus
                    }
                    val updateNotice = if (forceRefresh && !result.fromCache) {
                        "GitHub deposundan güncellendi (${result.channels.size} kanal)."
                    } else {
                        current.lastUpdateNotice
                    }
                    val updated = current.copy(
                        allChannels = result.channels,
                        selectedCategoryKey = initialCategory,
                        currentChannel = restoredChannel,
                        isLoadingChannels = false,
                        isRefreshing = false,
                        loadError = null,
                        cacheTimestampMillis = result.cacheTimestampMillis,
                        loadedFromCache = result.fromCache,
                        localRepoVersion = result.versionInfo ?: current.localRepoVersion,
                        repoUpdateStatus = nextRepoStatus,
                        lastUpdateNotice = updateNotice,
                    )
                    recomputeDerivedLists(updated)
                }
            } catch (e: Exception) {
                val friendlyError = when {
                    e.message?.contains("HTTP") == true ->
                        "Kanal listesi alınamadı (${e.message})."
                    else ->
                        "Kanal listesi indirilemedi. İnternet bağlantınızı kontrol edip tekrar deneyin."
                }
                _uiState.update {
                    it.copy(
                        isLoadingChannels = false,
                        isRefreshing = false,
                        loadError = friendlyError,
                    )
                }
            }
        }
    }

    fun ensureRadiosLoaded() {
        if (!radioInitialLoadTriggered && _uiState.value.allRadioStations.isEmpty()) {
            radioInitialLoadTriggered = true
            loadRadios(forceRefresh = false)
        }
    }

    fun loadRadios(forceRefresh: Boolean = false) {
        radioFetchJob?.cancel()
        radioFetchJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingRadios = it.allRadioStations.isEmpty(),
                    isRefreshingRadios = it.allRadioStations.isNotEmpty() || forceRefresh,
                    radioLoadError = null,
                )
            }
            try {
                val result = radioRepository.loadTurkishRadios(forceRefresh = forceRefresh)
                _uiState.update { current ->
                    val general = result.stations.filter { !it.isReligious }
                    val religious = result.stations.filter { it.isReligious }

                    val initialGenCat: String
                    val initialRelCat: String
                    if (!hasAppliedInitialRadioCategory) {
                        hasAppliedInitialRadioCategory = true
                        initialGenCat = if (general.any { it.id in current.favoriteRadioIds }) {
                            RadioCategoryCatalog.KEY_FAVORITES
                        } else {
                            RadioCategoryCatalog.KEY_ALL
                        }
                        initialRelCat = if (religious.any { it.id in current.favoriteRadioIds }) {
                            RadioCategoryCatalog.KEY_FAVORITES
                        } else {
                            RadioCategoryCatalog.KEY_ALL
                        }
                    } else {
                        initialGenCat = current.selectedGeneralRadioCategory
                        initialRelCat = current.selectedReligiousRadioCategory
                    }

                    val restoredRadio = resolveActiveRadio(
                        stations = result.stations,
                        currentRadioId = current.currentRadioStation?.id,
                        lastRadioId = current.lastRadioId,
                    )
                    val updated = current.copy(
                        allRadioStations = result.stations,
                        generalRadioStations = general,
                        religiousRadioStations = religious,
                        selectedGeneralRadioCategory = initialGenCat,
                        selectedReligiousRadioCategory = initialRelCat,
                        currentRadioStation = restoredRadio,
                        isLoadingRadios = false,
                        isRefreshingRadios = false,
                        radioLoadError = null,
                    )
                    recomputeDerivedRadios(updated)
                }
            } catch (e: Exception) {
                val friendly = when {
                    e.message?.contains("HTTP") == true ->
                        "Türk radyo listesi alınamadı (${e.message})."
                    else ->
                        "Türk radyo listesi indirilemedi. İnternet bağlantınızı kontrol edip tekrar deneyin."
                }
                _uiState.update {
                    it.copy(
                        isLoadingRadios = false,
                        isRefreshingRadios = false,
                        radioLoadError = friendly,
                    )
                }
            }
        }
    }

    fun checkForRepoUpdates() {
        updateCheckJob?.cancel()
        updateCheckJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    repoUpdateStatus = RepoUpdateStatus.Checking,
                    lastUpdateNotice = null,
                )
            }
            val status = repository.checkForRepoUpdate()
            _uiState.update {
                it.copy(repoUpdateStatus = status)
            }
        }
    }

    fun selectChannel(channel: Channel, openTvPlayer: Boolean = false) {
        _uiState.update {
            it.copy(
                currentChannel = channel,
                activeMediaKind = ActiveMediaKind.TV,
                isTvPlayerOpen = if (openTvPlayer) true else it.isTvPlayerOpen,
            )
        }
        viewModelScope.launch {
            preferencesStore.setLastChannelId(channel.id)
        }
    }

    fun selectRadioStation(station: RadioStation) {
        _uiState.update {
            it.copy(
                currentRadioStation = station,
                activeMediaKind = ActiveMediaKind.RADIO,
                isTabletFullscreen = false,
            )
        }
        viewModelScope.launch {
            preferencesStore.setLastRadioId(station.id)
        }
    }

    fun ensureTvMediaMode() {
        if (_uiState.value.activeMediaKind != ActiveMediaKind.TV) {
            _uiState.update { it.copy(activeMediaKind = ActiveMediaKind.TV) }
        }
    }

    fun zapNext(): Channel? {
        val state = _uiState.value
        val activeId = state.currentChannel?.id
        val pool = when {
            activeId != null && state.filteredChannels.any { it.id == activeId } -> state.filteredChannels
            state.allChannels.isNotEmpty() -> state.allChannels
            else -> state.filteredChannels
        }
        if (pool.isEmpty()) return null

        val currentIndex = pool.indexOfFirst { it.id == activeId }
        val nextIndex = if (currentIndex < 0) 0 else (currentIndex + 1) % pool.size
        val nextChannel = pool[nextIndex]
        selectChannel(nextChannel, openTvPlayer = state.isTvPlayerOpen)
        return nextChannel
    }

    fun zapPrevious(): Channel? {
        val state = _uiState.value
        val activeId = state.currentChannel?.id
        val pool = when {
            activeId != null && state.filteredChannels.any { it.id == activeId } -> state.filteredChannels
            state.allChannels.isNotEmpty() -> state.allChannels
            else -> state.filteredChannels
        }
        if (pool.isEmpty()) return null

        val currentIndex = pool.indexOfFirst { it.id == activeId }
        val prevIndex = when {
            currentIndex < 0 -> 0
            currentIndex == 0 -> pool.lastIndex
            else -> currentIndex - 1
        }
        val prevChannel = pool[prevIndex]
        selectChannel(prevChannel, openTvPlayer = state.isTvPlayerOpen)
        return prevChannel
    }

    fun zapNextRadio(religiousOnly: Boolean? = null): RadioStation? {
        val state = _uiState.value
        val isRel = religiousOnly ?: (state.currentRadioStation?.isReligious == true)
        val pool = if (isRel) {
            state.filteredReligiousRadios.ifEmpty { state.religiousRadioStations }
        } else {
            state.filteredGeneralRadios.ifEmpty { state.generalRadioStations }
        }
        if (pool.isEmpty()) return null

        val currentIndex = pool.indexOfFirst { it.id == state.currentRadioStation?.id }
        val nextIndex = if (currentIndex < 0) 0 else (currentIndex + 1) % pool.size
        val nextStation = pool[nextIndex]
        selectRadioStation(nextStation)
        return nextStation
    }

    fun zapPreviousRadio(religiousOnly: Boolean? = null): RadioStation? {
        val state = _uiState.value
        val isRel = religiousOnly ?: (state.currentRadioStation?.isReligious == true)
        val pool = if (isRel) {
            state.filteredReligiousRadios.ifEmpty { state.religiousRadioStations }
        } else {
            state.filteredGeneralRadios.ifEmpty { state.generalRadioStations }
        }
        if (pool.isEmpty()) return null

        val currentIndex = pool.indexOfFirst { it.id == state.currentRadioStation?.id }
        val prevIndex = when {
            currentIndex < 0 -> 0
            currentIndex == 0 -> pool.lastIndex
            else -> currentIndex - 1
        }
        val prevStation = pool[prevIndex]
        selectRadioStation(prevStation)
        return prevStation
    }

    fun zapActiveNext() {
        if (_uiState.value.activeMediaKind == ActiveMediaKind.RADIO) {
            zapNextRadio()
        } else {
            zapNext()
        }
    }

    fun zapActivePrevious() {
        if (_uiState.value.activeMediaKind == ActiveMediaKind.RADIO) {
            zapPreviousRadio()
        } else {
            zapPrevious()
        }
    }

    fun toggleFavorite(channelId: String) {
        viewModelScope.launch {
            preferencesStore.toggleFavorite(channelId)
        }
    }

    /**
     * Live drag-and-drop swap for favorite TV channels (Phone & Tablet).
     * Updates in-memory UI immediately for zero-jank dragging and persists asynchronously.
     */
    fun reorderFavoriteChannel(fromChannelId: String, toChannelId: String) {
        if (fromChannelId == toChannelId) return
        val current = _uiState.value
        val currentVisibleFavIds = sortByOrder(
            items = current.allChannels.filter { it.id in current.favoriteIds },
            order = current.favoriteOrder,
            idSelector = { it.id },
        ).map { it.id }.toMutableList()

        val fromIdx = currentVisibleFavIds.indexOf(fromChannelId)
        val toIdx = currentVisibleFavIds.indexOf(toChannelId)
        if (fromIdx < 0 || toIdx < 0 || fromIdx == toIdx) return

        val moved = currentVisibleFavIds.removeAt(fromIdx)
        currentVisibleFavIds.add(toIdx, moved)

        val mergedOrder = (currentVisibleFavIds + current.favoriteOrder.filter { it !in currentVisibleFavIds }).distinct()
        _uiState.update { state ->
            recomputeDerivedLists(
                state.copy(
                    favoriteOrder = mergedOrder,
                    favoriteIds = mergedOrder.toSet(),
                )
            )
        }
        viewModelScope.launch {
            preferencesStore.reorderFavoriteChannels(mergedOrder)
        }
    }

    /**
     * Step-based reorder for Android TV D-pad remote control (delta = -1 earlier, +1 later, etc.).
     */
    fun moveFavoriteChannelByStep(channelId: String, delta: Int) {
        if (delta == 0) return
        val current = _uiState.value
        val visibleFavIds = sortByOrder(
            items = current.allChannels.filter { it.id in current.favoriteIds },
            order = current.favoriteOrder,
            idSelector = { it.id },
        ).map { it.id }

        val fromIdx = visibleFavIds.indexOf(channelId)
        if (fromIdx < 0) return
        val targetIdx = (fromIdx + delta).coerceIn(0, visibleFavIds.lastIndex)
        if (targetIdx == fromIdx) return

        reorderFavoriteChannel(channelId, visibleFavIds[targetIdx])
    }

    fun toggleRadioFavorite(stationId: String) {
        viewModelScope.launch {
            preferencesStore.toggleRadioFavorite(stationId)
        }
    }

    /**
     * Live drag-and-drop swap for favorite Turkish / Religious radio stations (Phone).
     */
    fun reorderFavoriteRadio(fromStationId: String, toStationId: String) {
        if (fromStationId == toStationId) return
        val current = _uiState.value
        val allFavRadioIds = sortByOrder(
            items = current.allRadioStations.filter { it.id in current.favoriteRadioIds },
            order = current.favoriteRadioOrder,
            idSelector = { it.id },
        ).map { it.id }.toMutableList()

        val fromIdx = allFavRadioIds.indexOf(fromStationId)
        val toIdx = allFavRadioIds.indexOf(toStationId)
        if (fromIdx < 0 || toIdx < 0 || fromIdx == toIdx) return

        val moved = allFavRadioIds.removeAt(fromIdx)
        allFavRadioIds.add(toIdx, moved)

        val mergedOrder = (allFavRadioIds + current.favoriteRadioOrder.filter { it !in allFavRadioIds }).distinct()
        _uiState.update { state ->
            recomputeDerivedRadios(
                state.copy(
                    favoriteRadioOrder = mergedOrder,
                    favoriteRadioIds = mergedOrder.toSet(),
                )
            )
        }
        viewModelScope.launch {
            preferencesStore.reorderFavoriteRadios(mergedOrder)
        }
    }

    fun selectCategory(categoryKey: String) {
        _uiState.update { current ->
            recomputeDerivedLists(current.copy(selectedCategoryKey = categoryKey))
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { current ->
            recomputeDerivedLists(current.copy(searchQuery = query))
        }
    }

    fun selectGeneralRadioCategory(categoryKey: String) {
        _uiState.update { current ->
            recomputeDerivedRadios(current.copy(selectedGeneralRadioCategory = categoryKey))
        }
    }

    fun updateGeneralRadioSearchQuery(query: String) {
        _uiState.update { current ->
            recomputeDerivedRadios(current.copy(generalRadioSearchQuery = query))
        }
    }

    fun selectReligiousRadioCategory(categoryKey: String) {
        _uiState.update { current ->
            recomputeDerivedRadios(current.copy(selectedReligiousRadioCategory = categoryKey))
        }
    }

    fun updateReligiousRadioSearchQuery(query: String) {
        _uiState.update { current ->
            recomputeDerivedRadios(current.copy(religiousRadioSearchQuery = query))
        }
    }

    fun toggleCountry(countryCode: String) {
        val upper = countryCode.uppercase(Locale.US)
        val current = _uiState.value.selectedCountries.toMutableSet()
        if (upper in current) {
            if (current.size <= 1) return
            current.remove(upper)
        } else {
            current.add(upper)
        }
        viewModelScope.launch {
            preferencesStore.setSelectedCountries(current)
        }
    }

    fun setUiModePreference(mode: UiModePreference) {
        viewModelScope.launch {
            preferencesStore.setUiModePreference(mode)
        }
    }

    fun setThemeModePreference(mode: ThemeModePreference) {
        viewModelScope.launch {
            preferencesStore.setThemeModePreference(mode)
        }
    }

    fun setPipEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.setPipEnabled(enabled)
        }
    }

    fun setBackgroundPlaybackEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.setBackgroundPlaybackEnabled(enabled)
        }
    }

    fun setSettingsOpen(open: Boolean) {
        _uiState.update {
            it.copy(
                isSettingsOpen = open,
                isTvFavoritesManagerOpen = if (open) false else it.isTvFavoritesManagerOpen,
            )
        }
        if (open) {
            val status = _uiState.value.repoUpdateStatus
            if (status is RepoUpdateStatus.Idle || status is RepoUpdateStatus.Error) {
                checkForRepoUpdates()
            }
        }
    }

    fun setTvFavoritesManagerOpen(open: Boolean) {
        _uiState.update {
            it.copy(
                isTvFavoritesManagerOpen = open,
                isSettingsOpen = if (open) false else it.isSettingsOpen,
            )
        }
    }

    /**
     * On Android TV startup, immediately begin fullscreen playback of the last watched channel
     * (once per app session) instead of landing on the browse catalog.
     */
    fun autoOpenTvPlayerIfReady() {
        val state = _uiState.value
        if (hasAutoOpenedTvPlayer) return
        if (state.isLoadingChannels || state.currentChannel == null) return
        hasAutoOpenedTvPlayer = true
        if (!state.isSettingsOpen && !state.isTvFavoritesManagerOpen && !state.isTvPlayerOpen) {
            _uiState.update { it.copy(isTvPlayerOpen = true) }
        }
    }

    fun openTvPlayer(channel: Channel) {
        hasAutoOpenedTvPlayer = true
        selectChannel(channel, openTvPlayer = true)
    }

    fun closeTvPlayer() {
        hasAutoOpenedTvPlayer = true
        _uiState.update { it.copy(isTvPlayerOpen = false) }
    }

    fun setTabletFullscreen(fullscreen: Boolean) {
        _uiState.update { it.copy(isTabletFullscreen = fullscreen) }
    }

    private fun resolveActiveChannel(
        channels: List<Channel>,
        orderedFavorites: List<Channel>,
        currentChannelId: String?,
        lastChannelId: String?,
    ): Channel? {
        if (channels.isEmpty()) return null
        if (currentChannelId != null) {
            channels.firstOrNull { it.id == currentChannelId }?.let { return it }
        }
        if (lastChannelId != null) {
            channels.firstOrNull { it.id == lastChannelId }?.let { return it }
        }
        return orderedFavorites.firstOrNull() ?: channels.first()
    }

    private fun resolveActiveRadio(
        stations: List<RadioStation>,
        currentRadioId: String?,
        lastRadioId: String?,
    ): RadioStation? {
        if (stations.isEmpty()) return null
        if (currentRadioId != null) {
            stations.firstOrNull { it.id == currentRadioId }?.let { return it }
        }
        if (lastRadioId != null) {
            stations.firstOrNull { it.id == lastRadioId }?.let { return it }
        }
        return stations.first()
    }

    private fun recomputeDerivedLists(state: IptvUiState): IptvUiState {
        val channels = state.allChannels
        val favoriteIds = state.favoriteIds
        val favCount = channels.count { it.id in favoriteIds }

        val categoryCounts = HashMap<String, Int>()
        channels.forEach { channel ->
            channel.categories.distinct().forEach { slug ->
                categoryCounts[slug] = (categoryCounts[slug] ?: 0) + 1
            }
        }

        val dynamicCategories = categoryCounts.entries
            .sortedWith(
                compareBy<Map.Entry<String, Int>> { CategoryCatalog.sortPriority(it.key) }
                    .thenByDescending { it.value }
                    .thenBy { CategoryCatalog.labelFor(it.key) }
            )
            .map { (slug, count) ->
                CategoryItem(
                    key = slug,
                    labelTr = CategoryCatalog.labelFor(slug),
                    count = count,
                )
            }

        val categories = buildList {
            add(CategoryItem(CategoryCatalog.KEY_ALL, "Tümü", channels.size))
            add(CategoryItem(CategoryCatalog.KEY_FAVORITES, "Favoriler", favCount))
            addAll(dynamicCategories)
        }

        val validCategoryKey = if (categories.any { it.key == state.selectedCategoryKey }) {
            state.selectedCategoryKey
        } else {
            CategoryCatalog.KEY_ALL
        }

        val query = state.searchQuery.trim().lowercase(Locale.forLanguageTag("tr"))
        val rawFiltered = channels.filter { channel ->
            val matchesCategory = when (validCategoryKey) {
                CategoryCatalog.KEY_ALL -> true
                CategoryCatalog.KEY_FAVORITES -> channel.id in favoriteIds
                else -> validCategoryKey in channel.categories
            }
            val matchesQuery = if (query.isEmpty()) {
                true
            } else {
                channel.name.lowercase(Locale.forLanguageTag("tr")).contains(query) ||
                    channel.categories.any {
                        CategoryCatalog.labelFor(it)
                            .lowercase(Locale.forLanguageTag("tr"))
                            .contains(query)
                    } ||
                    channel.country.lowercase(Locale.US).contains(query) ||
                    channel.channelNumber.toString() == query
            }
            matchesCategory && matchesQuery
        }

        val orderedFavorites = sortByOrder(
            items = channels.filter { it.id in favoriteIds },
            order = state.favoriteOrder,
            idSelector = { it.id },
        )

        val filtered = if (validCategoryKey == CategoryCatalog.KEY_FAVORITES) {
            sortByOrder(rawFiltered, state.favoriteOrder) { it.id }
        } else {
            rawFiltered
        }

        return state.copy(
            categories = categories,
            selectedCategoryKey = validCategoryKey,
            filteredChannels = filtered,
            favoriteChannels = orderedFavorites,
        )
    }

    private fun recomputeDerivedRadios(state: IptvUiState): IptvUiState {
        val (genCats, validGenCat, filteredGen) = buildRadioFilterState(
            stations = state.generalRadioStations,
            favoriteOrder = state.favoriteRadioOrder,
            favoriteIds = state.favoriteRadioIds,
            selectedKey = state.selectedGeneralRadioCategory,
            query = state.generalRadioSearchQuery,
            isReligious = false,
        )
        val (relCats, validRelCat, filteredRel) = buildRadioFilterState(
            stations = state.religiousRadioStations,
            favoriteOrder = state.favoriteRadioOrder,
            favoriteIds = state.favoriteRadioIds,
            selectedKey = state.selectedReligiousRadioCategory,
            query = state.religiousRadioSearchQuery,
            isReligious = true,
        )
        return state.copy(
            generalRadioCategories = genCats,
            selectedGeneralRadioCategory = validGenCat,
            filteredGeneralRadios = filteredGen,
            religiousRadioCategories = relCats,
            selectedReligiousRadioCategory = validRelCat,
            filteredReligiousRadios = filteredRel,
        )
    }

    private fun buildRadioFilterState(
        stations: List<RadioStation>,
        favoriteOrder: List<String>,
        favoriteIds: Set<String>,
        selectedKey: String,
        query: String,
        isReligious: Boolean,
    ): Triple<List<CategoryItem>, String, List<RadioStation>> {
        val favCount = stations.count { it.id in favoriteIds }
        val counts = HashMap<String, Int>()
        stations.forEach { station ->
            counts[station.categoryKey] = (counts[station.categoryKey] ?: 0) + 1
        }

        val dynamic = counts.entries
            .sortedWith(
                compareBy<Map.Entry<String, Int>> { RadioCategoryCatalog.sortPriority(it.key, isReligious) }
                    .thenByDescending { it.value }
                    .thenBy { RadioCategoryCatalog.labelFor(it.key) }
            )
            .map { (key, count) ->
                CategoryItem(
                    key = key,
                    labelTr = RadioCategoryCatalog.labelFor(key),
                    count = count,
                )
            }

        val categories = buildList {
            add(CategoryItem(RadioCategoryCatalog.KEY_ALL, "Tümü", stations.size))
            add(CategoryItem(RadioCategoryCatalog.KEY_FAVORITES, "Favoriler", favCount))
            addAll(dynamic)
        }

        val validKey = if (categories.any { it.key == selectedKey }) {
            selectedKey
        } else {
            RadioCategoryCatalog.KEY_ALL
        }

        val trLocale = Locale.forLanguageTag("tr")
        val normalizedQuery = query.trim().lowercase(trLocale)
        val rawFiltered = stations.filter { station ->
            val matchesCategory = when (validKey) {
                RadioCategoryCatalog.KEY_ALL -> true
                RadioCategoryCatalog.KEY_FAVORITES -> station.id in favoriteIds
                else -> station.categoryKey == validKey
            }
            val matchesQuery = if (normalizedQuery.isEmpty()) {
                true
            } else {
                station.name.lowercase(trLocale).contains(normalizedQuery) ||
                    station.genreLabelTr.lowercase(trLocale).contains(normalizedQuery) ||
                    station.tags.any { it.contains(normalizedQuery) }
            }
            matchesCategory && matchesQuery
        }

        val filtered = if (validKey == RadioCategoryCatalog.KEY_FAVORITES) {
            sortByOrder(rawFiltered, favoriteOrder) { it.id }
        } else {
            rawFiltered
        }

        return Triple(categories, validKey, filtered)
    }

    private fun <T> sortByOrder(
        items: List<T>,
        order: List<String>,
        idSelector: (T) -> String,
    ): List<T> {
        if (order.isEmpty()) return items
        val rankMap = HashMap<String, Int>(order.size)
        order.forEachIndexed { idx, id -> rankMap[id] = idx }
        return items.sortedBy { rankMap[idSelector(it)] ?: Int.MAX_VALUE }
    }

    private data class TvPrefs(
        val favoriteOrder: List<String>,
        val lastChannelId: String?,
        val selectedCountries: Set<String>,
        val uiModePreference: UiModePreference,
    )

    private data class PlaybackPrefs(
        val themeModePreference: ThemeModePreference,
        val pipEnabled: Boolean,
        val backgroundPlaybackEnabled: Boolean,
        val favoriteRadioOrder: List<String>,
        val lastRadioId: String?,
    )

    private data class PrefsSnapshot(
        val favoriteOrder: List<String>,
        val lastChannelId: String?,
        val selectedCountries: Set<String>,
        val uiModePreference: UiModePreference,
        val themeModePreference: ThemeModePreference,
        val pipEnabled: Boolean,
        val backgroundPlaybackEnabled: Boolean,
        val favoriteRadioOrder: List<String>,
        val lastRadioId: String?,
    )
}
