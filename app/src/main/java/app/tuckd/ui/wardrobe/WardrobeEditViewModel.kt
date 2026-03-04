package app.tuckd.ui.wardrobe

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.tuckd.R
import app.tuckd.data.model.LimitCheckResult
import app.tuckd.data.model.WardrobeDefaults
import app.tuckd.data.repository.WardrobeRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WardrobeEditUiState(
    val name: String = "",
    val description: String = "",
    val icon: String = "👗",
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class WardrobeEditViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val wardrobeRepository: WardrobeRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(WardrobeEditUiState())
    val uiState: StateFlow<WardrobeEditUiState> = _uiState

    val iconOptions = WardrobeDefaults.WARDROBE_ICONS

    fun loadWardrobe(wardrobeId: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            wardrobeRepository.getById(wardrobeId)
                .onSuccess { wardrobe ->
                    _uiState.value = _uiState.value.copy(
                        name = wardrobe.name,
                        description = wardrobe.description,
                        icon = wardrobe.icon,
                        isLoading = false
                    )
                }
                .onFailure {
                    _uiState.value = _uiState.value.copy(isLoading = false, error = it.message)
                }
        }
    }

    fun onNameChange(name: String) { _uiState.value = _uiState.value.copy(name = name) }
    fun onDescriptionChange(desc: String) { _uiState.value = _uiState.value.copy(description = desc) }
    fun onIconChange(icon: String) { _uiState.value = _uiState.value.copy(icon = icon) }

    /**
     * @param onLimitReached вызывается вместо создания, если Free-пользователь достиг лимита гардеробов.
     *                       Caller должен навигировать на PaywallScreen(trigger = WARDROBE_LIMIT).
     */
    fun save(wardrobeId: String?, onSaved: () -> Unit, onLimitReached: () -> Unit = {}) {
        val state = _uiState.value
        if (state.name.isBlank()) {
            _uiState.value = state.copy(error = context.getString(R.string.wardrobe_name_required))
            return
        }
        viewModelScope.launch {
            _uiState.value = state.copy(isSaving = true)

            // Для создания нового гардероба проверяем лимит тарифа
            if (wardrobeId == null) {
                val limitCheck = wardrobeRepository.checkCreateLimit()
                if (limitCheck is LimitCheckResult.Blocked) {
                    _uiState.value = _uiState.value.copy(isSaving = false)
                    onLimitReached()
                    return@launch
                }
            }

            val result = if (wardrobeId != null) {
                wardrobeRepository.update(wardrobeId, state.name.trim(), state.description.trim(), state.icon)
            } else {
                wardrobeRepository.create(state.name.trim(), state.description.trim(), state.icon)
            }
            result
                .onSuccess { onSaved() }
                .onFailure { _uiState.value = _uiState.value.copy(isSaving = false, error = it.message) }
        }
    }

    fun clearError() { _uiState.value = _uiState.value.copy(error = null) }
}
