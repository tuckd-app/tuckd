package app.tuckd.ui.invite

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.tuckd.R
import app.tuckd.data.model.Invitation
import app.tuckd.ui.components.EmptyState
import app.tuckd.ui.components.LoadingScreen
import app.tuckd.ui.components.TuckdTopBar

@Composable
fun InviteListScreen(
    wardrobeId: String,
    onNavigateBack: () -> Unit,
    viewModel: InviteListViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(wardrobeId) { viewModel.loadInvitations(wardrobeId) }

    Scaffold(
        topBar = { TuckdTopBar(title = stringResource(R.string.invite_list_title), onNavigateBack = onNavigateBack) }
    ) { padding ->
        when {
            uiState.isLoading -> LoadingScreen()
            uiState.invitations.isEmpty() -> EmptyState(
                icon = Icons.Default.LinkOff,
                title = stringResource(R.string.invite_list_empty_title)
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(
                    top = padding.calculateTopPadding() + 8.dp,
                    bottom = 16.dp
                )
            ) {
                items(uiState.invitations) { invite ->
                    InviteRow(
                        invitation = invite,
                        onRevoke = { viewModel.revokeInvitation(invite.id) }
                    )
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                }
            }
        }
    }
}

@Composable
private fun InviteRow(invitation: Invitation, onRevoke: () -> Unit) {
    val roleAdmin = stringResource(R.string.role_admin)
    val roleMember = stringResource(R.string.role_member)
    val roleLabel = if (invitation.role.name == "ADMIN") roleAdmin else roleMember

    ListItem(
        headlineContent = {
            Text(
                stringResource(R.string.invite_code_label, invitation.code),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        supportingContent = {
            Column {
                Text(
                    stringResource(
                        R.string.invite_list_uses_format,
                        invitation.usesCount,
                        invitation.maxUses,
                        roleLabel
                    ),
                    style = MaterialTheme.typography.bodySmall
                )
                if (invitation.expiresAt != null) {
                    Text(
                        stringResource(R.string.invite_list_expires_format, invitation.expiresAt.take(10)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        leadingContent = {
            Icon(
                Icons.Default.Link,
                contentDescription = null,
                tint = if (invitation.isActive) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        trailingContent = {
            if (invitation.isActive) {
                IconButton(onClick = onRevoke) {
                    Icon(
                        Icons.Default.Cancel,
                        contentDescription = stringResource(R.string.invite_list_revoke_cd),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            } else {
                Text(
                    stringResource(R.string.invite_list_expired),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    )
}
