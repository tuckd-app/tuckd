package app.tuckd.data.model

data class UsageLimits(
    val maxItems: Int,
    val maxWardrobes: Int,
    val maxPhotosPerItem: Int,
    val cloudSyncEnabled: Boolean,
    val sharingEnabled: Boolean
) {
    companion object {
        val FREE = UsageLimits(
            maxItems = 50,
            maxWardrobes = 1,
            maxPhotosPerItem = 1,
            cloudSyncEnabled = false,
            sharingEnabled = false
        )

        val PREMIUM = UsageLimits(
            maxItems = Int.MAX_VALUE,
            maxWardrobes = 10,
            maxPhotosPerItem = 3,
            cloudSyncEnabled = true,
            sharingEnabled = true
        )

        fun forEntitlement(entitlement: EntitlementState): UsageLimits =
            if (entitlement.isPremium) PREMIUM else FREE
    }
}
