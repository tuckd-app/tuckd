package app.tuckd.data.sync

import app.tuckd.data.local.dao.ClothingItemDao
import app.tuckd.data.local.dao.WardrobeDao
import app.tuckd.data.local.entities.ClothingItemEntity
import app.tuckd.data.local.entities.WardrobeEntity
import app.tuckd.data.model.MemberRole
import app.tuckd.data.remote.SupabaseClientProvider
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Manages Supabase Realtime subscriptions for real-time family sync (P1-07).
 *
 * Subscribes to clothing_items and wardrobes tables for the active wardrobe.
 * On remote changes — updates local Room cache immediately.
 *
 * Lifecycle: call [start] after wardrobe selection, [stop] on sign-out or wardrobe switch.
 */
@Singleton
class RealtimeSubscriptionManager @Inject constructor(
    private val clothingItemDao: ClothingItemDao,
    private val wardrobeDao: WardrobeDao
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var subscriptionJob: Job? = null

    /**
     * Start real-time sync for the given wardrobe.
     * Cancels any previous subscription first.
     */
    suspend fun start(wardrobeId: String) {
        stop()
        val supabase = SupabaseClientProvider.client
        runCatching { supabase.realtime.connect() }

        subscriptionJob = scope.launch {
            val itemsChannel = supabase.realtime.channel("items-$wardrobeId")
            val wardrobeChannel = supabase.realtime.channel("wardrobe-$wardrobeId")

            itemsChannel
                .postgresChangeFlow<PostgresAction>(schema = "public") {
                    table = "clothing_items"
                    filter = "wardrobe_id=eq.$wardrobeId"
                }
                .onEach { action -> runCatching { handleItemAction(action) } }
                .launchIn(this)

            wardrobeChannel
                .postgresChangeFlow<PostgresAction>(schema = "public") {
                    table = "wardrobes"
                    filter = "id=eq.$wardrobeId"
                }
                .onEach { action -> runCatching { handleWardrobeAction(action) } }
                .launchIn(this)

            itemsChannel.subscribe()
            wardrobeChannel.subscribe()
        }
    }

    /** Stop all active subscriptions. */
    fun stop() {
        subscriptionJob?.cancel()
        subscriptionJob = null
    }

    // ── Handlers ─────────────────────────────────────────────────────────────

    private suspend fun handleItemAction(action: PostgresAction) {
        when (action) {
            is PostgresAction.Insert -> action.decodeRecord<ItemRealtimeDto>()
                .let { clothingItemDao.insert(it.toEntity()) }
            is PostgresAction.Update -> action.decodeRecord<ItemRealtimeDto>()
                .let { clothingItemDao.insert(it.toEntity()) }
            is PostgresAction.Delete -> action.decodeOldRecord<IdDto>()
                .let { clothingItemDao.deleteById(it.id) }
            else -> Unit
        }
    }

    private suspend fun handleWardrobeAction(action: PostgresAction) {
        when (action) {
            is PostgresAction.Insert -> handleWardrobeUpsert(action.decodeRecord())
            is PostgresAction.Update -> handleWardrobeUpsert(action.decodeRecord())
            is PostgresAction.Delete -> action.decodeOldRecord<IdDto>()
                .let { wardrobeDao.deleteById(it.id) }
            else -> Unit
        }
    }

    private suspend fun handleWardrobeUpsert(dto: WardrobeRealtimeDto) {
        // Preserve the existing role from local cache; the Realtime payload
        // doesn't include wardrobe_members join data.
        val existingRole = wardrobeDao.getById(dto.id)?.currentUserRole
            ?: MemberRole.MEMBER.name
        wardrobeDao.insert(dto.toEntity(existingRole))
    }

    // ── DTOs matching Supabase table columns ──────────────────────────────────

    @Serializable
    private data class IdDto(val id: String = "")

    @Serializable
    private data class ItemRealtimeDto(
        val id: String = "",
        val wardrobe_id: String = "",
        val created_by: String = "",
        val name: String = "",
        val item_type: String = "",
        val size: String = "",
        val location: String = "",
        val tags: List<String> = emptyList(),
        val notes: String = "",
        val season: String = "",
        val color: String = "",
        val brand: String = "",
        val is_archived: Boolean = false,
        val archived_at: String? = null,
        val created_at: String = "",
        val updated_at: String = ""
    ) {
        fun toEntity() = ClothingItemEntity(
            id = id, wardrobeId = wardrobe_id, createdBy = created_by,
            name = name, itemType = item_type, size = size, location = location,
            tags = tags, notes = notes, season = season, color = color, brand = brand,
            isArchived = is_archived, archivedAt = archived_at,
            createdAt = created_at, updatedAt = updated_at
        )
    }

    @Serializable
    private data class WardrobeRealtimeDto(
        val id: String = "",
        val name: String = "",
        val description: String = "",
        val owner_id: String = "",
        val icon: String = "👗",
        val is_default: Boolean = false,
        val items_count: Int = 0,
        val created_at: String = "",
        val updated_at: String = ""
    ) {
        fun toEntity(currentUserRole: String) = WardrobeEntity(
            id = id, name = name, description = description, ownerId = owner_id,
            icon = icon, isDefault = is_default, itemsCount = items_count,
            currentUserRole = currentUserRole, createdAt = created_at, updatedAt = updated_at
        )
    }
}
