package app.tuckd.ui.detail

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.tuckd.data.model.ClothingItem
import app.tuckd.R
import app.tuckd.ui.components.ConfirmDialog
import app.tuckd.ui.components.ErrorScreen
import app.tuckd.ui.components.LoadingScreen
import app.tuckd.ui.components.TuckdTopBar
import coil.compose.AsyncImage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    itemId: String,
    onNavigateBack: () -> Unit,
    onEditClick: () -> Unit,
    viewModel: DetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showDeleteDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(itemId) { viewModel.loadItem(itemId) }

    val archivedMsg = stringResource(R.string.detail_archived_msg)

    LaunchedEffect(Unit) {
        viewModel.event.collect { event ->
            when (event) {
                is DetailEvent.Archived -> {
                    snackbarHostState.showSnackbar(archivedMsg)
                    onNavigateBack()
                }
                is DetailEvent.Deleted -> onNavigateBack()
                is DetailEvent.ConfirmDelete -> showDeleteDialog = true
                is DetailEvent.Error -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    if (showDeleteDialog) {
        ConfirmDialog(
            title = stringResource(R.string.detail_delete_title),
            message = stringResource(R.string.detail_delete_message),
            onConfirm = { showDeleteDialog = false; viewModel.deleteItem(true) },
            onDismiss = { showDeleteDialog = false }
        )
    }

    Scaffold(
        topBar = {
            TuckdTopBar(
                title = "",
                onNavigateBack = onNavigateBack,
                actions = {
                    IconButton(onClick = onEditClick) {
                        Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.cd_edit))
                    }
                    var menuExpanded by remember { mutableStateOf(false) }
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.cd_more_menu))
                        }
                        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.detail_menu_archive)) },
                                onClick = { menuExpanded = false; viewModel.archiveItem() },
                                leadingIcon = { Icon(Icons.Default.Inventory, contentDescription = null) }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.detail_menu_delete), color = MaterialTheme.colorScheme.error) },
                                onClick = { menuExpanded = false; viewModel.deleteItem(false) },
                                leadingIcon = {
                                    Icon(Icons.Default.Delete, contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error)
                                }
                            )
                        }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        when (val state = uiState) {
            is DetailUiState.Loading -> LoadingScreen()
            is DetailUiState.Error -> ErrorScreen(state.message, onRetry = { viewModel.loadItem(itemId) })
            is DetailUiState.Success -> ItemDetailContent(
                item = state.item,
                modifier = Modifier.padding(padding)
            )
        }
    }
}

@Composable
private fun ItemDetailContent(item: ClothingItem, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        // Photo carousel
        if (item.photos.isNotEmpty()) {
            val pagerState = rememberPagerState { item.photos.size }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
            ) {
                HorizontalPager(state = pagerState) { page ->
                    AsyncImage(
                        model = item.photos[page].url,
                        contentDescription = item.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                // Page indicator
                if (item.photos.size > 1) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        repeat(item.photos.size) { index ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (pagerState.currentPage == index)
                                    MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                                modifier = Modifier.size(if (pagerState.currentPage == index) 8.dp else 6.dp)
                            ) {}
                        }
                    }
                }
            }
        } else {
            // Placeholder
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.Checkroom,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    )
                }
            }
        }

        // Details
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(item.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

            // Type & Size
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                if (item.itemType.isNotBlank()) InfoChip(label = stringResource(R.string.detail_type_label), value = item.itemType)
                if (item.size.isNotBlank()) InfoChip(label = stringResource(R.string.detail_size_label), value = item.size)
            }

            // Location
            if (item.location.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocationOn, contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(item.location, style = MaterialTheme.typography.bodyMedium)
                }
            }

            // Season / Color / Brand
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (item.season.isNotBlank()) DetailRow(stringResource(R.string.detail_season_label), item.season)
                if (item.color.isNotBlank()) DetailRow(stringResource(R.string.detail_color_label), item.color)
                if (item.brand.isNotBlank()) DetailRow(stringResource(R.string.detail_brand_label), item.brand)
            }

            // Tags
            if (item.tags.isNotEmpty()) {
                Text(stringResource(R.string.detail_tags_label), style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item.tags.take(6).forEach { tag ->
                        AssistChip(onClick = {}, label = { Text(tag, style = MaterialTheme.typography.bodySmall) })
                    }
                }
            }

            // Notes
            if (item.notes.isNotBlank()) {
                Text(stringResource(R.string.detail_notes_label), style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        item.notes,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.fillMaxWidth().padding(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoChip(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(label, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f))
            Text(value, style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row {
        Text(
            "$label: ",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(80.dp)
        )
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}
