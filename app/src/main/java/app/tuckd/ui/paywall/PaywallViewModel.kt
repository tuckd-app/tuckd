package app.tuckd.ui.paywall

import android.app.Activity
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.tuckd.R
import app.tuckd.data.repository.BillingPeriod
import app.tuckd.data.repository.BillingRepository
import app.tuckd.data.repository.impl.BillingRepositoryImpl
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PaywallUiState(
    val selectedPlan: String = "annual",
    val isLoadingProducts: Boolean = true,
    val isPurchasing: Boolean = false,
    val purchaseSuccess: Boolean = false,
    val error: String? = null,
    // Реальные цены из Google Play (пустые — показываем fallback из ресурсов)
    val monthlyPrice: String = "",
    val annualPrice: String = ""
)

@HiltViewModel
class PaywallViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val billingRepository: BillingRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(PaywallUiState())
    val uiState: StateFlow<PaywallUiState> = _uiState

    fun loadProducts() {
        viewModelScope.launch {
            billingRepository.connect()
            billingRepository.getProducts()
                .onSuccess { products ->
                    val monthly = products.firstOrNull { it.billingPeriod == BillingPeriod.MONTHLY }
                    val annual = products.firstOrNull { it.billingPeriod == BillingPeriod.ANNUAL }
                    _uiState.value = _uiState.value.copy(
                        isLoadingProducts = false,
                        monthlyPrice = monthly?.price ?: "",
                        annualPrice = annual?.price ?: ""
                    )
                }
                .onFailure { _uiState.value = _uiState.value.copy(isLoadingProducts = false) }
        }
    }

    fun selectPlan(plan: String) {
        _uiState.value = _uiState.value.copy(selectedPlan = plan)
    }

    fun purchase(activity: Activity, plan: String) {
        val productId = if (plan == "annual") BillingRepositoryImpl.PRODUCT_ANNUAL
        else BillingRepositoryImpl.PRODUCT_MONTHLY

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isPurchasing = true)
            billingRepository.purchaseSubscription(activity, productId)
                .onSuccess { _uiState.value = _uiState.value.copy(isPurchasing = false, purchaseSuccess = true) }
                .onFailure {
                    _uiState.value = _uiState.value.copy(
                        isPurchasing = false,
                        error = it.message ?: context.getString(R.string.paywall_purchase_error)
                    )
                }
        }
    }

    fun restore() {
        viewModelScope.launch {
            billingRepository.restorePurchases()
                .onSuccess { _uiState.value = _uiState.value.copy(purchaseSuccess = true) }
                .onFailure { _uiState.value = _uiState.value.copy(error = context.getString(R.string.paywall_restore_not_found)) }
        }
    }

    fun clearError() { _uiState.value = _uiState.value.copy(error = null) }
}
