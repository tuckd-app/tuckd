package app.tuckd.data.local.dao

import androidx.room.*
import app.tuckd.data.local.entities.ClothingItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ClothingItemDao {

    // Insert / Update
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ClothingItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<ClothingItemEntity>)

    @Update
    suspend fun update(item: ClothingItemEntity)

    // Delete
    @Delete
    suspend fun delete(item: ClothingItemEntity)

    @Query("DELETE FROM clothing_items WHERE id = :itemId")
    suspend fun deleteById(itemId: String)

    @Query("DELETE FROM clothing_items WHERE wardrobe_id = :wardrobeId")
    suspend fun deleteByWardrobeId(wardrobeId: String)

    @Query("DELETE FROM clothing_items")
    suspend fun deleteAll()

    // Queries
    @Query("SELECT * FROM clothing_items WHERE wardrobe_id = :wardrobeId AND is_archived = 0 ORDER BY updated_at DESC")
    fun getAllActive(wardrobeId: String): Flow<List<ClothingItemEntity>>

    @Query("SELECT * FROM clothing_items WHERE wardrobe_id = :wardrobeId AND is_archived = 1 ORDER BY archived_at DESC")
    fun getAllArchived(wardrobeId: String): Flow<List<ClothingItemEntity>>

    @Query("SELECT * FROM clothing_items WHERE id = :itemId")
    fun getByIdFlow(itemId: String): Flow<ClothingItemEntity?>

    @Query("SELECT * FROM clothing_items WHERE id = :itemId")
    suspend fun getById(itemId: String): ClothingItemEntity?

    @Query("SELECT * FROM clothing_items WHERE wardrobe_id = :wardrobeId")
    suspend fun getAllByWardrobeIdSync(wardrobeId: String): List<ClothingItemEntity>

    // Search (6 fields like Majordomo)
    @Query("""
        SELECT * FROM clothing_items
        WHERE wardrobe_id = :wardrobeId
          AND is_archived = 0
          AND (
            name LIKE '%' || :query || '%' OR
            item_type LIKE '%' || :query || '%' OR
            size LIKE '%' || :query || '%' OR
            location LIKE '%' || :query || '%' OR
            notes LIKE '%' || :query || '%' OR
            brand LIKE '%' || :query || '%'
          )
        ORDER BY updated_at DESC
    """)
    fun search(wardrobeId: String, query: String): Flow<List<ClothingItemEntity>>

    // Filters
    @Query("SELECT * FROM clothing_items WHERE wardrobe_id = :wardrobeId AND item_type = :type AND is_archived = 0")
    fun getByType(wardrobeId: String, type: String): Flow<List<ClothingItemEntity>>

    @Query("SELECT * FROM clothing_items WHERE wardrobe_id = :wardrobeId AND location = :location AND is_archived = 0")
    fun getByLocation(wardrobeId: String, location: String): Flow<List<ClothingItemEntity>>

    // Distinct values for filter dropdowns
    @Query("SELECT DISTINCT item_type FROM clothing_items WHERE wardrobe_id = :wardrobeId AND is_archived = 0 ORDER BY item_type")
    fun getAllItemTypes(wardrobeId: String): Flow<List<String>>

    @Query("SELECT DISTINCT location FROM clothing_items WHERE wardrobe_id = :wardrobeId AND is_archived = 0 ORDER BY location")
    fun getAllLocations(wardrobeId: String): Flow<List<String>>

    @Query("SELECT DISTINCT size FROM clothing_items WHERE wardrobe_id = :wardrobeId AND is_archived = 0 ORDER BY size")
    fun getAllSizes(wardrobeId: String): Flow<List<String>>

    // Archive
    @Query("UPDATE clothing_items SET is_archived = :archived, archived_at = :archivedAt, updated_at = :updatedAt WHERE id = :itemId")
    suspend fun setArchived(itemId: String, archived: Boolean, archivedAt: String?, updatedAt: String)

    // Counts
    @Query("SELECT COUNT(*) FROM clothing_items WHERE wardrobe_id = :wardrobeId AND is_archived = 0")
    fun getActiveCount(wardrobeId: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM clothing_items WHERE wardrobe_id = :wardrobeId AND is_archived = 1")
    fun getArchivedCount(wardrobeId: String): Flow<Int>
}
