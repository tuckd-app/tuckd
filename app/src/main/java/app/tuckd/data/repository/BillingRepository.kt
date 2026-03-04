package app.tuckd.data.repository

import android.app.Activity
import app.tuckd.data.model.EntitlementState
import kotlinx.coroutines.flow.Flow

data class SubscriptionProduct(
    val productId: String,
    val title: String,
    val description: String,
    val price: String,
    val billingPeriod: BillingPeriod
)

enum class BillingPeriod { MONTHLY, ANNUAL }

interface BillingRepository {
    /** Current entitlement state (live, updates after purchase/restore). */
    val entitlementState: Flow<EntitlementState>

    /** Available subscription products from Play Store. */
    suspend fun getProducts(): Result<List<SubscriptionProduct>>

    /** Launch purchase flow for a product. */
    suspend fun purchaseSubscription(activity: Activity, productId: String): Result<Unit>

    /** Restore purchases (e.g., after reinstall). */
    suspend fun restorePurchases(): Result<EntitlementState>

    /** Initialize billing client connection. */
    suspend fun connect(): Result<Unit>

    /** Disconnect billing client. */
    fun disconnect()
}
