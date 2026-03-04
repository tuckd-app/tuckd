package app.tuckd.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import app.tuckd.data.local.dao.ClothingItemDao
import app.tuckd.data.local.dao.SyncQueueDao
import app.tuckd.data.local.dao.WardrobeDao
import app.tuckd.data.local.entities.ClothingItemEntity
import app.tuckd.data.local.entities.SyncQueueEntity
import app.tuckd.data.local.entities.WardrobeEntity

@Database(
    entities = [
        ClothingItemEntity::class,
        WardrobeEntity::class,
        SyncQueueEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class TuckdDatabase : RoomDatabase() {
    abstract fun clothingItemDao(): ClothingItemDao
    abstract fun wardrobeDao(): WardrobeDao
    abstract fun syncQueueDao(): SyncQueueDao
}
