package app.tuckd.ui.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.tuckd.data.repository.BillingRepository
import app.tuckd.data.repository.SessionRepository
import app.tuckd.data.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class SplashDestination {
    object Welcome : SplashDestination()
    object Auth : SplashDestination()
    object WardrobeSelector : SplashDestination()
    object Home : SplashDestination()
    data class InviteAccept(val code: String) : SplashDestination()
}

@HiltViewModel
class SplashViewModel @Inject constructor(
    private val sessionRepository: SessionRepository,
    private val settingsRepository: SettingsRepository,
    private val billingRepository: BillingRepository
) : ViewModel() {

    private val _destination = MutableStateFlow<SplashDestination?>(null)
    val destination: StateFlow<SplashDestination?> = _destination

    fun bootstrap(pendingDeepLinkCode: String?) {
        viewModelScope.launch {
            val isSignedIn = sessionRepository.isSignedIn()
            val prefs = settingsRepository.preferences.first()

            // Восстанавливаем состояние подписки при каждом старте.
            // Google Play Billing отвечает из кэша — задержка минимальна.
            // Это обновляет _entitlementState и синхронизирует users.is_premium в Supabase.
            if (isSignedIn) {
                runCatching {
                    billingRepository.connect()
                    billingRepository.restorePurchases()
                }
            }

            when {
                // Deep link takes priority — but still needs auth
                pendingDeepLinkCode != null && isSignedIn -> {
                    _destination.value = SplashDestination.InviteAccept(pendingDeepLinkCode)
                }
                pendingDeepLinkCode != null && !isSignedIn -> {
                    // Save code and go through auth first
                    _destination.value = SplashDestination.Auth
                }
                !isSignedIn && !prefs.onboardingCompleted -> {
                    _destination.value = SplashDestination.Welcome
                }
                !isSignedIn -> {
                    _destination.value = SplashDestination.Auth
                }
                isSignedIn && prefs.activeWardrobeId == null -> {
                    _destination.value = SplashDestination.WardrobeSelector
                }
                isSignedIn -> {
                    _destination.value = SplashDestination.Home
                }
            }
        }
    }
}
