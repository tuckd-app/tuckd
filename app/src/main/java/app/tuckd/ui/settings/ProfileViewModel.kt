package app.tuckd.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.tuckd.data.model.UserProfile
import app.tuckd.data.repository.SessionRepository
import app.tuckd.data.sync.RealtimeSubscriptionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfileUiState(
    val isLoading: Boolean = true,
    val user: UserProfile? = null,
    val isSigningOut: Boolean = false,
    val isDeletingAccount: Boolean = false,
    val signedOut: Boolean = false,
    val showDeleteConfirm: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val sessionRepository: SessionRepository,
    private val realtimeSubscriptionManager: RealtimeSubscriptionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            sessionRepository.currentUser.collect { user ->
                _uiState.update { it.copy(isLoading = false, user = user) }
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSigningOut = true) }
            realtimeSubscriptionManager.stop()
            sessionRepository.signOut()
                .onSuccess { _uiState.update { it.copy(isSigningOut = false, signedOut = true) } }
                .onFailure { err -> _uiState.update { it.copy(isSigningOut = false, error = err.message) } }
        }
    }

    fun showDeleteConfirm() = _uiState.update { it.copy(showDeleteConfirm = true) }
    fun dismissDeleteConfirm() = _uiState.update { it.copy(showDeleteConfirm = false) }

    fun deleteAccount() {
        viewModelScope.launch {
            _uiState.update { it.copy(isDeletingAccount = true, showDeleteConfirm = false) }
            realtimeSubscriptionManager.stop()
            sessionRepository.deleteAccount()
                .onSuccess { _uiState.update { it.copy(isDeletingAccount = false, signedOut = true) } }
                .onFailure { err -> _uiState.update { it.copy(isDeletingAccount = false, error = err.message) } }
        }
    }

    fun clearError() = _uiState.update { it.copy(error = null) }
}
