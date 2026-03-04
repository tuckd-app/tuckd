package app.tuckd.ui.invite

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.tuckd.R

@Composable
fun InviteAcceptScreen(
    code: String,
    onAccepted: (String) -> Unit,
    onDeclined: () -> Unit,
    viewModel: InviteAcceptViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(code) {
        if (code.isNotBlank()) viewModel.resolveInvite(code)
    }

    LaunchedEffect(uiState.acceptedWardrobeId) {
        uiState.acceptedWardrobeId?.let { onAccepted(it) }
    }

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            when {
                uiState.isLoading -> {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(16.dp))
                    Text(stringResource(R.string.invite_accept_loading))
                }

                uiState.isExpiredOrInvalid -> {
                    Icon(
                        Icons.Default.LinkOff,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.error
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        stringResource(R.string.invite_invalid_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        uiState.error ?: stringResource(R.string.invite_invalid_default),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(24.dp))
                    Button(onClick = onDeclined) { Text(stringResource(R.string.btn_back)) }
                }

                uiState.invitation != null -> {
                    val invite = uiState.invitation!!
                    Text("\uD83D\uDCE8", fontSize = 64.sp)
                    Spacer(Modifier.height(16.dp))
                    Text(
                        stringResource(R.string.invite_wardrobe_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    ) {
                        Column(
                            Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                invite.wardrobeName.ifBlank { stringResource(R.string.invite_wardrobe_default) },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                stringResource(
                                    R.string.invite_role_prefix,
                                    if (invite.role.name == "ADMIN") stringResource(R.string.role_admin) else stringResource(R.string.role_member)
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                    }
                    Spacer(Modifier.height(24.dp))

                    if (uiState.isAccepting) {
                        CircularProgressIndicator()
                    } else {
                        Button(
                            onClick = { viewModel.acceptInvite() },
                            modifier = Modifier.fillMaxWidth().height(56.dp)
                        ) { Text(stringResource(R.string.invite_accept_btn)) }
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = onDeclined,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(stringResource(R.string.invite_decline_btn)) }
                    }
                }

                code.isBlank() -> {
                    var manualCode by remember { mutableStateOf("") }
                    Text(
                        stringResource(R.string.invite_enter_code_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(24.dp))
                    OutlinedTextField(
                        value = manualCode,
                        onValueChange = { manualCode = it.uppercase().take(8) },
                        label = { Text(stringResource(R.string.invite_code_hint)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = { viewModel.resolveInvite(manualCode) },
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        enabled = manualCode.length >= 4
                    ) { Text(stringResource(R.string.invite_find_btn)) }
                    Spacer(Modifier.height(12.dp))
                    TextButton(onClick = onDeclined) { Text(stringResource(R.string.btn_back)) }
                }
            }
        }
    }
}
