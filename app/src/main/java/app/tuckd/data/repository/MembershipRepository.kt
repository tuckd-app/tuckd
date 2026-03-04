package app.tuckd.data.repository

import app.tuckd.data.model.MemberRole
import app.tuckd.data.model.WardrobeMember
import kotlinx.coroutines.flow.Flow

interface MembershipRepository {
    /** All members of a wardrobe. */
    fun getMembers(wardrobeId: String): Flow<List<WardrobeMember>>

    /** Update a member's role. */
    suspend fun updateRole(wardrobeId: String, userId: String, newRole: MemberRole): Result<Unit>

    /** Remove a member (owner/admin only). */
    suspend fun removeMember(wardrobeId: String, userId: String): Result<Unit>

    /** Leave a wardrobe (current user leaves). */
    suspend fun leaveWardrobe(wardrobeId: String): Result<Unit>
}
