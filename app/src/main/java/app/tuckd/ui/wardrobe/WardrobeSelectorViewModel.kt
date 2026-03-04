package app.tuckd.ui.wardrobe

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.tuckd.data.model.Wardrobe
import app.tuckd.data.repository.WardrobeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WardrobeSelectorUiState(
    val wardrobes: List<Wardrobe> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null
)

@HiltViewModel
class WardrobeSelectorViewModel @Inject constructor(
    private val wardrobeRepository: WardrobeRepository
) : ViewModel() {

    val uiState: StateFlow<WardrobeSelectorUiState> = wardrobeRepository.getAll()
        .map { wardrobes ->
            WardrobeSelectorUiState(wardrobes = wardrobes, isLoading = false)
        }
        .catch { error ->
            emit(WardrobeSelectorUiState(isLoading = false, error = error.message))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WardrobeSelectorUiState())

    init {
        // Sync from remote on open
        viewModelScope.launch {
            wardrobeRepository.syncFromRemote()
        }
    }

    fun selectWardrobe(wardrobeId: String, onSelected: () -> Unit) {
        viewModelScope.launch {
            wardrobeRepository.setActive(wardrobeId)
            onSelected()
        }
    }
}
