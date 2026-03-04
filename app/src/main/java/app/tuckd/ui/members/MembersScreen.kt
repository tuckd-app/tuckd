package app.tuckd.ui.members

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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.tuckd.data.model.MemberRole
import app.tuckd.data.model.WardrobeMember
import app.tuckd.R
import app.tuckd.ui.components.ConfirmDialog
import app.tuckd.ui.components.EmptyState
import app.tuckd.ui.components.LoadingScreen
import app.tuckd.ui.components.TuckdTopBar

@Composable
fun MembersScreen(
    wardrobeId: String,
    onNavigateBack: () -> Unit,
    onCreateInvite: () -> Unit,
    onManageInvites: () -> Unit,
    viewModel: MembersViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var memberToRemove by remember { mutableStateOf<WardrobeMember?>(null) }
    var showLeaveDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(wardrobeId) { viewModel.loadMembers(wardrobeId) }

    LaunchedEffect(uiState.error) {
        uiState.error?.let { snackbarHostState.showSnackbar(it) }
    }

    if (memberToRemove != null) {
        ConfirmDialog(
            title = stringResource(R.string.members_remove_title),
            message = stringResource(R.string.members_remove_message, memberToRemove!!.displayName.ifBlank { memberToRemove!!.email }),
            confirmText = stringResource(R.string.btn_delete),
            onConfirm = {
                viewModel.removeMember(memberToRemove!!.userId)
                memberToRemove = null
            },
            onDismiss = { memberToRemove = null }
        )
    }

    if (showLeaveDialog) {
        ConfirmDialog(
            title = stringResource(R.string.members_leave_title),
            message = stringResource(R.string.members_leave_message),
            confirmText = stringResource(R.string.members_leave_btn),
            onConfirm = {
                viewModel.leaveWardrobe(onLeft = onNavigateBack)
                showLeaveDialog = false
            },
            onDismiss = { showLeaveDialog = false }
        )
    }

    Scaffold(
        topBar = {
            TuckdTopBar(
                title = stringResource(R.string.members_title),
                onNavigateBack = onNavigateBack,
                actions = {
                    IconButton(onClick = onManageInvites) {
                        Icon(Icons.Default.History, contentDescription = stringResource(R.string.cd_invitations))
                    }
                }
            )
        },
        floatingActionButton = {
            if (uiState.canInvite) {
                FloatingActionButton(onClick = onCreateInvite) {
                    Icon(Icons.Default.PersonAdd, contentDescription = stringResource(R.string.members_invite_btn))
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        when {
            uiState.isLoading -> LoadingScreen()
            uiState.members.isEmpty() -> EmptyState(
                icon = Icons.Default.Group,
                title = stringResource(R.string.members_empty_title),
                ctaText = if (uiState.canInvite) stringResource(R.string.members_invite_btn) else null,
                onCtaClick = if (uiState.canInvite) onCreateInvite else null
            )
            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(
                        top = padding.calculateTopPadding() + 8.dp,
                        bottom = padding.calculateBottomPadding() + 80.dp
                    )
                ) {
                    items(uiState.members) { member ->
                        MemberRow(
                            member = member,
                            currentUserId = uiState.currentUserId,
                            canManage = uiState.canManage,
                            onRemove = { memberToRemove = member }
                        )
                        HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    }

                    item {
                        Spacer(Modifier.height(8.dp))
                        ListItem(
                            headlineContent = {
                                Text(stringResource(R.string.members_leave_action), color = MaterialTheme.colorScheme.error)
                            },
                            leadingContent = {
                                Icon(Icons.Default.ExitToApp, contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error)
                            },
                            modifier = Modifier.let { mod ->
                                if (uiState.currentUserRole != MemberRole.OWNER)
                                    mod.then(Modifier.padding(horizontal = 0.dp))
                                else mod
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MemberRow(
    member: WardrobeMember,
    currentUserId: String,
    canManage: Boolean,
    onRemove: () -> Unit
) {
    val isCurrentUser = member.userId == currentUserId
    ListItem(
        leadingContent = {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        (member.displayName.ifBlank { member.email }).firstOrNull()?.uppercase() ?: "?",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        },
        headlineContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    member.displayName.ifBlank { member.email },
                    style = MaterialTheme.typography.bodyLarge
                )
                if (isCurrentUser) {
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.members_you), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        supportingContent = {
            Text(
                when (member.role) {
                    MemberRole.OWNER -> stringResource(R.string.role_owner)
                    MemberRole.ADMIN -> stringResource(R.string.role_admin)
                    MemberRole.MEMBER -> stringResource(R.string.role_member)
                },
                style = MaterialTheme.typography.bodySmall,
                color = when (member.role) {
                    MemberRole.OWNER -> MaterialTheme.colorScheme.primary
                    MemberRole.ADMIN -> MaterialTheme.colorScheme.secondary
                    MemberRole.MEMBER -> MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        },
        trailingContent = {
            if (canManage && !isCurrentUser && member.role != MemberRole.OWNER) {
                IconButton(onClick = onRemove) {
                    Icon(Icons.Default.PersonRemove, contentDescription = stringResource(R.string.cd_remove_member),
                        tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    )
}
