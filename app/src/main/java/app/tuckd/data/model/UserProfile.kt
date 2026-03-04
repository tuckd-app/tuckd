package app.tuckd.data.model

data class UserProfile(
    val id: String,
    val email: String,
    val displayName: String,
    val avatarUrl: String?,
    val entitlement: EntitlementState,
    val trialState: TrialState,
    val createdAt: String
)

data class TrialState(
    val isActive: Boolean,
    val endsAt: String?,         // ISO-8601 UTC
    val daysRemaining: Int
)
