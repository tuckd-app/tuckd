package app.tuckd.ui.members

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.tuckd.data.model.MemberRole
import app.tuckd.data.model.WardrobeMember
import app.tuckd.data.remote.SupabaseClientProvider
import app.tuckd.data.repository.MembershipRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MembersUiState(
    val members: List<WardrobeMember> = emptyList(),
    val isLoading: Boolean = true,
    val currentUserId: String = "",
    val currentUserRole: MemberRole = MemberRole.MEMBER,
    val error: String? = null
) {
    val canManage: Boolean get() = currentUserRole == MemberRole.OWNER || currentUserRole == MemberRole.ADMIN
    val canInvite: Boolean get() = canManage
}

@HiltViewModel
class MembersViewModel @Inject constructor(
    private val membershipRepository: MembershipRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MembersUiState())
    val uiState: StateFlow<MembersUiState> = _uiState

    private var wardrobeId: String = ""

    fun loadMembers(wardrobeId: String) {
        this.wardrobeId = wardrobeId
        val currentUserId = SupabaseClientProvider.client.auth.currentUserOrNull()?.id ?: ""
        _uiState.value = _uiState.value.copy(currentUserId = currentUserId)

        viewModelScope.launch {
            membershipRepository.getMembers(wardrobeId).collect { members ->
                val myRole = members.find { it.userId == currentUserId }?.role ?: MemberRole.MEMBER
                _uiState.value = _uiState.value.copy(
                    members = members,
                    isLoading = false,
                    currentUserRole = myRole
                )
            }
        }
    }

    fun removeMember(userId: String) {
        viewModelScope.launch {
            membershipRepository.removeMember(wardrobeId, userId)
                .onFailure { _uiState.value = _uiState.value.copy(error = it.message) }
        }
    }

    fun leaveWardrobe(onLeft: () -> Unit) {
        viewModelScope.launch {
            membershipRepository.leaveWardrobe(wardrobeId)
                .onSuccess { onLeft() }
                .onFailure { _uiState.value = _uiState.value.copy(error = it.message) }
        }
    }
}
