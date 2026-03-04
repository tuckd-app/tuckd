package app.tuckd.ui.paywall

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.tuckd.navigation.PaywallTrigger
import app.tuckd.R
import app.tuckd.ui.components.TuckdTopBar
import app.tuckd.ui.theme.PremiumGold

@Composable
fun PaywallScreen(
    trigger: PaywallTrigger,
    onNavigateBack: () -> Unit,
    onPurchaseSuccess: () -> Unit,
    viewModel: PaywallViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val activity = LocalActivity.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) { viewModel.loadProducts() }

    LaunchedEffect(uiState.purchaseSuccess) {
        if (uiState.purchaseSuccess) onPurchaseSuccess()
    }

    LaunchedEffect(uiState.error) {
        uiState.error?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    Scaffold(
        topBar = {
            TuckdTopBar(title = "", onNavigateBack = onNavigateBack)
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header
            Text("⭐", fontSize = 56.sp)
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.paywall_premium_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = PremiumGold
            )
            Spacer(Modifier.height(8.dp))

            // Context message based on trigger
            val triggerMessage = when (trigger) {
                PaywallTrigger.ITEM_LIMIT -> stringResource(R.string.paywall_trigger_item_limit)
                PaywallTrigger.PHOTO_LIMIT -> stringResource(R.string.paywall_trigger_photo_limit)
                PaywallTrigger.WARDROBE_LIMIT -> stringResource(R.string.paywall_trigger_wardrobe_limit)
                PaywallTrigger.SHARE_ATTEMPT -> stringResource(R.string.paywall_trigger_share)
                PaywallTrigger.TRIAL_ENDING -> stringResource(R.string.paywall_trigger_trial_ending)
                PaywallTrigger.MANUAL -> stringResource(R.string.paywall_trigger_manual)
            }

            if (trigger != PaywallTrigger.MANUAL) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    )
                ) {
                    Text(
                        triggerMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp),
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(Modifier.height(16.dp))
            }

            // Features
            PremiumFeaturesList()

            Spacer(Modifier.height(24.dp))

            // Plans
            if (uiState.isLoadingProducts) {
                CircularProgressIndicator()
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Annual (highlighted)
                    PlanCard(
                        title = stringResource(R.string.paywall_plan_annual),
                        price = uiState.annualPrice.ifBlank { stringResource(R.string.paywall_plan_annual_price) },
                        badge = stringResource(R.string.paywall_plan_annual_badge),
                        isHighlighted = true,
                        isSelected = uiState.selectedPlan == "annual",
                        onClick = { viewModel.selectPlan("annual") }
                    )
                    // Monthly
                    PlanCard(
                        title = stringResource(R.string.paywall_plan_monthly),
                        price = uiState.monthlyPrice.ifBlank { stringResource(R.string.paywall_plan_monthly_price) },
                        isHighlighted = false,
                        isSelected = uiState.selectedPlan == "monthly",
                        onClick = { viewModel.selectPlan("monthly") }
                    )
                }

                Spacer(Modifier.height(20.dp))

                // Purchase button
                Button(
                    onClick = {
                        if (activity != null) {
                            viewModel.purchase(activity, uiState.selectedPlan)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    enabled = !uiState.isPurchasing,
                    colors = ButtonDefaults.buttonColors(containerColor = PremiumGold)
                ) {
                    if (uiState.isPurchasing) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                    } else {
                        Text(stringResource(R.string.paywall_start_btn), style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(Modifier.height(8.dp))
                TextButton(
                    onClick = { viewModel.restore() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.paywall_restore_btn), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.paywall_legal_note),
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PremiumFeaturesList() {
    val features = listOf(
        Icons.Default.AllInclusive to stringResource(R.string.paywall_feature_items),
        Icons.Default.Photo to stringResource(R.string.paywall_feature_photos),
        Icons.Default.Cloud to stringResource(R.string.paywall_feature_sync),
        Icons.Default.Group to stringResource(R.string.paywall_feature_family),
        Icons.Default.Checkroom to stringResource(R.string.paywall_feature_wardrobes)
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        features.forEach { (icon, text) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(12.dp))
                Text(text, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun PlanCard(
    title: String,
    price: String,
    badge: String? = null,
    isHighlighted: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val borderColor = if (isSelected) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        border = CardDefaults.outlinedCardBorder().copy(
            // Custom border width based on selection
        ),
        colors = CardDefaults.cardColors(
            containerColor = if (isHighlighted && isSelected)
                MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(if (isSelected) 4.dp else 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(selected = isSelected, onClick = onClick)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                Text(price, style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
            if (badge != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = PremiumGold.copy(alpha = 0.2f)
                ) {
                    Text(
                        badge,
                        style = MaterialTheme.typography.labelLarge,
                        color = PremiumGold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}
