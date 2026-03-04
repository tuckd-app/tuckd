package app.tuckd.ui.wardrobe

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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.tuckd.R
import app.tuckd.data.model.MemberRole
import app.tuckd.data.model.Wardrobe
import app.tuckd.ui.components.EmptyState
import app.tuckd.ui.components.LoadingScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WardrobeSelectorScreen(
    onWardrobeSelected: () -> Unit,
    onCreateWardrobe: () -> Unit,
    onJoinWardrobe: (String?) -> Unit,
    viewModel: WardrobeSelectorViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showJoinCodeDialog by remember { mutableStateOf(false) }
    var joinCode by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text(stringResource(R.string.wardrobe_selector_title)) })
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onCreateWardrobe) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.wardrobe_create_btn))
            }
        }
    ) { padding ->
        when {
            uiState.isLoading -> LoadingScreen()
            uiState.wardrobes.isEmpty() -> {
                EmptyState(
                    icon = Icons.Default.Checkroom,
                    title = stringResource(R.string.wardrobe_selector_empty_title),
                    subtitle = stringResource(R.string.wardrobe_selector_empty_subtitle),
                    ctaText = stringResource(R.string.wardrobe_create_btn),
                    onCtaClick = onCreateWardrobe
                )
            }
            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(
                        top = padding.calculateTopPadding() + 8.dp,
                        bottom = padding.calculateBottomPadding() + 88.dp,
                        start = 16.dp,
                        end = 16.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(uiState.wardrobes) { wardrobe ->
                        WardrobeCard(
                            wardrobe = wardrobe,
                            onClick = {
                                viewModel.selectWardrobe(wardrobe.id, onWardrobeSelected)
                            }
                        )
                    }

                    item {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { showJoinCodeDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.PersonAdd, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.wardrobe_join_btn_label))
                        }
                    }
                }
            }
        }
    }

    if (showJoinCodeDialog) {
        AlertDialog(
            onDismissRequest = { showJoinCodeDialog = false },
            title = { Text(stringResource(R.string.onboarding_join_code_title)) },
            text = {
                OutlinedTextField(
                    value = joinCode,
                    onValueChange = { joinCode = it.uppercase().take(8) },
                    label = { Text(stringResource(R.string.wardrobe_join_code_label)) },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showJoinCodeDialog = false
                        onJoinWardrobe(joinCode.ifBlank { null })
                    },
                    enabled = joinCode.length >= 4
                ) { Text(stringResource(R.string.wardrobe_join_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    showJoinCodeDialog = false
                    joinCode = ""
                }) { Text(stringResource(R.string.btn_cancel)) }
            }
        )
    }
}

@Composable
private fun WardrobeCard(wardrobe: Wardrobe, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Wardrobe icon
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(wardrobe.icon.ifBlank { "👗" }, fontSize = 28.sp)
                }
            }

            Spacer(Modifier.width(16.dp))

            Column(Modifier.weight(1f)) {
                Text(
                    wardrobe.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (wardrobe.description.isNotBlank()) {
                    Text(
                        wardrobe.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.wardrobe_items_count, wardrobe.itemsCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (wardrobe.currentUserRole == MemberRole.OWNER) {
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                stringResource(R.string.wardrobe_role_owner),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
