package app.tuckd.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.tuckd.data.model.Plan
import app.tuckd.R
import app.tuckd.ui.components.PremiumBadge
import app.tuckd.ui.components.SettingsItem
import app.tuckd.ui.components.SettingsSectionTitle
import app.tuckd.ui.components.TuckdTopBar

@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onProfileClick: () -> Unit,
    onDataClick: () -> Unit,
    onPreferencesClick: () -> Unit,
    onHelpClick: () -> Unit,
    onLegalClick: () -> Unit,
    onSubscriptionClick: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = { TuckdTopBar(title = stringResource(R.string.settings_title), onNavigateBack = onNavigateBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
        ) {
            // ─ Account ────────────────────────────────────────────────────────
            SettingsSectionTitle(stringResource(R.string.settings_section_account))

            SettingsItem(
                icon = Icons.Default.Person,
                title = uiState.user?.displayName ?: stringResource(R.string.settings_profile_default),
                subtitle = uiState.user?.email,
                onClick = onProfileClick
            )

            SettingsItem(
                icon = Icons.Default.Star,
                title = stringResource(R.string.settings_subscription_title),
                subtitle = if (uiState.entitlement.isPremium) stringResource(R.string.settings_subscription_premium)
                else if (uiState.entitlement.isTrial) stringResource(R.string.settings_subscription_trial)
                else stringResource(R.string.settings_subscription_free),
                onClick = onSubscriptionClick,
                trailing = if (uiState.entitlement.isPremium) {
                    { PremiumBadge() }
                } else null
            )

            // ─ Data ──────────────────────────────────────────────────────────
            SettingsSectionTitle(stringResource(R.string.settings_section_data))

            SettingsItem(
                icon = Icons.Default.CloudUpload,
                title = stringResource(R.string.settings_data_title),
                subtitle = stringResource(R.string.settings_data_subtitle),
                onClick = onDataClick
            )

            // ─ Preferences ───────────────────────────────────────────────────
            SettingsSectionTitle(stringResource(R.string.settings_section_app))

            SettingsItem(
                icon = Icons.Default.Tune,
                title = stringResource(R.string.settings_prefs_title),
                subtitle = stringResource(R.string.settings_prefs_subtitle),
                onClick = onPreferencesClick
            )

            // ─ Support ───────────────────────────────────────────────────────
            SettingsSectionTitle(stringResource(R.string.settings_section_support))

            SettingsItem(
                icon = Icons.Default.HelpOutline,
                title = stringResource(R.string.settings_help_title),
                subtitle = stringResource(R.string.settings_help_subtitle),
                onClick = onHelpClick
            )

            SettingsItem(
                icon = Icons.Default.PrivacyTip,
                title = stringResource(R.string.settings_legal_title),
                subtitle = stringResource(R.string.settings_legal_subtitle),
                onClick = onLegalClick
            )

            // App version
            Spacer(Modifier.height(24.dp))
            SettingsSectionTitle(stringResource(R.string.settings_section_about))
            ListItem(
                headlineContent = { Text(stringResource(R.string.settings_version_title)) },
                trailingContent = { Text("1.0.0", style = MaterialTheme.typography.bodyMedium) },
                leadingContent = { Icon(Icons.Default.Info, contentDescription = null) }
            )
            Spacer(Modifier.height(32.dp))
        }
    }
}
