package app.tuckd.data.repository

import android.net.Uri
import app.tuckd.data.model.ClothingItem
import app.tuckd.data.model.LimitCheckResult
import kotlinx.coroutines.flow.Flow

interface InventoryRepository {
    /** Active (non-archived) items in a wardrobe. */
    fun getActiveItems(wardrobeId: String): Flow<List<ClothingItem>>

    /** Archived items in a wardrobe. */
    fun getArchivedItems(wardrobeId: String): Flow<List<ClothingItem>>

    /** Full-text search across active items. */
    fun searchItems(wardrobeId: String, query: String): Flow<List<ClothingItem>>

    /** Single item as a Flow (live). */
    fun getItemById(itemId: String): Flow<ClothingItem?>

    /** Add new item with optional photo URIs. */
    suspend fun addItem(item: ClothingItem, photoUris: List<Uri>): Result<String>

    /** Update existing item (replaces content), upload new photos, delete removed ones. */
    suspend fun updateItem(
        item: ClothingItem,
        newPhotoUris: List<Uri>,
        photosToDelete: List<String>
    ): Result<Unit>

    /** Soft-delete (archive) an item. */
    suspend fun archiveItem(itemId: String): Result<Unit>

    /** Restore an archived item. */
    suspend fun unarchiveItem(itemId: String): Result<Unit>

    /** Permanently delete item and its photos. */
    suspend fun deleteItem(itemId: String): Result<Unit>

    /** Get distinct types for filter dropdowns. */
    fun getAllItemTypes(wardrobeId: String): Flow<List<String>>

    /** Get distinct locations for filter dropdowns. */
    fun getAllLocations(wardrobeId: String): Flow<List<String>>

    /** Get distinct sizes for filter dropdowns. */
    fun getAllSizes(wardrobeId: String): Flow<List<String>>

    /** Current item count (active) for limit enforcement. */
    fun getActiveCount(wardrobeId: String): Flow<Int>

    /** Check if adding an item is allowed under current entitlement. */
    suspend fun checkAddItemLimit(wardrobeId: String): LimitCheckResult

    /** Check if adding a photo is allowed. */
    suspend fun checkAddPhotoLimit(itemId: String): LimitCheckResult

    /** Sync all items from Supabase to local Room cache. */
    suspend fun syncFromRemote(wardrobeId: String): Result<Unit>
}
