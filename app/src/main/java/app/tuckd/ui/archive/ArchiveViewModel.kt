package app.tuckd.ui.archive

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.tuckd.data.model.ClothingItem
import app.tuckd.data.repository.InventoryRepository
import app.tuckd.data.repository.WardrobeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ArchiveUiState(
    val items: List<ClothingItem> = emptyList(),
    val isLoading: Boolean = true
)

@HiltViewModel
class ArchiveViewModel @Inject constructor(
    private val inventoryRepository: InventoryRepository,
    private val wardrobeRepository: WardrobeRepository
) : ViewModel() {

    val uiState: StateFlow<ArchiveUiState> = flow {
        val activeId = wardrobeRepository.getActiveId() ?: return@flow
        emitAll(
            inventoryRepository.getArchivedItems(activeId).map { items ->
                ArchiveUiState(items = items, isLoading = false)
            }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ArchiveUiState())

    fun unarchiveItem(itemId: String) {
        viewModelScope.launch {
            inventoryRepository.unarchiveItem(itemId)
        }
    }

    fun deleteItem(itemId: String) {
        viewModelScope.launch {
            inventoryRepository.deleteItem(itemId)
        }
    }
}
