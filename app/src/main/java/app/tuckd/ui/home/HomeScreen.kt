package app.tuckd.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.tuckd.data.model.ClothingItem
import app.tuckd.data.model.ViewMode
import app.tuckd.navigation.PaywallTrigger
import app.tuckd.ui.components.EmptyState
import app.tuckd.ui.components.LoadingScreen
import app.tuckd.ui.components.OfflineBanner
import app.tuckd.R
import coil.compose.AsyncImage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onItemClick: (String) -> Unit,
    onAddClick: () -> Unit,
    onArchiveClick: () -> Unit,
    onFiltersClick: () -> Unit,
    onMembersClick: (String) -> Unit,
    onSettingsClick: () -> Unit,
    onPaywallTrigger: (PaywallTrigger) -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(uiState.activeWardrobe?.name ?: "Tuckd")
                    },
                    actions = {
                        // View mode toggle
                        IconButton(onClick = viewModel::toggleViewMode) {
                            Icon(
                                if (uiState.viewMode == ViewMode.GRID) Icons.Default.ViewList
                                else Icons.Default.GridView,
                                contentDescription = stringResource(R.string.cd_toggle_view)
                            )
                        }
                        // Members
                        uiState.activeWardrobe?.let { wardrobe ->
                            IconButton(onClick = { onMembersClick(wardrobe.id) }) {
                                Icon(Icons.Default.Group, contentDescription = stringResource(R.string.cd_members))
                            }
                        }
                        // Archive
                        IconButton(onClick = onArchiveClick) {
                            Icon(Icons.Default.Inventory, contentDescription = stringResource(R.string.cd_archive))
                        }
                        // Settings
                        IconButton(onClick = onSettingsClick) {
                            Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.cd_settings))
                        }
                    }
                )
                // Search bar
                SearchBar(
                    query = uiState.searchQuery,
                    onQueryChange = viewModel::onSearchQueryChange,
                    onClearSearch = viewModel::clearSearch,
                    onFiltersClick = onFiltersClick
                )
            }
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddClick) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.cd_add_item))
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            OfflineBanner(isVisible = uiState.isOffline)

            when {
                uiState.isLoading -> LoadingScreen()
                uiState.items.isEmpty() && uiState.searchQuery.isBlank() -> {
                    EmptyState(
                        icon = Icons.Default.Checkroom,
                        title = stringResource(R.string.home_empty_title),
                        subtitle = stringResource(R.string.home_empty_subtitle),
                        ctaText = stringResource(R.string.home_empty_cta),
                        onCtaClick = onAddClick
                    )
                }
                uiState.items.isEmpty() -> {
                    EmptyState(
                        icon = Icons.Default.SearchOff,
                        title = stringResource(R.string.home_no_results_title),
                        subtitle = stringResource(R.string.home_no_results_subtitle)
                    )
                }
                uiState.viewMode == ViewMode.GRID -> {
                    ItemGrid(items = uiState.items, onItemClick = onItemClick)
                }
                else -> {
                    ItemList(items = uiState.items, onItemClick = onItemClick)
                }
            }
        }
    }
}

@Composable
private fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onFiltersClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.weight(1f),
            placeholder = { Text(stringResource(R.string.home_search_placeholder)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotBlank()) {
                    IconButton(onClick = onClearSearch) {
                        Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.cd_search_clear))
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )
        Spacer(Modifier.width(8.dp))
        IconButton(onClick = onFiltersClick) {
            Icon(Icons.Default.FilterList, contentDescription = stringResource(R.string.cd_filters))
        }
    }
}

@Composable
private fun ItemGrid(items: List<ClothingItem>, onItemClick: (String) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(items) { item ->
            ItemGridCard(item = item, onClick = { onItemClick(item.id) })
        }
    }
}

@Composable
private fun ItemList(items: List<ClothingItem>, onItemClick: (String) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
        items(items) { item ->
            ItemListRow(item = item, onClick = { onItemClick(item.id) })
            HorizontalDivider()
        }
    }
}

@Composable
private fun ItemGridCard(item: ClothingItem, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column {
            // Photo
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
            ) {
                if (item.mainPhotoUrl != null) {
                    AsyncImage(
                        model = item.mainPhotoUrl,
                        contentDescription = item.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Checkroom,
                                contentDescription = null,
                                modifier = Modifier.size(40.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                            )
                        }
                    }
                }
            }
            // Info
            Column(Modifier.padding(12.dp)) {
                Text(
                    item.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (item.itemType.isNotBlank()) {
                    Text(
                        "${item.itemType}${if (item.size.isNotBlank()) " · ${item.size}" else ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                if (item.location.isNotBlank()) {
                    Text(
                        item.location,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun ItemListRow(item: ClothingItem, onClick: () -> Unit) {
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(8.dp))
            ) {
                if (item.mainPhotoUrl != null) {
                    AsyncImage(
                        model = item.mainPhotoUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Checkroom,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                            )
                        }
                    }
                }
            }
        },
        headlineContent = { Text(item.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        supportingContent = {
            Text(
                listOfNotNull(
                    item.itemType.ifBlank { null },
                    item.size.ifBlank { null },
                    item.location.ifBlank { null }
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        trailingContent = {
            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            )
        }
    )
}
