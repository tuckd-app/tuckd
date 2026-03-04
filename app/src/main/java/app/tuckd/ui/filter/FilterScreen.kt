package app.tuckd.ui.filter

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.tuckd.R
import app.tuckd.data.model.WardrobeDefaults
import app.tuckd.ui.components.TuckdTopBar

@Composable
fun FilterScreen(
    onNavigateBack: () -> Unit,
    viewModel: FilterViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TuckdTopBar(
                title = stringResource(R.string.filter_title),
                onNavigateBack = onNavigateBack,
                actions = {
                    if (state.hasActiveFilters) {
                        TextButton(onClick = viewModel::resetFilters) {
                            Text(stringResource(R.string.filter_reset))
                        }
                    }
                }
            )
        },
        bottomBar = {
            Surface(shadowElevation = 8.dp) {
                Button(
                    onClick = onNavigateBack,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .height(56.dp)
                ) {
                    Text(stringResource(R.string.filter_apply))
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Item Types
            FilterSection(
                title = stringResource(R.string.filter_item_type),
                options = state.availableItemTypes.ifEmpty { WardrobeDefaults.ITEM_TYPES },
                selected = state.selectedItemTypes,
                onToggle = viewModel::toggleItemType
            )

            // Locations
            if (state.availableLocations.isNotEmpty()) {
                FilterSection(
                    title = stringResource(R.string.filter_location),
                    options = state.availableLocations,
                    selected = state.selectedLocations,
                    onToggle = viewModel::toggleLocation
                )
            }

            // Sizes
            if (state.availableSizes.isNotEmpty()) {
                FilterSection(
                    title = stringResource(R.string.filter_size),
                    options = state.availableSizes,
                    selected = state.selectedSizes,
                    onToggle = viewModel::toggleSize
                )
            }

            // Season / Occasion tags
            FilterSection(
                title = stringResource(R.string.filter_tags),
                options = WardrobeDefaults.ALL_TAGS,
                selected = state.selectedTags,
                onToggle = viewModel::toggleTag
            )

            // Show archived toggle
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.filter_show_archived), Modifier.weight(1f))
                Switch(
                    checked = state.showArchived,
                    onCheckedChange = { viewModel.toggleShowArchived() }
                )
            }
        }
    }
}

@Composable
private fun FilterSection(
    title: String,
    options: List<String>,
    selected: Set<String>,
    onToggle: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(options) { option ->
                FilterChip(
                    selected = option in selected,
                    onClick = { onToggle(option) },
                    label = { Text(option, style = MaterialTheme.typography.bodySmall) },
                    leadingIcon = if (option in selected) {
                        { Icon(Icons.Default.Check, contentDescription = null,
                            modifier = Modifier.size(16.dp)) }
                    } else null
                )
            }
        }
    }
}
