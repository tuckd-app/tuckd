package app.tuckd.ui.invite

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.tuckd.data.model.Invitation
import app.tuckd.data.model.MemberRole
import app.tuckd.data.repository.InviteRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class InviteCreateUiState(
    val selectedRole: MemberRole = MemberRole.MEMBER,
    val maxUses: Int = 1,
    val expiryHours: Int = 168,  // 7 days default
    val isCreating: Boolean = false,
    val createdInvitation: Invitation? = null,
    val error: String? = null,
    val message: String? = null
)

@HiltViewModel
class InviteCreateViewModel @Inject constructor(
    private val inviteRepository: InviteRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(InviteCreateUiState())
    val uiState: StateFlow<InviteCreateUiState> = _uiState

    fun loadWardrobe(wardrobeId: String) { /* pre-populate if needed */ }

    fun onRoleChange(role: MemberRole) { _uiState.value = _uiState.value.copy(selectedRole = role) }
    fun onMaxUsesChange(uses: Int) { _uiState.value = _uiState.value.copy(maxUses = uses) }
    fun onExpiryChange(hours: Int) { _uiState.value = _uiState.value.copy(expiryHours = hours) }
    fun setMessage(msg: String) { _uiState.value = _uiState.value.copy(message = msg) }
    fun clearMessage() { _uiState.value = _uiState.value.copy(message = null) }

    fun createInvite(wardrobeId: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isCreating = true)
            val state = _uiState.value
            inviteRepository.createInvitation(
                wardrobeId = wardrobeId,
                role = state.selectedRole,
                maxUses = state.maxUses,
                expiresInHours = if (state.expiryHours == -1) null else state.expiryHours
            )
                .onSuccess { invitation ->
                    _uiState.value = _uiState.value.copy(isCreating = false, createdInvitation = invitation)
                }
                .onFailure { error ->
                    _uiState.value = _uiState.value.copy(isCreating = false, error = error.message)
                }
        }
    }
}
