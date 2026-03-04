package app.tuckd.ui.paywall

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.tuckd.R
import app.tuckd.data.model.EntitlementState
import app.tuckd.data.model.Plan
import app.tuckd.data.repository.BillingRepository
import app.tuckd.ui.components.TuckdTopBar
import app.tuckd.ui.theme.PremiumGold
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject
import androidx.lifecycle.ViewModel
import android.content.Intent
import android.net.Uri

@Composable
fun SubscriptionStatusScreen(
    onNavigateBack: () -> Unit,
    onUpgrade: () -> Unit,
    viewModel: SubscriptionStatusViewModel = hiltViewModel()
) {
    val entitlement by viewModel.entitlement.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val trialSoon = stringResource(R.string.subscription_trial_soon)

    Scaffold(
        topBar = { TuckdTopBar(title = stringResource(R.string.settings_subscription_title), onNavigateBack = onNavigateBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Status icon
            if (entitlement.isPremium) {
                Text("⭐", fontSize = 64.sp)
                Text(
                    stringResource(R.string.settings_subscription_premium),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = PremiumGold
                )
                if (entitlement.expiresAt != null) {
                    Text(
                        stringResource(R.string.subscription_next_billing, entitlement.expiresAt?.take(10) ?: ""),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else if (entitlement.isTrial) {
                Text("⏳", fontSize = 64.sp)
                Text(
                    stringResource(R.string.settings_subscription_trial),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    stringResource(R.string.subscription_trial_expires, entitlement.trialEndsAt?.take(10) ?: trialSoon),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            } else {
                Text("🔓", fontSize = 64.sp)
                Text(
                    stringResource(R.string.settings_subscription_free),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    stringResource(R.string.subscription_free_limits),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider()

            // Actions
            if (!entitlement.isPremium) {
                Button(
                    onClick = onUpgrade,
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PremiumGold)
                ) {
                    Text(stringResource(R.string.subscription_upgrade_btn), fontWeight = FontWeight.Bold)
                }
            } else {
                // Manage in Google Play
                OutlinedButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW,
                            Uri.parse("https://play.google.com/store/account/subscriptions"))
                        context.startActivity(intent)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.subscription_manage_google_play))
                }
            }
        }
    }
}

@HiltViewModel
class SubscriptionStatusViewModel @Inject constructor(
    billingRepository: BillingRepository
) : ViewModel() {
    val entitlement: StateFlow<EntitlementState> = billingRepository.entitlementState
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), EntitlementState.FREE)
}
