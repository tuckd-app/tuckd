package app.tuckd.data.repository.impl

import app.tuckd.data.model.EntitlementState
import app.tuckd.data.model.TrialState
import app.tuckd.data.model.UserProfile
import app.tuckd.data.remote.SupabaseClientProvider
import app.tuckd.data.repository.BillingRepository
import app.tuckd.data.repository.SessionRepository
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.IDToken
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.postgrest.postgrest
import java.time.Instant
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionRepositoryImpl @Inject constructor(
    private val billingRepository: BillingRepository
) : SessionRepository {

    private val supabase get() = SupabaseClientProvider.client

    override val currentUser: Flow<UserProfile?> = combine(
        supabase.auth.sessionStatus,
        billingRepository.entitlementState
    ) { _, entitlement ->
        val user = supabase.auth.currentSessionOrNull()?.user ?: return@combine null
        user.toUserProfile(entitlement)
    }

    override suspend fun isSignedIn(): Boolean =
        supabase.auth.currentSessionOrNull() != null

    override suspend fun signInWithGoogle(idToken: String): Result<UserProfile> = runCatching {
        supabase.auth.signInWith(IDToken) {
            this.idToken = idToken
            provider = Google
        }
        val user = supabase.auth.currentUserOrNull()
            ?: error("Sign in succeeded but user is null")
        val entitlement = billingRepository.entitlementState
            .let { flow -> kotlinx.coroutines.flow.first(flow) }
        user.toUserProfile(entitlement)
    }

    override suspend fun signOut(): Result<Unit> = runCatching {
        supabase.auth.signOut()
    }

    override suspend fun deleteAccount(): Result<Unit> = runCatching {
        supabase.postgrest.rpc("delete_user_account")
        supabase.auth.signOut()
    }

    override suspend fun refreshProfile(): Result<UserProfile> = runCatching {
        supabase.auth.refreshCurrentSession()
        val user = supabase.auth.currentUserOrNull()
            ?: error("No user after refresh")
        val entitlement = kotlinx.coroutines.flow.first(billingRepository.entitlementState)
        user.toUserProfile(entitlement)
    }

    private fun UserInfo.toUserProfile(entitlement: EntitlementState): UserProfile {
        val metadata = userMetadata
        val createdAtStr = createdAt?.toString()
        return UserProfile(
            id = id,
            email = email ?: "",
            displayName = metadata?.get("full_name")?.toString()?.trim('"') ?: email ?: "",
            avatarUrl = metadata?.get("avatar_url")?.toString()?.trim('"'),
            entitlement = entitlement,
            trialState = calculateTrialState(createdAtStr),
            createdAt = createdAtStr ?: ""
        )
    }

    private fun calculateTrialState(createdAtStr: String?): TrialState {
        if (createdAtStr.isNullOrBlank()) return TrialState(false, null, 0)
        return try {
            val createdAt = Instant.parse(createdAtStr)
            val trialEndsAt = createdAt.plus(7, ChronoUnit.DAYS)
            val now = Instant.now()
            val isActive = now.isBefore(trialEndsAt)
            val daysRemaining = if (isActive)
                ChronoUnit.DAYS.between(now, trialEndsAt).toInt().coerceAtLeast(1)
            else 0
            TrialState(
                isActive = isActive,
                endsAt = if (isActive) trialEndsAt.toString() else null,
                daysRemaining = daysRemaining
            )
        } catch (e: Exception) {
            TrialState(false, null, 0)
        }
    }
}
