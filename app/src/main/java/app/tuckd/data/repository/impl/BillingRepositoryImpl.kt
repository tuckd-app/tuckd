package app.tuckd.data.repository.impl

import android.app.Activity
import android.content.Context
import app.tuckd.data.model.BillingSource
import app.tuckd.data.model.EntitlementState
import app.tuckd.data.model.Plan
import app.tuckd.data.remote.SupabaseClientProvider
import app.tuckd.data.repository.BillingPeriod
import app.tuckd.data.repository.BillingRepository
import app.tuckd.data.repository.SubscriptionProduct
import com.android.billingclient.api.*
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

@Singleton
class BillingRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : BillingRepository {

    companion object {
        const val PRODUCT_MONTHLY = "tuckd_premium_monthly"
        const val PRODUCT_ANNUAL = "tuckd_premium_annual"
    }

    private val _entitlementState = MutableStateFlow(EntitlementState.FREE)
    override val entitlementState: Flow<EntitlementState> = _entitlementState.asStateFlow()

    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        if (billingResult.responseCode == BillingClient.BillingResponseCode.OK && purchases != null) {
            purchases.forEach { handlePurchase(it) }
        }
    }

    private val billingClient = BillingClient.newBuilder(context)
        .setListener(purchasesUpdatedListener)
        .enablePendingPurchases()
        .build()

    override suspend fun connect(): Result<Unit> = suspendCancellableCoroutine { cont ->
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    cont.resume(Result.success(Unit))
                } else {
                    cont.resume(Result.failure(Exception("Billing setup failed: ${billingResult.debugMessage}")))
                }
            }
            override fun onBillingServiceDisconnected() {
                // Billing client will try to reconnect automatically
            }
        })
    }

    override fun disconnect() {
        billingClient.endConnection()
    }

    override suspend fun getProducts(): Result<List<SubscriptionProduct>> = runCatching {
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(
                listOf(PRODUCT_MONTHLY, PRODUCT_ANNUAL).map { productId ->
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(productId)
                        .setProductType(BillingClient.ProductType.SUBS)
                        .build()
                }
            )
            .build()

        val result = suspendCancellableCoroutine<ProductDetailsResult> { cont ->
            billingClient.queryProductDetailsAsync(params) { result ->
                cont.resume(result)
            }
        }

        result.productDetailsList?.mapNotNull { details ->
            val offerDetails = details.subscriptionOfferDetails?.firstOrNull() ?: return@mapNotNull null
            val pricingPhase = offerDetails.pricingPhases.pricingPhaseList.lastOrNull() ?: return@mapNotNull null
            SubscriptionProduct(
                productId = details.productId,
                title = details.title,
                description = details.description,
                price = pricingPhase.formattedPrice,
                billingPeriod = if (details.productId == PRODUCT_ANNUAL) BillingPeriod.ANNUAL else BillingPeriod.MONTHLY
            )
        } ?: emptyList()
    }

    override suspend fun purchaseSubscription(activity: Activity, productId: String): Result<Unit> =
        runCatching {
            val params = QueryProductDetailsParams.newBuilder()
                .setProductList(listOf(
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(productId)
                        .setProductType(BillingClient.ProductType.SUBS)
                        .build()
                ))
                .build()

            val productDetailsResult = suspendCancellableCoroutine<ProductDetailsResult> { cont ->
                billingClient.queryProductDetailsAsync(params) { cont.resume(it) }
            }

            val productDetails = productDetailsResult.productDetailsList?.firstOrNull()
                ?: error("Product $productId not found")

            val offerToken = productDetails.subscriptionOfferDetails?.firstOrNull()?.offerToken
                ?: error("No offer available")

            val flowParams = BillingFlowParams.newBuilder()
                .setProductDetailsParamsList(listOf(
                    BillingFlowParams.ProductDetailsParams.newBuilder()
                        .setProductDetails(productDetails)
                        .setOfferToken(offerToken)
                        .build()
                ))
                .build()

            billingClient.launchBillingFlow(activity, flowParams)
        }

    override suspend fun restorePurchases(): Result<EntitlementState> = runCatching {
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()

        val result = suspendCancellableCoroutine<PurchasesResult> { cont ->
            billingClient.queryPurchasesAsync(params) { cont.resume(it) }
        }

        val activePurchase = result.purchasesList.firstOrNull {
            it.purchaseState == Purchase.PurchaseState.PURCHASED
        }

        if (activePurchase != null) {
            val entitlement = EntitlementState(
                plan = Plan.PREMIUM,
                isTrial = false,
                trialEndsAt = null,
                isActive = true,
                expiresAt = null,
                source = BillingSource.GOOGLE_PLAY
            )
            _entitlementState.value = entitlement
            syncPremiumStatus(isPremium = true)
            entitlement
        } else {
            // Нет активной подписки — убедиться что сервер тоже знает об этом
            syncPremiumStatus(isPremium = false)
            _entitlementState.value = EntitlementState.FREE
            EntitlementState.FREE
        }
    }

    private fun handlePurchase(purchase: Purchase) {
        if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
            val entitlement = EntitlementState(
                plan = Plan.PREMIUM,
                isTrial = false,
                trialEndsAt = null,
                isActive = true,
                expiresAt = null,
                source = BillingSource.GOOGLE_PLAY
            )
            _entitlementState.value = entitlement

            // Acknowledge the purchase if not already acknowledged
            if (!purchase.isAcknowledged) {
                val ackParams = AcknowledgePurchaseParams.newBuilder()
                    .setPurchaseToken(purchase.purchaseToken)
                    .build()
                billingClient.acknowledgePurchase(ackParams) { }
            }

            // Sync premium status to Supabase so server-side triggers can enforce limits correctly
            syncPremiumStatus(isPremium = true)
        }
    }

    /**
     * Обновляет поле users.is_premium в Supabase после покупки или восстановления подписки.
     * Это необходимо для корректной работы server-side триггеров лимитов (004_functions_and_limits.sql).
     */
    private fun syncPremiumStatus(isPremium: Boolean) {
        val supabase = SupabaseClientProvider.client
        val userId = supabase.auth.currentUserOrNull()?.id ?: return
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                supabase.postgrest.from("users").update(
                    mapOf("is_premium" to isPremium)
                ) { filter { eq("id", userId) } }
            }
        }
    }
}
