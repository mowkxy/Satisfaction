package com.example.satisfaction.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.satisfaction.data.AppReleaseInfo
import com.example.satisfaction.data.AppTab
import com.example.satisfaction.data.GitHubUpdater
import com.example.satisfaction.data.ImportProgress
import com.example.satisfaction.data.ImportSummary
import com.example.satisfaction.data.MediaFilter
import com.example.satisfaction.data.MediaItem
import com.example.satisfaction.data.MediaType
import com.example.satisfaction.data.RailSide
import com.example.satisfaction.data.ShortsControlAction
import com.example.satisfaction.data.ShortsHudConfig
import com.example.satisfaction.data.SortOrder
import com.example.satisfaction.data.UpdateState
import com.example.satisfaction.data.VaultRepository
import com.example.satisfaction.data.VaultStats
import com.example.satisfaction.data.VirtualFolder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.random.Random

data class SatisfactionUiState(
    val isLoading: Boolean = true,
    val allItems: List<MediaItem> = emptyList(),
    val filteredItems: List<MediaItem> = emptyList(),
    val collections: List<String> = emptyList(),
    val virtualFolders: List<VirtualFolder> = emptyList(),
    val selectedVirtualFolderId: String? = null,
    val selectedTab: AppTab = AppTab.SHORTS,
    val selectedFilter: MediaFilter = MediaFilter.ALL,
    val selectedCollection: String? = null,
    val sortOrder: SortOrder = SortOrder.SHUFFLE,
    val searchQuery: String = "",
    val favorites: Set<String> = emptySet(),
    val stats: VaultStats = VaultStats(),
    val isMuted: Boolean = false,
    val playbackSpeed: Float = 1.0f,
    val isAutoAdvance: Boolean = false,
    val isPrivacyShieldEnabled: Boolean = true,
    val gridColumns: Int = 2,
    val activeShortIndex: Int = 0,
    val shortsSessionKey: Int = 0,
    val shortsHudConfig: ShortsHudConfig = ShortsHudConfig(),
    val isImporting: Boolean = false,
    val importProgress: ImportProgress? = null,
    val importStatusMessage: String? = null,
    val currentAppVersion: String = "1.1.0",
    val updateState: UpdateState = UpdateState.Idle
)

class SatisfactionViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = VaultRepository(application.applicationContext)
    private val updater = GitHubUpdater(application.applicationContext)
    private var shuffleSeed: Long = System.currentTimeMillis()

    private val _uiState = MutableStateFlow(
        SatisfactionUiState(
            favorites = repository.loadFavorites(),
            virtualFolders = repository.loadVirtualFolders(),
            shortsHudConfig = repository.loadShortsHudConfig(),
            isPrivacyShieldEnabled = repository.isPrivacyShieldEnabled(),
            isAutoAdvance = repository.isAutoAdvanceEnabled(),
            gridColumns = repository.getGridColumns(),
            currentAppVersion = updater.currentVersion
        )
    )
    val uiState: StateFlow<SatisfactionUiState> = _uiState.asStateFlow()

    init {
        refreshVault()
    }

    fun refreshVault() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val (items, stats) = repository.scanAllMedia()
            val collections = items.map { it.collection }.distinct().sorted()
            _uiState.update { state ->
                val updated = state.copy(
                    isLoading = false,
                    allItems = items,
                    collections = collections,
                    stats = stats
                )
                updated.copy(
                    filteredItems = applyFiltersAndSort(updated),
                    activeShortIndex = 0,
                    shortsSessionKey = state.shortsSessionKey + 1
                )
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun selectFilter(filter: MediaFilter) {
        _uiState.update { state ->
            val updated = state.copy(selectedFilter = filter)
            updated.copy(
                filteredItems = applyFiltersAndSort(updated),
                activeShortIndex = 0,
                shortsSessionKey = state.shortsSessionKey + 1
            )
        }
    }

    fun selectCollection(collection: String?) {
        _uiState.update { state ->
            val updated = state.copy(selectedCollection = collection, selectedVirtualFolderId = null)
            updated.copy(
                filteredItems = applyFiltersAndSort(updated),
                activeShortIndex = 0,
                shortsSessionKey = state.shortsSessionKey + 1
            )
        }
    }

    fun selectVirtualFolder(folderId: String?) {
        _uiState.update { state ->
            val updated = state.copy(selectedVirtualFolderId = folderId, selectedCollection = null)
            updated.copy(
                filteredItems = applyFiltersAndSort(updated),
                activeShortIndex = 0,
                shortsSessionKey = state.shortsSessionKey + 1
            )
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { state ->
            val updated = state.copy(searchQuery = query)
            updated.copy(filteredItems = applyFiltersAndSort(updated))
        }
    }

    fun selectSortOrder(order: SortOrder) {
        if (order == SortOrder.SHUFFLE) {
            shuffleSeed = System.currentTimeMillis()
        }
        _uiState.update { state ->
            val updated = state.copy(sortOrder = order)
            updated.copy(
                filteredItems = applyFiltersAndSort(updated),
                activeShortIndex = 0,
                shortsSessionKey = state.shortsSessionKey + 1
            )
        }
    }

    fun reshuffleFeed() {
        shuffleSeed = System.currentTimeMillis()
        _uiState.update { state ->
            val updated = state.copy(sortOrder = SortOrder.SHUFFLE)
            updated.copy(
                filteredItems = applyFiltersAndSort(updated),
                activeShortIndex = 0,
                shortsSessionKey = state.shortsSessionKey + 1
            )
        }
    }

    fun openInShorts(item: MediaItem) {
        _uiState.update { state ->
            val idx = state.filteredItems.indexOfFirst { it.id == item.id }.coerceAtLeast(0)
            state.copy(
                selectedTab = AppTab.SHORTS,
                activeShortIndex = idx,
                shortsSessionKey = state.shortsSessionKey + 1
            )
        }
    }

    fun updateActiveShortIndex(index: Int) {
        _uiState.update { state ->
            if (state.activeShortIndex == index) state
            else state.copy(activeShortIndex = index)
        }
    }

    fun toggleFavorite(itemId: String) {
        _uiState.update { state ->
            val nextFavs = state.favorites.toMutableSet()
            if (!nextFavs.add(itemId)) {
                nextFavs.remove(itemId)
            }
            repository.saveFavorites(nextFavs)
            val updated = state.copy(favorites = nextFavs)
            if (state.selectedFilter == MediaFilter.FAVORITES) {
                val filtered = applyFiltersAndSort(updated)
                updated.copy(
                    filteredItems = filtered,
                    activeShortIndex = state.activeShortIndex.coerceIn(0, (filtered.size - 1).coerceAtLeast(0))
                )
            } else {
                updated
            }
        }
    }

    // --- Virtual Folders (name + cover image, files stay in one vault) ---

    fun createVirtualFolder(name: String, coverMediaId: String?, initialItemId: String? = null) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val newFolder = VirtualFolder(
            id = UUID.randomUUID().toString(),
            name = cleanName,
            coverMediaId = coverMediaId ?: initialItemId,
            itemIds = listOfNotNull(initialItemId)
        )
        _uiState.update { state ->
            val next = state.virtualFolders + newFolder
            repository.saveVirtualFolders(next)
            state.copy(virtualFolders = next)
        }
    }

    fun updateVirtualFolder(folderId: String, name: String, coverMediaId: String?) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        _uiState.update { state ->
            val next = state.virtualFolders.map { folder ->
                if (folder.id == folderId) folder.copy(name = cleanName, coverMediaId = coverMediaId)
                else folder
            }
            repository.saveVirtualFolders(next)
            state.copy(virtualFolders = next)
        }
    }

    fun deleteVirtualFolder(folderId: String) {
        _uiState.update { state ->
            val next = state.virtualFolders.filterNot { it.id == folderId }
            repository.saveVirtualFolders(next)
            val nextSelected = if (state.selectedVirtualFolderId == folderId) null else state.selectedVirtualFolderId
            val updated = state.copy(virtualFolders = next, selectedVirtualFolderId = nextSelected)
            updated.copy(filteredItems = applyFiltersAndSort(updated))
        }
    }

    fun toggleItemInVirtualFolder(folderId: String, itemId: String) {
        _uiState.update { state ->
            val next = state.virtualFolders.map { folder ->
                if (folder.id != folderId) {
                    folder
                } else {
                    val exists = itemId in folder.itemIds
                    val nextIds = if (exists) folder.itemIds - itemId else folder.itemIds + itemId
                    val nextCover = folder.coverMediaId ?: nextIds.firstOrNull()
                    folder.copy(itemIds = nextIds, coverMediaId = nextCover)
                }
            }
            repository.saveVirtualFolders(next)
            val updated = state.copy(virtualFolders = next)
            if (state.selectedVirtualFolderId == folderId) {
                updated.copy(filteredItems = applyFiltersAndSort(updated))
            } else {
                updated
            }
        }
    }

    // --- Modular Shorts HUD Configuration ---

    fun toggleHudAction(action: ShortsControlAction) {
        updateHudConfig { cfg ->
            val list = cfg.enabledActions.toMutableList()
            if (action in list) list.remove(action) else list.add(action)
            cfg.copy(enabledActions = list)
        }
    }

    fun moveHudAction(action: ShortsControlAction, delta: Int) {
        updateHudConfig { cfg ->
            val list = cfg.enabledActions.toMutableList()
            val idx = list.indexOf(action)
            val target = idx + delta
            if (idx >= 0 && target in list.indices) {
                list.removeAt(idx)
                list.add(target, action)
            }
            cfg.copy(enabledActions = list)
        }
    }

    fun setHudRailSide(side: RailSide) {
        updateHudConfig { it.copy(railSide = side) }
    }

    fun toggleHudTopFilters() {
        updateHudConfig { it.copy(showTopFilters = !it.showTopFilters) }
    }

    fun toggleHudMetadata() {
        updateHudConfig { it.copy(showMetadata = !it.showMetadata) }
    }

    fun toggleHudScrubber() {
        updateHudConfig { it.copy(showScrubber = !it.showScrubber) }
    }

    fun resetHudConfig() {
        updateHudConfig { ShortsHudConfig() }
    }

    private fun updateHudConfig(transform: (ShortsHudConfig) -> ShortsHudConfig) {
        _uiState.update { state ->
            val next = transform(state.shortsHudConfig)
            repository.saveShortsHudConfig(next)
            state.copy(shortsHudConfig = next)
        }
    }

    // --- Playback & Privacy ---

    fun toggleMute() {
        _uiState.update { it.copy(isMuted = !it.isMuted) }
    }

    fun cyclePlaybackSpeed() {
        val speeds = listOf(1.0f, 1.25f, 1.5f, 2.0f, 0.5f)
        _uiState.update { state ->
            val idx = speeds.indexOf(state.playbackSpeed)
            val next = speeds[(idx + 1) % speeds.size]
            state.copy(playbackSpeed = next)
        }
    }

    fun toggleAutoAdvance() {
        _uiState.update { state ->
            val next = !state.isAutoAdvance
            repository.setAutoAdvanceEnabled(next)
            state.copy(isAutoAdvance = next)
        }
    }

    fun togglePrivacyShield() {
        _uiState.update { state ->
            val next = !state.isPrivacyShieldEnabled
            repository.setPrivacyShieldEnabled(next)
            state.copy(isPrivacyShieldEnabled = next)
        }
    }

    fun toggleGridColumns() {
        _uiState.update { state ->
            val next = if (state.gridColumns == 2) 3 else 2
            repository.setGridColumns(next)
            state.copy(gridColumns = next)
        }
    }

    fun linkExternalFolder(uri: Uri?) {
        repository.saveLinkedTreeUri(uri)
        refreshVault()
    }

    // --- Deduplicated ZIP & Folder Imports ---

    fun importZipPackage(uri: Uri) {
        runImport("paquete ZIP") { onProgress ->
            repository.importZipPackage(uri, onProgress)
        }
    }

    fun importFolderToVault(treeUri: Uri) {
        runImport("carpeta") { onProgress ->
            repository.importFolderToVault(treeUri, onProgress)
        }
    }

    private fun runImport(
        sourceLabel: String,
        action: suspend ((ImportProgress) -> Unit) -> Result<ImportSummary>
    ) {
        if (_uiState.value.isImporting) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isImporting = true,
                    importProgress = ImportProgress(sourceLabel = sourceLabel),
                    importStatusMessage = null
                )
            }
            val result = action { progress ->
                _uiState.update { state -> state.copy(importProgress = progress) }
            }
            val statusMsg = result.fold(
                onSuccess = { summary ->
                    if (summary.skippedDuplicates > 0) {
                        "Importados: ${summary.imported} · Omitidos (ya existían): ${summary.skippedDuplicates}"
                    } else {
                        "Se importaron ${summary.imported} archivos a tu bóveda."
                    }
                },
                onFailure = { err -> err.localizedMessage ?: "No se pudo completar la importación." }
            )
            _uiState.update {
                it.copy(
                    isImporting = false,
                    importStatusMessage = statusMsg
                )
            }
            refreshVault()
        }
    }

    fun dismissImportStatus() {
        _uiState.update { it.copy(importStatusMessage = null) }
    }

    // --- GitHub Releases Self-Updater ---

    fun checkForAppUpdate() {
        if (_uiState.value.updateState is UpdateState.Checking || _uiState.value.updateState is UpdateState.Downloading) return
        viewModelScope.launch {
            _uiState.update { it.copy(updateState = UpdateState.Checking) }
            val result = updater.checkForUpdate()
            _uiState.update { state ->
                val next = result.fold(
                    onSuccess = { release ->
                        if (release.isNewer) UpdateState.Available(release)
                        else UpdateState.UpToDate(state.currentAppVersion)
                    },
                    onFailure = { err ->
                        UpdateState.Error(err.localizedMessage ?: "No se pudo consultar GitHub.")
                    }
                )
                state.copy(updateState = next)
            }
        }
    }

    fun downloadAndInstallUpdate(release: AppReleaseInfo) {
        if (_uiState.value.updateState is UpdateState.Downloading) return
        viewModelScope.launch {
            _uiState.update { it.copy(updateState = UpdateState.Downloading(release, 0L, release.apkSizeBytes)) }
            val result = updater.downloadAndInstall(release) { downloaded, total ->
                _uiState.update { state ->
                    state.copy(updateState = UpdateState.Downloading(release, downloaded, total))
                }
            }
            _uiState.update { state ->
                val next = result.fold(
                    onSuccess = { UpdateState.Available(release) },
                    onFailure = { err -> UpdateState.Error(err.localizedMessage ?: "Error al descargar actualización.") }
                )
                state.copy(updateState = next)
            }
        }
    }

    private fun applyFiltersAndSort(state: SatisfactionUiState): List<MediaItem> {
        val query = state.searchQuery.trim().lowercase()
        val activeVirtualFolder = state.selectedVirtualFolderId?.let { id ->
            state.virtualFolders.firstOrNull { it.id == id }
        }
        val folderItemSet = activeVirtualFolder?.itemIds?.toSet()

        val filtered = state.allItems.filter { item ->
            val matchesType = when (state.selectedFilter) {
                MediaFilter.ALL -> true
                MediaFilter.VIDEOS -> item.type == MediaType.VIDEO
                MediaFilter.IMAGES -> item.type == MediaType.IMAGE
                MediaFilter.FAVORITES -> item.id in state.favorites
            }
            val matchesFolder = folderItemSet == null || item.id in folderItemSet
            val matchesCollection = state.selectedCollection == null || item.collection == state.selectedCollection
            val matchesQuery = query.isEmpty() ||
                item.title.lowercase().contains(query) ||
                item.collection.lowercase().contains(query) ||
                item.extension.lowercase().contains(query)
            matchesType && matchesFolder && matchesCollection && matchesQuery
        }

        return when (state.sortOrder) {
            SortOrder.NAME_ASC -> filtered.sortedBy { it.title.lowercase() }
            SortOrder.DATE_DESC -> filtered.sortedByDescending { it.lastModified }
            SortOrder.SIZE_DESC -> filtered.sortedByDescending { it.sizeBytes }
            SortOrder.SHUFFLE -> filtered.shuffled(Random(shuffleSeed))
        }
    }
}
