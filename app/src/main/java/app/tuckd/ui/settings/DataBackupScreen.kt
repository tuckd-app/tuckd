package app.tuckd.ui.settings

import android.content.Intent
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.tuckd.data.repository.BackupRepository
import app.tuckd.data.repository.WardrobeRepository
import app.tuckd.R
import app.tuckd.ui.components.SettingsItem
import app.tuckd.ui.components.SettingsSectionTitle
import app.tuckd.ui.components.TuckdTopBar
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DataBackupUiState(
    val isExporting: Boolean = false,
    val isImporting: Boolean = false,
    val isClearingCache: Boolean = false,
    val message: String? = null
)

@HiltViewModel
class DataBackupViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val backupRepository: BackupRepository,
    private val wardrobeRepository: WardrobeRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DataBackupUiState())
    val uiState: StateFlow<DataBackupUiState> = _uiState

    fun export(onFileReady: (android.net.Uri) -> Unit) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isExporting = true)
            val wardrobeId = wardrobeRepository.getActiveId() ?: return@launch
            backupRepository.exportJson(wardrobeId)
                .onSuccess { uri ->
                    _uiState.value = _uiState.value.copy(isExporting = false)
                    onFileReady(uri)
                }
                .onFailure {
                    _uiState.value = _uiState.value.copy(isExporting = false,
                        message = context.getString(R.string.backup_export_error, it.message ?: context.getString(R.string.error_generic))
                    )
                }
        }
    }

    fun clearCache() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isClearingCache = true)
            backupRepository.clearPhotoCache()
                .onSuccess { bytes ->
                    val mb = bytes / (1024 * 1024)
                    _uiState.value = _uiState.value.copy(
                        isClearingCache = false,
                        message = context.getString(R.string.backup_cache_cleared, mb)
                    )
                }
                .onFailure {
                    _uiState.value = _uiState.value.copy(isClearingCache = false)
                }
        }
    }

    fun clearMessage() { _uiState.value = _uiState.value.copy(message = null) }
}

@Composable
fun DataBackupScreen(
    onNavigateBack: () -> Unit,
    viewModel: DataBackupViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.message) {
        uiState.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        topBar = { TuckdTopBar(title = stringResource(R.string.backup_title), onNavigateBack = onNavigateBack) },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            SettingsSectionTitle(stringResource(R.string.backup_section_backup))

            SettingsItem(
                icon = Icons.Default.FileDownload,
                title = stringResource(R.string.backup_export_title),
                subtitle = stringResource(R.string.backup_export_subtitle),
                onClick = {
                    viewModel.export { uri ->
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/json"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, context.getString(R.string.backup_export_chooser)))
                    }
                },
                trailing = if (uiState.isExporting) {
                    { CircularProgressIndicator(modifier = Modifier.size(24.dp)) }
                } else null
            )

            SettingsSectionTitle(stringResource(R.string.backup_section_storage))

            SettingsItem(
                icon = Icons.Default.DeleteSweep,
                title = stringResource(R.string.backup_clear_cache_title),
                subtitle = stringResource(R.string.backup_clear_cache_subtitle),
                onClick = viewModel::clearCache,
                trailing = if (uiState.isClearingCache) {
                    { CircularProgressIndicator(modifier = Modifier.size(24.dp)) }
                } else null
            )

            SettingsSectionTitle(stringResource(R.string.backup_section_sync))

            SettingsItem(
                icon = Icons.Default.Sync,
                title = stringResource(R.string.backup_sync_title),
                subtitle = stringResource(R.string.backup_sync_subtitle),
                onClick = { /* trigger sync */ }
            )
        }
    }
}
