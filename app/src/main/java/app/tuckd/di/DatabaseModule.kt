package app.tuckd.di

import android.content.Context
import androidx.room.Room
import app.tuckd.data.local.TuckdDatabase
import app.tuckd.data.local.dao.ClothingItemDao
import app.tuckd.data.local.dao.SyncQueueDao
import app.tuckd.data.local.dao.WardrobeDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): TuckdDatabase =
        Room.databaseBuilder(
            context,
            TuckdDatabase::class.java,
            "tuckd_database"
        )
            .fallbackToDestructiveMigration(true)
            .build()

    @Provides
    fun provideClothingItemDao(db: TuckdDatabase): ClothingItemDao = db.clothingItemDao()

    @Provides
    fun provideWardrobeDao(db: TuckdDatabase): WardrobeDao = db.wardrobeDao()

    @Provides
    fun provideSyncQueueDao(db: TuckdDatabase): SyncQueueDao = db.syncQueueDao()
}
