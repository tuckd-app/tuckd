package app.tuckd.data.repository

import app.tuckd.data.model.Invitation
import app.tuckd.data.model.MemberRole
import kotlinx.coroutines.flow.Flow

interface InviteRepository {
    /** All active invitations for a wardrobe. */
    fun getInvitations(wardrobeId: String): Flow<List<Invitation>>

    /** Create a new invitation. */
    suspend fun createInvitation(
        wardrobeId: String,
        role: MemberRole,
        maxUses: Int,
        expiresInHours: Int?
    ): Result<Invitation>

    /** Revoke/deactivate an invitation. */
    suspend fun revokeInvitation(invitationId: String): Result<Unit>

    /**
     * Resolve an invite code — returns Invitation info for preview.
     * Does NOT join the wardrobe yet.
     */
    suspend fun resolveCode(code: String): Result<Invitation>

    /**
     * Accept an invitation and join the wardrobe.
     * This is an atomic server-side operation (RPC).
     */
    suspend fun acceptInvitation(code: String): Result<String>  // Returns wardrobeId
}
