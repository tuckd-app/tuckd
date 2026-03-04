package app.tuckd.ui.addedit

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.tuckd.R
import app.tuckd.data.model.ClothingItem
import app.tuckd.data.model.LimitCheckResult
import app.tuckd.data.model.WardrobeDefaults
import app.tuckd.data.repository.InventoryRepository
import app.tuckd.data.repository.SettingsRepository
import app.tuckd.data.repository.WardrobeRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.Instant
import java.util.UUID
import javax.inject.Inject

data class AddEditUiState(
    // Form fields
    val name: String = "",
    val itemType: String = "",
    val size: String = "",
    val location: String = "",
    val tags: List<String> = emptyList(),
    val notes: String = "",
    val season: String = "",
    val color: String = "",
    val brand: String = "",
    // Photos
    val existingPhotoUrls: List<String> = emptyList(),   // Already uploaded
    val newPhotoUris: List<Uri> = emptyList(),            // To be uploaded
    val photosToDelete: List<String> = emptyList(),       // To be removed
    // Suggestions
    val itemTypeSuggestions: List<String> = WardrobeDefaults.ITEM_TYPES,
    val sizeSuggestions: List<String> = WardrobeDefaults.CLOTHING_LETTER_SIZES,
    val locationSuggestions: List<String> = WardrobeDefaults.SUGGESTED_LOCATIONS,
    val tagSuggestions: List<String> = WardrobeDefaults.ALL_TAGS,
    // State
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val nameError: String? = null,
    val typeError: String? = null
)

@HiltViewModel
class AddEditViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val inventoryRepository: InventoryRepository,
    private val wardrobeRepository: WardrobeRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddEditUiState())
    val uiState: StateFlow<AddEditUiState> = _uiState

    private val _event = MutableSharedFlow<AddEditEvent>()
    val event: SharedFlow<AddEditEvent> = _event

    private var editingItemId: String? = null

    fun loadItem(itemId: String) {
        editingItemId = itemId
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            inventoryRepository.getItemById(itemId).first()?.let { item ->
                _uiState.value = _uiState.value.copy(
                    name = item.name,
                    itemType = item.itemType,
                    size = item.size,
                    location = item.location,
                    tags = item.tags,
                    notes = item.notes,
                    season = item.season,
                    color = item.color,
                    brand = item.brand,
                    existingPhotoUrls = item.photos.map { it.url },
                    sizeSuggestions = WardrobeDefaults.getSuggestedSizes(item.itemType),
                    isLoading = false
                )
            } ?: run {
                _uiState.value = _uiState.value.copy(isLoading = false)
            }
        }
    }

    // Field setters
    fun onNameChange(v: String) { _uiState.value = _uiState.value.copy(name = v, nameError = null) }
    fun onItemTypeChange(v: String) {
        _uiState.value = _uiState.value.copy(
            itemType = v,
            typeError = null,
            sizeSuggestions = WardrobeDefaults.getSuggestedSizes(v)
        )
    }
    fun onSizeChange(v: String) { _uiState.value = _uiState.value.copy(size = v) }
    fun onLocationChange(v: String) { _uiState.value = _uiState.value.copy(location = v) }
    fun onNotesChange(v: String) { _uiState.value = _uiState.value.copy(notes = v) }
    fun onSeasonChange(v: String) { _uiState.value = _uiState.value.copy(season = v) }
    fun onColorChange(v: String) { _uiState.value = _uiState.value.copy(color = v) }
    fun onBrandChange(v: String) { _uiState.value = _uiState.value.copy(brand = v) }

    fun addTag(tag: String) {
        val current = _uiState.value.tags
        if (tag.isNotBlank() && !current.contains(tag)) {
            _uiState.value = _uiState.value.copy(tags = current + tag)
        }
    }

    fun removeTag(tag: String) {
        _uiState.value = _uiState.value.copy(tags = _uiState.value.tags - tag)
    }

    fun addPhoto(uri: Uri) {
        val state = _uiState.value
        val totalPhotos = state.existingPhotoUrls.size + state.newPhotoUris.size
        if (totalPhotos >= 3) {
            viewModelScope.launch { _event.emit(AddEditEvent.PhotoLimitReached) }
            return
        }
        _uiState.value = state.copy(newPhotoUris = state.newPhotoUris + uri)
    }

    fun removeExistingPhoto(url: String) {
        _uiState.value = _uiState.value.copy(
            existingPhotoUrls = _uiState.value.existingPhotoUrls - url,
            photosToDelete = _uiState.value.photosToDelete + url
        )
    }

    fun removeNewPhoto(uri: Uri) {
        _uiState.value = _uiState.value.copy(
            newPhotoUris = _uiState.value.newPhotoUris - uri
        )
    }

    fun save() {
        val state = _uiState.value
        val nameError = if (state.name.isBlank()) context.getString(R.string.addedit_name_required) else null
        val typeError = if (state.itemType.isBlank()) context.getString(R.string.addedit_type_required) else null

        if (nameError != null || typeError != null) {
            _uiState.value = state.copy(nameError = nameError, typeError = typeError)
            return
        }

        viewModelScope.launch {
            val activeWardrobeId = wardrobeRepository.getActiveId() ?: run {
                _event.emit(AddEditEvent.Error(context.getString(R.string.addedit_no_active_wardrobe)))
                return@launch
            }

            // Check limits for new items
            if (editingItemId == null) {
                val limitCheck = inventoryRepository.checkAddItemLimit(activeWardrobeId)
                if (limitCheck is LimitCheckResult.Blocked) {
                    _event.emit(AddEditEvent.LimitReached(limitCheck.limitType))
                    return@launch
                }
            }

            _uiState.value = state.copy(isSaving = true)
            val now = Instant.now().toString()
            val item = ClothingItem(
                id = editingItemId ?: UUID.randomUUID().toString(),
                wardrobeId = activeWardrobeId,
                createdBy = "",
                name = state.name.trim(),
                itemType = state.itemType.trim(),
                size = state.size.trim(),
                location = state.location.trim(),
                tags = state.tags,
                notes = state.notes.trim(),
                season = state.season.trim(),
                color = state.color.trim(),
                brand = state.brand.trim(),
                isArchived = false,
                archivedAt = null,
                createdAt = now,
                updatedAt = now
            )

            val result = if (editingItemId != null) {
                inventoryRepository.updateItem(item, state.newPhotoUris, state.photosToDelete)
                    .map { editingItemId!! }
            } else {
                inventoryRepository.addItem(item, state.newPhotoUris)
            }

            result
                .onSuccess { _event.emit(AddEditEvent.Saved) }
                .onFailure {
                    _uiState.value = _uiState.value.copy(isSaving = false)
                    _event.emit(AddEditEvent.Error(it.message ?: context.getString(R.string.addedit_save_error)))
                }
        }
    }
}

sealed class AddEditEvent {
    object Saved : AddEditEvent()
    object PhotoLimitReached : AddEditEvent()
    data class LimitReached(val limitType: app.tuckd.data.model.LimitType) : AddEditEvent()
    data class Error(val message: String) : AddEditEvent()
}
