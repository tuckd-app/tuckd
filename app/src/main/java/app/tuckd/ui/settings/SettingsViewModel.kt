package app.tuckd.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.tuckd.data.model.AppPreferences
import app.tuckd.data.model.EntitlementState
import app.tuckd.data.model.UserProfile
import app.tuckd.data.repository.BillingRepository
import app.tuckd.data.repository.SessionRepository
import app.tuckd.data.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import javax.inject.Inject

data class SettingsUiState(
    val user: UserProfile? = null,
    val entitlement: EntitlementState = EntitlementState.FREE,
    val preferences: AppPreferences = AppPreferences()
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val sessionRepository: SessionRepository,
    private val billingRepository: BillingRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = combine(
        sessionRepository.currentUser,
        billingRepository.entitlementState,
        settingsRepository.preferences
    ) { user, entitlement, preferences ->
        SettingsUiState(user = user, entitlement = entitlement, preferences = preferences)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SettingsUiState())
}
