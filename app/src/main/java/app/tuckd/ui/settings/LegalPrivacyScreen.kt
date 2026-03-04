package app.tuckd.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import app.tuckd.R
import app.tuckd.ui.components.SettingsItem
import app.tuckd.ui.components.SettingsSectionTitle
import app.tuckd.ui.components.TuckdTopBar

@Composable
fun LegalPrivacyScreen(onNavigateBack: () -> Unit) {
    val context = LocalContext.current

    Scaffold(
        topBar = { TuckdTopBar(title = stringResource(R.string.legal_title), onNavigateBack = onNavigateBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            SettingsSectionTitle(stringResource(R.string.legal_section_docs))

            SettingsItem(
                icon = Icons.Default.PrivacyTip,
                title = stringResource(R.string.legal_privacy_title),
                onClick = {
                    context.startActivity(Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://tuckd.app/privacy")))
                }
            )

            SettingsItem(
                icon = Icons.Default.Gavel,
                title = stringResource(R.string.legal_terms_title),
                onClick = {
                    context.startActivity(Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://tuckd.app/terms")))
                }
            )

            SettingsSectionTitle(stringResource(R.string.legal_section_rights))

            SettingsItem(
                icon = Icons.Default.FileDownload,
                title = stringResource(R.string.legal_export_title),
                subtitle = stringResource(R.string.legal_export_subtitle),
                onClick = { /* navigate to DataBackup */ }
            )

            SettingsItem(
                icon = Icons.Default.DeleteForever,
                title = stringResource(R.string.legal_delete_title),
                subtitle = stringResource(R.string.legal_delete_subtitle),
                onClick = { /* navigate to Profile → delete */ }
            )

            SettingsSectionTitle(stringResource(R.string.legal_section_subscription))

            SettingsItem(
                icon = Icons.Default.CreditCard,
                title = stringResource(R.string.legal_subscription_title),
                subtitle = stringResource(R.string.legal_subscription_subtitle),
                onClick = {
                    context.startActivity(Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://play.google.com/store/account/subscriptions")))
                }
            )

            SettingsSectionTitle(stringResource(R.string.legal_section_oss))

            SettingsItem(
                icon = Icons.Default.Code,
                title = stringResource(R.string.legal_oss_title),
                onClick = {
                    context.startActivity(Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://tuckd.app/licenses")))
                }
            )
        }
    }
}
