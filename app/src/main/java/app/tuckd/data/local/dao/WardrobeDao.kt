package app.tuckd.data.local.dao

import androidx.room.*
import app.tuckd.data.local.entities.WardrobeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WardrobeDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(wardrobe: WardrobeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(wardrobes: List<WardrobeEntity>)

    @Update
    suspend fun update(wardrobe: WardrobeEntity)

    @Delete
    suspend fun delete(wardrobe: WardrobeEntity)

    @Query("DELETE FROM wardrobes WHERE id = :wardrobeId")
    suspend fun deleteById(wardrobeId: String)

    @Query("DELETE FROM wardrobes")
    suspend fun deleteAll()

    @Query("SELECT * FROM wardrobes ORDER BY is_default DESC, name ASC")
    fun getAll(): Flow<List<WardrobeEntity>>

    @Query("SELECT * FROM wardrobes WHERE id = :wardrobeId")
    suspend fun getById(wardrobeId: String): WardrobeEntity?

    @Query("SELECT * FROM wardrobes WHERE id = :wardrobeId")
    fun getByIdFlow(wardrobeId: String): Flow<WardrobeEntity?>

    @Query("SELECT COUNT(*) FROM wardrobes")
    fun getCount(): Flow<Int>
}
