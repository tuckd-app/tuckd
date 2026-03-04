package app.tuckd.data.repository

import app.tuckd.data.local.entities.ClothingItemEntity
import app.tuckd.data.model.SyncDiagnostics
import kotlinx.coroutines.flow.Flow

/**
 * Manages the offline sync queue and exposes sync diagnostics (P1-06).
 *
 * Operations that fail to reach Supabase are enqueued here and flushed
 * the next time connectivity is restored.
 */
interface SyncRepository {

    /** Live count of pending operations + last sync metadata. */
    val diagnostics: Flow<SyncDiagnostics>

    /** Queue an item upsert (insert or update) for later remote sync. */
    suspend fun enqueueUpsert(item: ClothingItemEntity)

    /** Queue an item deletion for later remote sync. */
    suspend fun enqueueDelete(itemId: String, wardrobeId: String)

    /**
     * Process all queued operations against Supabase.
     * Successfully flushed operations are removed from the queue.
     *
     * @return count of operations successfully processed.
     */
    suspend fun flush(): Result<Int>
}
