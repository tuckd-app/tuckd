package app.tuckd.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.tuckd.data.model.ClothingItem
import app.tuckd.data.model.ViewMode
import app.tuckd.data.repository.InventoryRepository
import app.tuckd.data.repository.SettingsRepository
import app.tuckd.data.repository.WardrobeRepository
import app.tuckd.data.sync.RealtimeSubscriptionManager
import app.tuckd.data.model.Wardrobe
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val items: List<ClothingItem> = emptyList(),
    val activeWardrobe: Wardrobe? = null,
    val isLoading: Boolean = true,
    val isOffline: Boolean = false,
    val viewMode: ViewMode = ViewMode.GRID,
    val searchQuery: String = "",
    val error: String? = null
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val inventoryRepository: InventoryRepository,
    private val wardrobeRepository: WardrobeRepository,
    private val settingsRepository: SettingsRepository,
    private val realtimeSubscriptionManager: RealtimeSubscriptionManager
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState

    init {
        observeItems()
        observePreferences()
        syncOnOpen()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeItems() {
        viewModelScope.launch {
            val activeId = wardrobeRepository.getActiveId() ?: return@launch

            // Load active wardrobe
            wardrobeRepository.getById(activeId).onSuccess { wardrobe ->
                _uiState.value = _uiState.value.copy(activeWardrobe = wardrobe)
            }

            // Combine search query with items
            _searchQuery
                .debounce(300)
                .flatMapLatest { query ->
                    if (query.isBlank()) inventoryRepository.getActiveItems(activeId)
                    else inventoryRepository.searchItems(activeId, query)
                }
                .collect { items ->
                    _uiState.value = _uiState.value.copy(
                        items = items,
                        isLoading = false
                    )
                }
        }
    }

    private fun observePreferences() {
        viewModelScope.launch {
            settingsRepository.preferences.collect { prefs ->
                _uiState.value = _uiState.value.copy(viewMode = prefs.defaultViewMode)
            }
        }
    }

    private fun syncOnOpen() {
        viewModelScope.launch {
            val activeId = wardrobeRepository.getActiveId() ?: return@launch
            realtimeSubscriptionManager.start(activeId)
            inventoryRepository.syncFromRemote(activeId)
                .onFailure {
                    _uiState.value = _uiState.value.copy(isOffline = true)
                }
        }
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
        _uiState.value = _uiState.value.copy(searchQuery = query)
    }

    fun clearSearch() { onSearchQueryChange("") }

    fun toggleViewMode() {
        val next = if (_uiState.value.viewMode == ViewMode.GRID) ViewMode.LIST else ViewMode.GRID
        _uiState.value = _uiState.value.copy(viewMode = next)
        viewModelScope.launch { settingsRepository.setDefaultViewMode(next) }
    }

    fun archiveItem(itemId: String) {
        viewModelScope.launch {
            inventoryRepository.archiveItem(itemId)
        }
    }

    fun deleteItem(itemId: String) {
        viewModelScope.launch {
            inventoryRepository.deleteItem(itemId)
        }
    }

    fun getActiveWardrobeId(): String? = _uiState.value.activeWardrobe?.id
}
