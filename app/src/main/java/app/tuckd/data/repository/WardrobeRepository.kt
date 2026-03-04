package app.tuckd.data.repository

import app.tuckd.data.model.LimitCheckResult
import app.tuckd.data.model.Wardrobe
import kotlinx.coroutines.flow.Flow

interface WardrobeRepository {
    /** All wardrobes the current user is a member of. */
    fun getAll(): Flow<List<Wardrobe>>

    /** Get single wardrobe by ID. */
    suspend fun getById(wardrobeId: String): Result<Wardrobe>

    /** Create a new wardrobe. */
    suspend fun create(name: String, description: String, icon: String): Result<Wardrobe>

    /** Update wardrobe metadata. */
    suspend fun update(wardrobeId: String, name: String, description: String, icon: String): Result<Wardrobe>

    /** Delete wardrobe (owner only). */
    suspend fun delete(wardrobeId: String): Result<Unit>

    /** Set as the active/selected wardrobe locally. */
    suspend fun setActive(wardrobeId: String)

    /** Get currently active wardrobe ID from DataStore. */
    suspend fun getActiveId(): String?

    /** Sync wardrobes from remote (Supabase) to local Room cache. */
    suspend fun syncFromRemote(): Result<Unit>

    /**
     * Проверяет, может ли текущий пользователь создать ещё один гардероб.
     * Free: лимит 1. Premium: лимит 10.
     */
    suspend fun checkCreateLimit(): LimitCheckResult
}
