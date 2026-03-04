package app.tuckd.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.tuckd.data.model.AppPreferences
import app.tuckd.data.model.AppTheme
import app.tuckd.data.model.ViewMode
import app.tuckd.data.repository.SettingsRepository
import app.tuckd.R
import app.tuckd.ui.components.SettingsItem
import app.tuckd.ui.components.SettingsSectionTitle
import app.tuckd.ui.components.TuckdTopBar
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PreferencesViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    val preferences: StateFlow<AppPreferences> = settingsRepository.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppPreferences())

    fun setTheme(theme: AppTheme) = viewModelScope.launch { settingsRepository.setTheme(theme) }
    fun setViewMode(mode: ViewMode) = viewModelScope.launch { settingsRepository.setDefaultViewMode(mode) }
    fun setConfirmDelete(confirm: Boolean) = viewModelScope.launch { settingsRepository.setConfirmBeforeDelete(confirm) }
    fun setReviewOptOut(optOut: Boolean) = viewModelScope.launch { settingsRepository.setReviewPromptOptOut(optOut) }
}

@Composable
fun PreferencesScreen(
    onNavigateBack: () -> Unit,
    viewModel: PreferencesViewModel = hiltViewModel()
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    var showThemeDialog by remember { mutableStateOf(false) }
    var showViewModeDialog by remember { mutableStateOf(false) }

    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            title = { Text(stringResource(R.string.dialog_theme_title)) },
            text = {
                Column {
                    listOf(AppTheme.SYSTEM to stringResource(R.string.prefs_theme_system), AppTheme.LIGHT to stringResource(R.string.prefs_theme_light), AppTheme.DARK to stringResource(R.string.prefs_theme_dark))
                        .forEach { (theme, label) ->
                            Row {
                                RadioButton(
                                    selected = prefs.theme == theme,
                                    onClick = { viewModel.setTheme(theme); showThemeDialog = false }
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(label, modifier = Modifier.padding(top = 12.dp))
                            }
                        }
                }
            },
            confirmButton = { TextButton(onClick = { showThemeDialog = false }) { Text(stringResource(R.string.btn_cancel)) } }
        )
    }

    if (showViewModeDialog) {
        AlertDialog(
            onDismissRequest = { showViewModeDialog = false },
            title = { Text(stringResource(R.string.dialog_view_mode_title)) },
            text = {
                Column {
                    listOf(ViewMode.GRID to stringResource(R.string.prefs_view_grid), ViewMode.LIST to stringResource(R.string.prefs_view_list)).forEach { (mode, label) ->
                        Row {
                            RadioButton(
                                selected = prefs.defaultViewMode == mode,
                                onClick = { viewModel.setViewMode(mode); showViewModeDialog = false }
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(label, modifier = Modifier.padding(top = 12.dp))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showViewModeDialog = false }) { Text(stringResource(R.string.btn_cancel)) } }
        )
    }

    Scaffold(
        topBar = { TuckdTopBar(title = stringResource(R.string.prefs_title), onNavigateBack = onNavigateBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            SettingsSectionTitle(stringResource(R.string.prefs_section_appearance))

            SettingsItem(
                icon = Icons.Default.DarkMode,
                title = stringResource(R.string.prefs_theme_title),
                subtitle = when (prefs.theme) {
                    AppTheme.SYSTEM -> stringResource(R.string.prefs_theme_system)
                    AppTheme.LIGHT -> stringResource(R.string.prefs_theme_light)
                    AppTheme.DARK -> stringResource(R.string.prefs_theme_dark)
                },
                onClick = { showThemeDialog = true }
            )

            SettingsItem(
                icon = Icons.Default.GridView,
                title = stringResource(R.string.prefs_view_mode_title),
                subtitle = if (prefs.defaultViewMode == ViewMode.GRID) stringResource(R.string.prefs_view_grid) else stringResource(R.string.prefs_view_list),
                onClick = { showViewModeDialog = true }
            )

            SettingsSectionTitle(stringResource(R.string.prefs_section_behavior))

            ListItem(
                headlineContent = { Text(stringResource(R.string.prefs_confirm_delete_title)) },
                supportingContent = { Text(stringResource(R.string.prefs_confirm_delete_subtitle)) },
                leadingContent = { Icon(Icons.Default.VerifiedUser, contentDescription = null) },
                trailingContent = {
                    Switch(
                        checked = prefs.confirmBeforeDelete,
                        onCheckedChange = viewModel::setConfirmDelete
                    )
                }
            )

            ListItem(
                headlineContent = { Text(stringResource(R.string.prefs_review_title)) },
                supportingContent = { Text(stringResource(R.string.prefs_review_subtitle)) },
                leadingContent = { Icon(Icons.Default.StarOutline, contentDescription = null) },
                trailingContent = {
                    Switch(
                        checked = prefs.reviewPromptOptOut,
                        onCheckedChange = viewModel::setReviewOptOut
                    )
                }
            )
        }
    }
}
