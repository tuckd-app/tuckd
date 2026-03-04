package app.tuckd.data.model

enum class Plan {
    FREE, PREMIUM
}

enum class BillingSource {
    GOOGLE_PLAY, TRIAL, NONE
}

data class EntitlementState(
    val plan: Plan,
    val isTrial: Boolean,
    val trialEndsAt: String?,    // ISO-8601 UTC
    val isActive: Boolean,
    val expiresAt: String?,      // For premium subscription
    val source: BillingSource
) {
    val isPremium: Boolean get() = plan == Plan.PREMIUM && isActive
    val isFreeTier: Boolean get() = !isPremium

    companion object {
        val FREE = EntitlementState(
            plan = Plan.FREE,
            isTrial = false,
            trialEndsAt = null,
            isActive = true,
            expiresAt = null,
            source = BillingSource.NONE
        )
    }
}

sealed class LimitCheckResult {
    object Allowed : LimitCheckResult()
    data class Blocked(val limitType: LimitType) : LimitCheckResult()
}

enum class LimitType {
    MAX_ITEMS,
    MAX_WARDROBES,
    MAX_PHOTOS_PER_ITEM,
    CLOUD_SYNC,
    SHARING
}
