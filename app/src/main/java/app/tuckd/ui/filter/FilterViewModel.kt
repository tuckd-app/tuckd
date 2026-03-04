package app.tuckd.ui.filter

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.tuckd.data.model.WardrobeDefaults
import app.tuckd.data.repository.InventoryRepository
import app.tuckd.data.repository.WardrobeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FilterState(
    val selectedItemTypes: Set<String> = emptySet(),
    val selectedLocations: Set<String> = emptySet(),
    val selectedSizes: Set<String> = emptySet(),
    val selectedTags: Set<String> = emptySet(),
    val showArchived: Boolean = false,
    val availableItemTypes: List<String> = emptyList(),
    val availableLocations: List<String> = emptyList(),
    val availableSizes: List<String> = emptyList()
) {
    val hasActiveFilters: Boolean
        get() = selectedItemTypes.isNotEmpty() || selectedLocations.isNotEmpty() ||
                selectedSizes.isNotEmpty() || selectedTags.isNotEmpty() || showArchived
}

@HiltViewModel
class FilterViewModel @Inject constructor(
    private val inventoryRepository: InventoryRepository,
    private val wardrobeRepository: WardrobeRepository
) : ViewModel() {

    private val _state = MutableStateFlow(FilterState())
    val state: StateFlow<FilterState> = _state

    init { loadAvailableOptions() }

    private fun loadAvailableOptions() {
        viewModelScope.launch {
            val activeId = wardrobeRepository.getActiveId() ?: return@launch
            combine(
                inventoryRepository.getAllItemTypes(activeId),
                inventoryRepository.getAllLocations(activeId),
                inventoryRepository.getAllSizes(activeId)
            ) { types, locations, sizes ->
                _state.value = _state.value.copy(
                    availableItemTypes = (WardrobeDefaults.ITEM_TYPES + types).distinct().sorted(),
                    availableLocations = (WardrobeDefaults.SUGGESTED_LOCATIONS + locations).distinct().sorted(),
                    availableSizes = sizes
                )
            }.collect()
        }
    }

    fun toggleItemType(type: String) = toggle { copy(selectedItemTypes = selectedItemTypes.toggle(type)) }
    fun toggleLocation(loc: String) = toggle { copy(selectedLocations = selectedLocations.toggle(loc)) }
    fun toggleSize(size: String) = toggle { copy(selectedSizes = selectedSizes.toggle(size)) }
    fun toggleTag(tag: String) = toggle { copy(selectedTags = selectedTags.toggle(tag)) }
    fun toggleShowArchived() = toggle { copy(showArchived = !showArchived) }
    fun resetFilters() { _state.value = _state.value.copy(
        selectedItemTypes = emptySet(), selectedLocations = emptySet(),
        selectedSizes = emptySet(), selectedTags = emptySet(), showArchived = false
    ) }

    private fun toggle(block: FilterState.() -> FilterState) {
        _state.value = _state.value.block()
    }

    private fun <T> Set<T>.toggle(item: T): Set<T> =
        if (contains(item)) this - item else this + item
}
