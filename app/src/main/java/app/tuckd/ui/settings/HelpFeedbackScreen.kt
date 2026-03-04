package app.tuckd.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.tuckd.R
import app.tuckd.ui.components.SettingsItem
import app.tuckd.ui.components.SettingsSectionTitle
import app.tuckd.ui.components.TuckdTopBar

@Composable
fun HelpFeedbackScreen(onNavigateBack: () -> Unit) {
    val context = LocalContext.current

    Scaffold(
        topBar = { TuckdTopBar(title = stringResource(R.string.help_title), onNavigateBack = onNavigateBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
        ) {
            SettingsSectionTitle(stringResource(R.string.help_section_faq))

            FaqItem(
                question = stringResource(R.string.help_faq1_q),
                answer = stringResource(R.string.help_faq1_a)
            )
            FaqItem(
                question = stringResource(R.string.help_faq2_q),
                answer = stringResource(R.string.help_faq2_a)
            )
            FaqItem(
                question = stringResource(R.string.help_faq3_q),
                answer = stringResource(R.string.help_faq3_a)
            )
            FaqItem(
                question = stringResource(R.string.help_faq4_q),
                answer = stringResource(R.string.help_faq4_a)
            )

            SettingsSectionTitle(stringResource(R.string.help_section_contact))

            SettingsItem(
                icon = Icons.Default.Email,
                title = stringResource(R.string.help_support_title),
                subtitle = stringResource(R.string.help_support_subtitle),
                onClick = {
                    context.startActivity(Intent(Intent.ACTION_SENDTO).apply {
                        data = Uri.parse("mailto:support@tuckd.app")
                        putExtra(Intent.EXTRA_SUBJECT, "Tuckd Support")
                    })
                }
            )

            SettingsItem(
                icon = Icons.Default.BugReport,
                title = stringResource(R.string.help_bug_title),
                subtitle = stringResource(R.string.help_bug_subtitle),
                onClick = {
                    context.startActivity(Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://github.com/tuckdapp/tuckd/issues")))
                }
            )

            SettingsSectionTitle(stringResource(R.string.help_section_rate))

            SettingsItem(
                icon = Icons.Default.Star,
                title = stringResource(R.string.help_rate_title),
                subtitle = stringResource(R.string.help_rate_subtitle),
                onClick = {
                    context.startActivity(Intent(Intent.ACTION_VIEW,
                        Uri.parse("market://details?id=app.tuckd")))
                }
            )

            SettingsSectionTitle(stringResource(R.string.help_section_oss))

            SettingsItem(
                icon = Icons.Default.Code,
                title = stringResource(R.string.help_github_title),
                subtitle = stringResource(R.string.help_github_subtitle),
                onClick = {
                    context.startActivity(Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://github.com/tuckdapp/tuckd")))
                }
            )
        }
    }
}

@Composable
private fun FaqItem(question: String, answer: String) {
    var expanded by remember { mutableStateOf(false) }
    ListItem(
        headlineContent = { Text(question, fontWeight = FontWeight.Medium) },
        supportingContent = if (expanded) { { Text(answer) } } else null,
        trailingContent = {
            IconButton(onClick = { expanded = !expanded }) {
                if (expanded) Icon(Icons.Default.ExpandLess, contentDescription = null)
                else Icon(Icons.Default.ExpandMore, contentDescription = null)
            }
        }
    )
    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
}
