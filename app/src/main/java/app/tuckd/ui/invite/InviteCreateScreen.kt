package app.tuckd.ui.invite

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.tuckd.data.model.Invitation
import app.tuckd.data.model.MemberRole
import app.tuckd.R
import app.tuckd.ui.components.TuckdTopBar

@Composable
fun InviteCreateScreen(
    wardrobeId: String,
    onNavigateBack: () -> Unit,
    viewModel: InviteCreateViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(wardrobeId) { viewModel.loadWardrobe(wardrobeId) }

    LaunchedEffect(uiState.message) {
        uiState.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        topBar = { TuckdTopBar(title = stringResource(R.string.invite_create_title), onNavigateBack = onNavigateBack) },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            if (uiState.createdInvitation == null) {
                // Config form
                Text(stringResource(R.string.invite_settings_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                // Role selector
                Text(stringResource(R.string.invite_role_label), style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(MemberRole.MEMBER to stringResource(R.string.role_member), MemberRole.ADMIN to stringResource(R.string.role_admin)).forEach { (role, label) ->
                        FilterChip(
                            selected = uiState.selectedRole == role,
                            onClick = { viewModel.onRoleChange(role) },
                            label = { Text(label) }
                        )
                    }
                }

                // Uses limit
                Text(stringResource(R.string.invite_uses_label, uiState.maxUses), style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = uiState.maxUses.toFloat(),
                    onValueChange = { viewModel.onMaxUsesChange(it.toInt()) },
                    valueRange = 1f..20f,
                    steps = 18
                )

                // Expiry
                Text(stringResource(R.string.invite_expiry_label), style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(24 to stringResource(R.string.invite_expiry_24h), 72 to stringResource(R.string.invite_expiry_3d), 168 to stringResource(R.string.invite_expiry_7d), -1 to stringResource(R.string.invite_expiry_unlimited)).forEach { (hours, label) ->
                        FilterChip(
                            selected = uiState.expiryHours == hours,
                            onClick = { viewModel.onExpiryChange(hours) },
                            label = { Text(label) }
                        )
                    }
                }

                Spacer(Modifier.weight(1f))

                Button(
                    onClick = { viewModel.createInvite(wardrobeId) },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    enabled = !uiState.isCreating
                ) {
                    if (uiState.isCreating) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                    } else {
                        Text(stringResource(R.string.invite_create_btn))
                    }
                }

            } else {
                // Show created invite
                val invite = uiState.createdInvitation!!
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("🎉", fontSize = 48.sp)
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.invite_created_title), style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold)
                }

                // Link card
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(stringResource(R.string.invite_link_label), style = MaterialTheme.typography.labelLarge)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            invite.deepLink,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(stringResource(R.string.invite_code_label, invite.code), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f))
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Copy code
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(invite.code))
                            viewModel.setMessage(context.getString(R.string.invite_code_copied))
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.invite_copy_code))
                    }
                    // Share link
                    Button(
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, context.getString(R.string.invite_share_text, invite.deepLink))
                            }
                            context.startActivity(Intent.createChooser(shareIntent, context.getString(R.string.invite_share_chooser)))
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.invite_share))
                    }
                }

                Spacer(Modifier.weight(1f))
                TextButton(onClick = onNavigateBack, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.btn_done))
                }
            }
        }
    }
}
