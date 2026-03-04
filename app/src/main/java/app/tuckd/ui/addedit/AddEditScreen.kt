package app.tuckd.ui.addedit

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.tuckd.R
import app.tuckd.data.model.LimitType
import app.tuckd.navigation.PaywallTrigger
import app.tuckd.ui.components.LoadingScreen
import app.tuckd.ui.components.TuckdTopBar
import coil.compose.AsyncImage

@Composable
fun AddEditScreen(
    itemId: String?,
    onNavigateBack: () -> Unit,
    onPaywallRequired: (PaywallTrigger) -> Unit,
    viewModel: AddEditViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showPhotoSourcePicker by remember { mutableStateOf(false) }

    LaunchedEffect(itemId) { itemId?.let { viewModel.loadItem(it) } }

    val photoLimitMsg = stringResource(R.string.addedit_photo_limit_msg)

    LaunchedEffect(Unit) {
        viewModel.event.collect { event ->
            when (event) {
                is AddEditEvent.Saved -> onNavigateBack()
                is AddEditEvent.PhotoLimitReached -> {
                    snackbarHostState.showSnackbar(photoLimitMsg)
                }
                is AddEditEvent.LimitReached -> {
                    when (event.limitType) {
                        LimitType.MAX_ITEMS -> onPaywallRequired(PaywallTrigger.ITEM_LIMIT)
                        LimitType.MAX_PHOTOS_PER_ITEM -> onPaywallRequired(PaywallTrigger.PHOTO_LIMIT)
                        else -> onPaywallRequired(PaywallTrigger.MANUAL)
                    }
                }
                is AddEditEvent.Error -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    // Photo pickers
    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri -> uri?.let { viewModel.addPhoto(it) } }

    Scaffold(
        topBar = {
            TuckdTopBar(
                title = if (itemId != null) stringResource(R.string.addedit_edit_title) else stringResource(R.string.addedit_add_title),
                onNavigateBack = onNavigateBack
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = viewModel::save,
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                if (uiState.isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(Icons.Default.Check, contentDescription = stringResource(R.string.cd_save))
                }
            }
        }
    ) { padding ->
        if (uiState.isLoading) {
            LoadingScreen()
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // ─ Photos ─────────────────────────────────────────────────────
                Text(stringResource(R.string.addedit_photos_label), style = MaterialTheme.typography.labelLarge)
                PhotoSection(
                    existingUrls = uiState.existingPhotoUrls,
                    newUris = uiState.newPhotoUris,
                    onAddPhoto = { galleryLauncher.launch("image/*") },
                    onRemoveExisting = viewModel::removeExistingPhoto,
                    onRemoveNew = viewModel::removeNewPhoto
                )

                HorizontalDivider()

                // ─ Name ────────────────────────────────────────────────────────
                OutlinedTextField(
                    value = uiState.name,
                    onValueChange = viewModel::onNameChange,
                    label = { Text(stringResource(R.string.addedit_name_label)) },
                    placeholder = { Text(stringResource(R.string.addedit_name_placeholder)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    isError = uiState.nameError != null,
                    supportingText = uiState.nameError?.let { { Text(it) } }
                )

                // ─ Type ────────────────────────────────────────────────────────
                AutocompleteField(
                    value = uiState.itemType,
                    onValueChange = viewModel::onItemTypeChange,
                    label = stringResource(R.string.addedit_type_label),
                    suggestions = uiState.itemTypeSuggestions,
                    isError = uiState.typeError != null,
                    errorText = uiState.typeError
                )

                // ─ Size ────────────────────────────────────────────────────────
                ChipSelector(
                    label = stringResource(R.string.addedit_size_label),
                    options = uiState.sizeSuggestions.take(10),
                    selected = uiState.size,
                    onSelect = viewModel::onSizeChange,
                    customValue = uiState.size,
                    onCustomChange = viewModel::onSizeChange
                )

                // ─ Location ───────────────────────────────────────────────────
                AutocompleteField(
                    value = uiState.location,
                    onValueChange = viewModel::onLocationChange,
                    label = stringResource(R.string.addedit_location_label),
                    suggestions = uiState.locationSuggestions
                )

                // ─ Season ─────────────────────────────────────────────────────
                ChipSelector(
                    label = stringResource(R.string.addedit_season_label),
                    options = listOf(stringResource(R.string.season_winter), stringResource(R.string.season_spring), stringResource(R.string.season_summer), stringResource(R.string.season_fall), stringResource(R.string.season_all)),
                    selected = uiState.season,
                    onSelect = { viewModel.onSeasonChange(if (it == uiState.season) "" else it) }
                )

                // ─ Tags ───────────────────────────────────────────────────────
                TagsSection(
                    tags = uiState.tags,
                    suggestions = uiState.tagSuggestions,
                    onAddTag = viewModel::addTag,
                    onRemoveTag = viewModel::removeTag
                )

                // ─ Color / Brand ──────────────────────────────────────────────
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = uiState.color,
                        onValueChange = viewModel::onColorChange,
                        label = { Text(stringResource(R.string.addedit_color_label)) },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = uiState.brand,
                        onValueChange = viewModel::onBrandChange,
                        label = { Text(stringResource(R.string.addedit_brand_label)) },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                // ─ Notes ──────────────────────────────────────────────────────
                OutlinedTextField(
                    value = uiState.notes,
                    onValueChange = viewModel::onNotesChange,
                    label = { Text(stringResource(R.string.addedit_notes_label)) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 6
                )

                Spacer(Modifier.height(80.dp)) // FAB space
            }
        }
    }
}

@Composable
private fun PhotoSection(
    existingUrls: List<String>,
    newUris: List<Uri>,
    onAddPhoto: () -> Unit,
    onRemoveExisting: (String) -> Unit,
    onRemoveNew: (Uri) -> Unit
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(existingUrls) { url ->
            PhotoThumbnail(
                model = url,
                onRemove = { onRemoveExisting(url) }
            )
        }
        items(newUris) { uri ->
            PhotoThumbnail(
                model = uri,
                onRemove = { onRemoveNew(uri) }
            )
        }
        if (existingUrls.size + newUris.size < 3) {
            item {
                AddPhotoButton(onClick = onAddPhoto)
            }
        }
    }
}

@Composable
private fun PhotoThumbnail(model: Any, onRemove: () -> Unit) {
    Box(modifier = Modifier.size(80.dp)) {
        AsyncImage(
            model = model,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(8.dp))
        )
        // Remove button
        IconButton(
            onClick = onRemove,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(24.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.error
            ) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = stringResource(R.string.cd_remove_photo),
                    tint = MaterialTheme.colorScheme.onError,
                    modifier = Modifier.padding(2.dp).size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun AddPhotoButton(onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .size(80.dp)
            .clickable(onClick = onClick)
            .border(
                2.dp,
                MaterialTheme.colorScheme.outline,
                RoundedCornerShape(8.dp)
            ),
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Box(contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.AddAPhoto, contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(stringResource(R.string.addedit_photo_btn), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AutocompleteField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    suggestions: List<String>,
    isError: Boolean = false,
    errorText: String? = null
) {
    var expanded by remember { mutableStateOf(false) }
    val filtered = suggestions.filter { it.contains(value, ignoreCase = true) }.take(5)

    ExposedDropdownMenuBox(
        expanded = expanded && filtered.isNotEmpty(),
        onExpandedChange = { expanded = it }
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = { onValueChange(it); expanded = true },
            label = { Text(label) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(),
            singleLine = true,
            isError = isError,
            supportingText = errorText?.let { { Text(it) } }
        )
        ExposedDropdownMenu(
            expanded = expanded && filtered.isNotEmpty(),
            onDismissRequest = { expanded = false }
        ) {
            filtered.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = { onValueChange(option); expanded = false }
                )
            }
        }
    }
}

@Composable
private fun ChipSelector(
    label: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    customValue: String = "",
    onCustomChange: ((String) -> Unit)? = null
) {
    Column {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(4.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(options) { option ->
                FilterChip(
                    selected = option == selected,
                    onClick = { onSelect(option) },
                    label = { Text(option, style = MaterialTheme.typography.bodySmall) }
                )
            }
        }
    }
}

@Composable
private fun TagsSection(
    tags: List<String>,
    suggestions: List<String>,
    onAddTag: (String) -> Unit,
    onRemoveTag: (String) -> Unit
) {
    var tagInput by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.addedit_tags_label), style = MaterialTheme.typography.labelLarge)

        // Current tags
        if (tags.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(tags) { tag ->
                    InputChip(
                        selected = true,
                        onClick = { onRemoveTag(tag) },
                        label = { Text(tag, style = MaterialTheme.typography.bodySmall) },
                        trailingIcon = { Icon(Icons.Default.Close, contentDescription = stringResource(R.string.cd_remove_tag),
                            modifier = Modifier.size(14.dp)) }
                    )
                }
            }
        }

        // Suggestions
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(suggestions.filter { it !in tags }.take(8)) { suggestion ->
                SuggestionChip(
                    onClick = { onAddTag(suggestion) },
                    label = { Text(suggestion, style = MaterialTheme.typography.bodySmall) }
                )
            }
        }
    }
}
