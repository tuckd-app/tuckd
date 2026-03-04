package app.tuckd.ui.archive

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.tuckd.data.model.ClothingItem
import app.tuckd.R
import app.tuckd.ui.components.ConfirmDialog
import app.tuckd.ui.components.EmptyState
import app.tuckd.ui.components.LoadingScreen
import app.tuckd.ui.components.TuckdTopBar
import coil.compose.AsyncImage

@Composable
fun ArchiveScreen(
    onNavigateBack: () -> Unit,
    onItemClick: (String) -> Unit,
    viewModel: ArchiveViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var itemToDelete by remember { mutableStateOf<String?>(null) }

    if (itemToDelete != null) {
        ConfirmDialog(
            title = stringResource(R.string.archive_delete_title),
            message = stringResource(R.string.archive_delete_message),
            onConfirm = {
                viewModel.deleteItem(itemToDelete!!)
                itemToDelete = null
            },
            onDismiss = { itemToDelete = null }
        )
    }

    Scaffold(
        topBar = {
            TuckdTopBar(
                title = stringResource(R.string.archive_title),
                onNavigateBack = onNavigateBack
            )
        }
    ) { padding ->
        when {
            uiState.isLoading -> LoadingScreen()
            uiState.items.isEmpty() -> EmptyState(
                icon = Icons.Default.Inventory,
                title = stringResource(R.string.archive_empty_title),
                subtitle = stringResource(R.string.archive_empty_subtitle)
            )
            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(
                        top = padding.calculateTopPadding() + 8.dp,
                        bottom = 16.dp
                    )
                ) {
                    items(uiState.items) { item ->
                        ArchiveItemRow(
                            item = item,
                            onItemClick = { onItemClick(item.id) },
                            onUnarchive = { viewModel.unarchiveItem(item.id) },
                            onDelete = { itemToDelete = item.id }
                        )
                        HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ArchiveItemRow(
    item: ClothingItem,
    onItemClick: () -> Unit,
    onUnarchive: () -> Unit,
    onDelete: () -> Unit
) {
    ListItem(
        modifier = Modifier.clickable(onClick = onItemClick),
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
        headlineContent = { Text(item.name) },
        supportingContent = {
            Text(
                listOfNotNull(item.itemType.ifBlank { null }, item.size.ifBlank { null }).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        trailingContent = {
            Row {
                // Restore
                IconButton(onClick = onUnarchive) {
                    Icon(Icons.Default.Unarchive, contentDescription = stringResource(R.string.cd_unarchive),
                        tint = MaterialTheme.colorScheme.primary)
                }
                // Delete permanently
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.DeleteForever, contentDescription = stringResource(R.string.cd_delete_forever),
                        tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    )
}
