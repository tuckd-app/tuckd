package app.tuckd.ui.invite

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.tuckd.data.model.Invitation
import app.tuckd.data.repository.InviteRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class InviteListUiState(
    val invitations: List<Invitation> = emptyList(),
    val isLoading: Boolean = true
)

@HiltViewModel
class InviteListViewModel @Inject constructor(
    private val inviteRepository: InviteRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(InviteListUiState())
    val uiState: StateFlow<InviteListUiState> = _uiState

    fun loadInvitations(wardrobeId: String) {
        viewModelScope.launch {
            inviteRepository.getInvitations(wardrobeId).collect { invitations ->
                _uiState.value = InviteListUiState(invitations = invitations, isLoading = false)
            }
        }
    }

    fun revokeInvitation(invitationId: String) {
        viewModelScope.launch {
            inviteRepository.revokeInvitation(invitationId)
        }
    }
}
