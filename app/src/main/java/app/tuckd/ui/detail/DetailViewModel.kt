package app.tuckd.ui.detail

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.tuckd.R
import app.tuckd.data.model.ClothingItem
import app.tuckd.data.repository.InventoryRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class DetailUiState {
    object Loading : DetailUiState()
    data class Success(val item: ClothingItem) : DetailUiState()
    data class Error(val message: String) : DetailUiState()
}

@HiltViewModel
class DetailViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val inventoryRepository: InventoryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<DetailUiState>(DetailUiState.Loading)
    val uiState: StateFlow<DetailUiState> = _uiState

    private val _event = MutableSharedFlow<DetailEvent>()
    val event: SharedFlow<DetailEvent> = _event

    fun loadItem(itemId: String) {
        viewModelScope.launch {
            inventoryRepository.getItemById(itemId)
                .collect { item ->
                    _uiState.value = if (item != null) {
                        DetailUiState.Success(item)
                    } else {
                        DetailUiState.Error(context.getString(R.string.detail_item_not_found))
                    }
                }
        }
    }

    fun archiveItem() {
        val item = (_uiState.value as? DetailUiState.Success)?.item ?: return
        viewModelScope.launch {
            inventoryRepository.archiveItem(item.id)
                .onSuccess { _event.emit(DetailEvent.Archived) }
                .onFailure { _event.emit(DetailEvent.Error(it.message ?: context.getString(R.string.error_generic))) }
        }
    }

    fun deleteItem(confirmed: Boolean) {
        if (!confirmed) {
            viewModelScope.launch { _event.emit(DetailEvent.ConfirmDelete) }
            return
        }
        val item = (_uiState.value as? DetailUiState.Success)?.item ?: return
        viewModelScope.launch {
            inventoryRepository.deleteItem(item.id)
                .onSuccess { _event.emit(DetailEvent.Deleted) }
                .onFailure { _event.emit(DetailEvent.Error(it.message ?: context.getString(R.string.error_generic))) }
        }
    }
}

sealed class DetailEvent {
    object Archived : DetailEvent()
    object Deleted : DetailEvent()
    object ConfirmDelete : DetailEvent()
    data class Error(val message: String) : DetailEvent()
}
