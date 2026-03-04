package app.tuckd.ui.settings
import android.content.Context

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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
import app.tuckd.data.repository.SessionRepository
import app.tuckd.R
import app.tuckd.ui.components.ConfirmDialog
import app.tuckd.ui.components.TuckdTopBar
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import javax.inject.Inject
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

@HiltViewModel
class ProfileViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val sessionRepository: SessionRepository
) : ViewModel() {

    val user = sessionRepository.currentUser
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _event = MutableSharedFlow<ProfileEvent>()
    val event: SharedFlow<ProfileEvent> = _event

    fun signOut() {
        viewModelScope.launch {
            sessionRepository.signOut()
                .onSuccess { _event.emit(ProfileEvent.SignedOut) }
        }
    }

    fun deleteAccount() {
        viewModelScope.launch {
            sessionRepository.deleteAccount()
                .onSuccess { _event.emit(ProfileEvent.AccountDeleted) }
                .onFailure { _event.emit(ProfileEvent.Error(it.message ?: context.getString(R.string.error_generic))) }
        }
    }
}

sealed class ProfileEvent {
    object SignedOut : ProfileEvent()
    object AccountDeleted : ProfileEvent()
    data class Error(val message: String) : ProfileEvent()
}

@Composable
fun ProfileScreen(
    onNavigateBack: () -> Unit,
    onSignedOut: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val user by viewModel.user.collectAsStateWithLifecycle()
    var showSignOutDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.event.collect { event ->
            when (event) {
                is ProfileEvent.SignedOut -> onSignedOut()
                is ProfileEvent.AccountDeleted -> onSignedOut()
                is ProfileEvent.Error -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    if (showSignOutDialog) {
        ConfirmDialog(
            title = stringResource(R.string.profile_sign_out_title),
            message = stringResource(R.string.profile_sign_out_message),
            confirmText = stringResource(R.string.profile_sign_out_btn),
            isDestructive = false,
            onConfirm = { showSignOutDialog = false; viewModel.signOut() },
            onDismiss = { showSignOutDialog = false }
        )
    }

    if (showDeleteDialog) {
        ConfirmDialog(
            title = stringResource(R.string.profile_delete_title),
            message = stringResource(R.string.profile_delete_message),
            confirmText = stringResource(R.string.profile_delete_btn),
            onConfirm = { showDeleteDialog = false; viewModel.deleteAccount() },
            onDismiss = { showDeleteDialog = false }
        )
    }

    Scaffold(
        topBar = { TuckdTopBar(title = stringResource(R.string.profile_title), onNavigateBack = onNavigateBack) },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Avatar
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(88.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        (user?.displayName ?: user?.email ?: "?").firstOrNull()?.uppercase() ?: "?",
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    user?.displayName ?: stringResource(R.string.profile_no_name),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    user?.email ?: "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider()

            // Sign out
            ListItem(
                headlineContent = { Text(stringResource(R.string.profile_sign_out_label)) },
                leadingContent = {
                    Icon(Icons.Default.Logout, contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant)
                },
                modifier = Modifier.then(
                    Modifier.padding(0.dp)
                )
            )
            Button(
                onClick = { showSignOutDialog = true },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors()
            ) { Text(stringResource(R.string.profile_sign_out_btn)) }

            Spacer(Modifier.weight(1f))

            // Delete account
            TextButton(
                onClick = { showDeleteDialog = true },
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
                Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.profile_delete_account))
            }
        }
    }
}
