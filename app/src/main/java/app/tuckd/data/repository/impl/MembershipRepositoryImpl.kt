package app.tuckd.data.repository.impl

import app.tuckd.data.model.MemberRole
import app.tuckd.data.model.WardrobeMember
import app.tuckd.data.remote.SupabaseClientProvider
import app.tuckd.data.repository.MembershipRepository
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.Serializable
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
private data class MemberDto(
    val id: String = "",
    val wardrobe_id: String = "",
    val user_id: String = "",
    val role: String = "member",
    val joined_at: String = ""
)

@Singleton
class MembershipRepositoryImpl @Inject constructor() : MembershipRepository {

    private val supabase get() = SupabaseClientProvider.client

    override fun getMembers(wardrobeId: String): Flow<List<WardrobeMember>> = flow {
        val members = supabase.postgrest
            .from("wardrobe_members")
            .select { filter { eq("wardrobe_id", wardrobeId) } }
            .decodeList<MemberDto>()
        emit(members.map { it.toDomain() })
    }

    override suspend fun updateRole(
        wardrobeId: String,
        userId: String,
        newRole: MemberRole
    ): Result<Unit> = runCatching {
        supabase.postgrest.from("wardrobe_members").update(
            mapOf("role" to newRole.name.lowercase())
        ) {
            filter { eq("wardrobe_id", wardrobeId); eq("user_id", userId) }
        }
    }

    override suspend fun removeMember(wardrobeId: String, userId: String): Result<Unit> =
        runCatching {
            supabase.postgrest.from("wardrobe_members").delete {
                filter { eq("wardrobe_id", wardrobeId); eq("user_id", userId) }
            }
        }

    override suspend fun leaveWardrobe(wardrobeId: String): Result<Unit> = runCatching {
        val userId = supabase.auth.currentUserOrNull()?.id ?: error("Not authenticated")
        removeMember(wardrobeId, userId).getOrThrow()
    }

    private fun MemberDto.toDomain() = WardrobeMember(
        id = id,
        wardrobeId = wardrobe_id,
        userId = user_id,
        role = runCatching { MemberRole.valueOf(role.uppercase()) }.getOrDefault(MemberRole.MEMBER),
        joinedAt = joined_at
    )
}
