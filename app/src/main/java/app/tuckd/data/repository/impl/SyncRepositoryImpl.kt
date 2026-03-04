package app.tuckd.data.repository.impl

import app.tuckd.data.local.dao.ClothingItemDao
import app.tuckd.data.local.dao.SyncQueueDao
import app.tuckd.data.local.entities.ClothingItemEntity
import app.tuckd.data.local.entities.SyncQueueEntity
import app.tuckd.data.model.SyncDiagnostics
import app.tuckd.data.remote.SupabaseClientProvider
import app.tuckd.data.repository.SyncRepository
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SyncRepositoryImpl @Inject constructor(
    private val syncQueueDao: SyncQueueDao,
    private val clothingItemDao: ClothingItemDao
) : SyncRepository {

    private val supabase get() = SupabaseClientProvider.client

    private var lastSyncAt: String? = null
    private var lastError: String? = null

    override val diagnostics: Flow<SyncDiagnostics> = syncQueueDao.count().map { count ->
        SyncDiagnostics(
            lastSyncAt = lastSyncAt,
            pendingChanges = count,
            lastError = lastError,
            isOffline = false
        )
    }

    override suspend fun enqueueUpsert(item: ClothingItemEntity) {
        syncQueueDao.insert(
            SyncQueueEntity(
                id = UUID.randomUUID().toString(),
                entityId = item.id,
                operationType = "UPSERT",
                wardrobeId = item.wardrobeId,
                createdAt = Instant.now().toString()
            )
        )
    }

    override suspend fun enqueueDelete(itemId: String, wardrobeId: String) {
        syncQueueDao.insert(
            SyncQueueEntity(
                id = UUID.randomUUID().toString(),
                entityId = itemId,
                operationType = "DELETE",
                wardrobeId = wardrobeId,
                createdAt = Instant.now().toString()
            )
        )
    }

    override suspend fun flush(): Result<Int> = runCatching {
        val ops = syncQueueDao.getAll()
        var processed = 0
        for (op in ops) {
            val success = runCatching {
                when (op.operationType) {
                    "UPSERT" -> {
                        val entity = clothingItemDao.getById(op.entityId)
                            ?: return@runCatching // deleted locally while queued — skip
                        supabase.postgrest.from("clothing_items").upsert(entity.toSupabaseMap())
                    }
                    "DELETE" -> {
                        supabase.postgrest.from("clothing_items").delete {
                            filter { eq("id", op.entityId) }
                        }
                    }
                }
            }.isSuccess

            if (success) {
                syncQueueDao.deleteById(op.id)
                processed++
            } else {
                syncQueueDao.incrementRetry(op.id)
            }
        }
        lastSyncAt = Instant.now().toString()
        processed
    }.also { result ->
        lastError = result.exceptionOrNull()?.message
    }

    // ── Supabase payload mapper ───────────────────────────────────────────────

    private fun ClothingItemEntity.toSupabaseMap(): Map<String, Any?> = mapOf(
        "id" to id,
        "wardrobe_id" to wardrobeId,
        "created_by" to createdBy,
        "name" to name,
        "item_type" to itemType,
        "size" to size,
        "location" to location,
        "tags" to tags,
        "notes" to notes,
        "season" to season,
        "color" to color,
        "brand" to brand,
        "is_archived" to isArchived,
        "archived_at" to archivedAt,
        "created_at" to createdAt,
        "updated_at" to updatedAt
    )
}
