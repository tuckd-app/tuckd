package app.tuckd.ui.invite

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.tuckd.R
import app.tuckd.data.model.Invitation
import app.tuckd.data.repository.InviteRepository
import app.tuckd.data.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class InviteAcceptUiState(
    val invitation: Invitation? = null,
    val isLoading: Boolean = false,
    val isAccepting: Boolean = false,
    val isExpiredOrInvalid: Boolean = false,
    val error: String? = null,
    val acceptedWardrobeId: String? = null
)

@HiltViewModel
class InviteAcceptViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val inviteRepository: InviteRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(InviteAcceptUiState())
    val uiState: StateFlow<InviteAcceptUiState> = _uiState

    fun resolveInvite(code: String) {
        if (code.isBlank()) return
        viewModelScope.launch {
            _uiState.value = InviteAcceptUiState(isLoading = true)
            inviteRepository.resolveCode(code)
                .onSuccess { invitation ->
                    if (!invitation.isActive) {
                        _uiState.value = InviteAcceptUiState(
                            isExpiredOrInvalid = true,
                            error = context.getString(R.string.invite_invalid_default)
                        )
                    } else {
                        _uiState.value = InviteAcceptUiState(invitation = invitation)
                    }
                }
                .onFailure { error ->
                    _uiState.value = InviteAcceptUiState(
                        isExpiredOrInvalid = true,
                        error = error.message ?: context.getString(R.string.invite_resolve_error)
                    )
                }
        }
    }

    fun acceptInvite() {
        val code = _uiState.value.invitation?.code ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isAccepting = true)
            inviteRepository.acceptInvitation(code)
                .onSuccess { wardrobeId ->
                    settingsRepository.setActiveWardrobeId(wardrobeId)
                    _uiState.value = _uiState.value.copy(
                        isAccepting = false,
                        acceptedWardrobeId = wardrobeId
                    )
                }
                .onFailure { error ->
                    _uiState.value = _uiState.value.copy(
                        isAccepting = false,
                        error = error.message ?: context.getString(R.string.invite_accept_error)
                    )
                }
        }
    }
}
