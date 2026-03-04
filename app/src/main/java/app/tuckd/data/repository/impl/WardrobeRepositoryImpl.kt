package app.tuckd.data.repository.impl

import app.tuckd.data.datastore.AppPreferencesDataStore
import app.tuckd.data.local.dao.WardrobeDao
import app.tuckd.data.local.entities.WardrobeEntity
import app.tuckd.data.model.LimitCheckResult
import app.tuckd.data.model.LimitType
import app.tuckd.data.model.MemberRole
import app.tuckd.data.model.UsageLimits
import app.tuckd.data.model.Wardrobe
import app.tuckd.data.remote.SupabaseClientProvider
import app.tuckd.data.repository.BillingRepository
import app.tuckd.data.repository.WardrobeRepository
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
private data class WardrobeDto(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val owner_id: String = "",
    val icon: String = "👗",
    val is_default: Boolean = false,
    val items_count: Int = 0,
    val created_at: String = "",
    val updated_at: String = ""
)

@Serializable
private data class CreateWardrobeRequest(
    val name: String,
    val description: String,
    val icon: String
)

@Singleton
class WardrobeRepositoryImpl @Inject constructor(
    private val wardrobeDao: WardrobeDao,
    private val prefsDataStore: AppPreferencesDataStore,
    private val billingRepository: BillingRepository
) : WardrobeRepository {

    private val supabase get() = SupabaseClientProvider.client
    private val currentUserId: String? get() = supabase.auth.currentUserOrNull()?.id

    override fun getAll(): Flow<List<Wardrobe>> = wardrobeDao.getAll().map { entities ->
        entities.map { it.toDomain() }
    }

    override suspend fun getById(wardrobeId: String): Result<Wardrobe> = runCatching {
        val entity = wardrobeDao.getById(wardrobeId)
            ?: error("Wardrobe $wardrobeId not found in local cache")
        entity.toDomain()
    }

    override suspend fun create(name: String, description: String, icon: String): Result<Wardrobe> =
        runCatching {
            val dto = supabase.postgrest
                .from("wardrobes")
                .insert(mapOf("name" to name, "description" to description, "icon" to icon)) {
                    select()
                }
                .decodeSingle<WardrobeDto>()
            val wardrobe = dto.toDomain(MemberRole.OWNER)
            wardrobeDao.insert(WardrobeEntity.fromDomain(wardrobe))
            wardrobe
        }

    override suspend fun update(
        wardrobeId: String,
        name: String,
        description: String,
        icon: String
    ): Result<Wardrobe> = runCatching {
        val dto = supabase.postgrest
            .from("wardrobes")
            .update(mapOf("name" to name, "description" to description, "icon" to icon)) {
                filter { eq("id", wardrobeId) }
                select()
            }
            .decodeSingle<WardrobeDto>()
        val existing = wardrobeDao.getById(wardrobeId)
        val updated = dto.toDomain(
            existing?.let { runCatching { MemberRole.valueOf(it.currentUserRole) }.getOrDefault(MemberRole.MEMBER) }
                ?: MemberRole.MEMBER
        )
        wardrobeDao.insert(WardrobeEntity.fromDomain(updated))
        updated
    }

    override suspend fun delete(wardrobeId: String): Result<Unit> = runCatching {
        supabase.postgrest.from("wardrobes").delete {
            filter { eq("id", wardrobeId) }
        }
        wardrobeDao.deleteById(wardrobeId)
    }

    override suspend fun setActive(wardrobeId: String) {
        prefsDataStore.setActiveWardrobeId(wardrobeId)
    }

    override suspend fun getActiveId(): String? =
        prefsDataStore.preferences.first().activeWardrobeId

    // Remote sync — loads from Supabase and writes to Room
    override suspend fun syncFromRemote(): Result<Unit> = runCatching {
        val userId = currentUserId ?: error("Not authenticated")
        val dtos = supabase.postgrest
            .from("wardrobes")
            .select(Columns.raw("*, wardrobe_members!inner(role)")) {
                filter { eq("wardrobe_members.user_id", userId) }
            }
            .decodeList<WardrobeDto>()

        val entities = dtos.map { dto -> WardrobeEntity.fromDomain(dto.toDomain(MemberRole.MEMBER)) }
        wardrobeDao.deleteAll()
        wardrobeDao.insertAll(entities)
    }

    override suspend fun checkCreateLimit(): LimitCheckResult {
        val entitlement = billingRepository.entitlementState.first()
        val limits = UsageLimits.forEntitlement(entitlement)
        val currentCount = wardrobeDao.getCount().first()
        return if (currentCount < limits.maxWardrobes) LimitCheckResult.Allowed
        else LimitCheckResult.Blocked(LimitType.MAX_WARDROBES)
    }

    private fun WardrobeDto.toDomain(role: MemberRole) = Wardrobe(
        id = id,
        name = name,
        description = description,
        ownerId = owner_id,
        icon = icon,
        isDefault = is_default,
        itemsCount = items_count,
        createdAt = created_at,
        updatedAt = updated_at,
        currentUserRole = role
    )
}
