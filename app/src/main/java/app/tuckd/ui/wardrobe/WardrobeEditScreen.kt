package app.tuckd.ui.wardrobe

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import app.tuckd.ui.components.TuckdTopBar

@Composable
fun WardrobeEditScreen(
    wardrobeId: String?,
    onNavigateBack: () -> Unit,
    onSaved: () -> Unit,
    onWardrobeLimitReached: () -> Unit = {},
    viewModel: WardrobeEditViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(wardrobeId) {
        if (wardrobeId != null) viewModel.loadWardrobe(wardrobeId)
    }

    LaunchedEffect(uiState.error) {
        uiState.error?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    Scaffold(
        topBar = {
            TuckdTopBar(
                title = if (wardrobeId != null) stringResource(R.string.wardrobe_edit_title) else stringResource(R.string.wardrobe_new_title),
                onNavigateBack = onNavigateBack
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Icon selector
            Text(stringResource(R.string.wardrobe_icon_label), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(viewModel.iconOptions) { icon ->
                    val isSelected = icon == uiState.icon
                    Surface(
                        modifier = Modifier
                            .size(56.dp)
                            .clickable { viewModel.onIconChange(icon) }
                            .then(
                                if (isSelected) Modifier.border(
                                    2.dp,
                                    MaterialTheme.colorScheme.primary,
                                    RoundedCornerShape(12.dp)
                                ) else Modifier
                            ),
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(icon, fontSize = 24.sp)
                        }
                    }
                }
            }

            // Name
            OutlinedTextField(
                value = uiState.name,
                onValueChange = viewModel::onNameChange,
                label = { Text(stringResource(R.string.wardrobe_name_label)) },
                placeholder = { Text(stringResource(R.string.wardrobe_name_placeholder)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            // Description
            OutlinedTextField(
                value = uiState.description,
                onValueChange = viewModel::onDescriptionChange,
                label = { Text(stringResource(R.string.wardrobe_desc_label)) },
                placeholder = { Text(stringResource(R.string.wardrobe_desc_placeholder)) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                maxLines = 4
            )

            Spacer(Modifier.height(8.dp))

            // Save button
            Button(
                onClick = { viewModel.save(wardrobeId, onSaved, onWardrobeLimitReached) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                enabled = !uiState.isSaving
            ) {
                if (uiState.isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text(if (wardrobeId != null) stringResource(R.string.wardrobe_save_btn) else stringResource(R.string.wardrobe_create_btn))
                }
            }
        }
    }
}
