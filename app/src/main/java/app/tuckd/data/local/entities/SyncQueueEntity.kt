package app.tuckd.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Represents a pending write operation that failed to reach Supabase (e.g. offline).
 * Processed by [app.tuckd.data.repository.impl.SyncRepositoryImpl.flush] when connectivity returns.
 */
@Entity(tableName = "sync_queue")
data class SyncQueueEntity(
    @PrimaryKey val id: String,
    /** ID of the affected entity (clothing item). */
    val entityId: String,
    /** "UPSERT" or "DELETE" */
    val operationType: String,
    val wardrobeId: String,
    val createdAt: String,
    val retryCount: Int = 0
)
