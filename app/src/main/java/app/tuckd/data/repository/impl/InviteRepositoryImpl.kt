package app.tuckd.data.repository.impl

import app.tuckd.data.model.Invitation
import app.tuckd.data.model.MemberRole
import app.tuckd.data.remote.SupabaseClientProvider
import app.tuckd.data.repository.InviteRepository
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
private data class InvitationDto(
    val id: String = "",
    val wardrobe_id: String = "",
    val code: String = "",
    val created_by: String = "",
    val role: String = "member",
    val expires_at: String? = null,
    val max_uses: Int = 1,
    val uses_count: Int = 0,
    val is_active: Boolean = true,
    val created_at: String = ""
)

@Singleton
class InviteRepositoryImpl @Inject constructor() : InviteRepository {

    private val supabase get() = SupabaseClientProvider.client

    override fun getInvitations(wardrobeId: String): Flow<List<Invitation>> = flow {
        val dtos = supabase.postgrest
            .from("invitations")
            .select { filter { eq("wardrobe_id", wardrobeId); eq("is_active", true) } }
            .decodeList<InvitationDto>()
        emit(dtos.map { it.toDomain("") })
    }

    override suspend fun createInvitation(
        wardrobeId: String,
        role: MemberRole,
        maxUses: Int,
        expiresInHours: Int?
    ): Result<Invitation> = runCatching {
        val expiresAt = expiresInHours?.let {
            Instant.now().plus(it.toLong(), ChronoUnit.HOURS).toString()
        }
        val dto = supabase.postgrest
            .from("invitations")
            .insert(mapOf(
                "wardrobe_id" to wardrobeId,
                "role" to role.name.lowercase(),
                "max_uses" to maxUses,
                "expires_at" to expiresAt
            )) { select() }
            .decodeSingle<InvitationDto>()
        dto.toDomain("")
    }

    override suspend fun revokeInvitation(invitationId: String): Result<Unit> = runCatching {
        supabase.postgrest.from("invitations").update(mapOf("is_active" to false)) {
            filter { eq("id", invitationId) }
        }
    }

    override suspend fun resolveCode(code: String): Result<Invitation> = runCatching {
        val dto = supabase.postgrest
            .from("invitations")
            .select { filter { eq("code", code); eq("is_active", true) } }
            .decodeSingle<InvitationDto>()

        // Get wardrobe name
        val wardrobe = supabase.postgrest.from("wardrobes")
            .select { filter { eq("id", dto.wardrobe_id) } }
            .decodeSingle<Map<String, String>>()

        dto.toDomain(wardrobe["name"] ?: "")
    }

    override suspend fun acceptInvitation(code: String): Result<String> = runCatching {
        // Call server-side RPC for atomic invite acceptance
        val result = supabase.postgrest.rpc(
            "accept_invite",
            mapOf("invite_code" to code)
        )
        result.data  // Returns wardrobe_id
    }

    private fun InvitationDto.toDomain(wardrobeName: String) = Invitation(
        id = id,
        wardrobeId = wardrobe_id,
        wardrobeName = wardrobeName,
        code = code,
        createdBy = created_by,
        role = runCatching { MemberRole.valueOf(role.uppercase()) }.getOrDefault(MemberRole.MEMBER),
        expiresAt = expires_at,
        maxUses = max_uses,
        usesCount = uses_count,
        isActive = is_active,
        createdAt = created_at
    )
}
