package app.tuckd.data.repository.impl

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import app.tuckd.data.local.dao.ClothingItemDao
import app.tuckd.data.repository.BackupRepository
import app.tuckd.data.repository.StorageUsage
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import java.io.File
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BackupRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val clothingItemDao: ClothingItemDao
) : BackupRepository {

    private val gson: Gson = GsonBuilder().setPrettyPrinting().create()

    override suspend fun exportJson(wardrobeId: String): Result<Uri> = runCatching {
        val items = clothingItemDao.getAllActive(wardrobeId).first()

        val exportData = mapOf(
            "version" to 1,
            "exported_at" to Instant.now().toString(),
            "wardrobe_id" to wardrobeId,
            "items_count" to items.size,
            "items" to items.map { item ->
                mapOf(
                    "id" to item.id,
                    "name" to item.name,
                    "item_type" to item.itemType,
                    "size" to item.size,
                    "location" to item.location,
                    "tags" to item.tags,
                    "notes" to item.notes,
                    "season" to item.season,
                    "color" to item.color,
                    "brand" to item.brand,
                    "created_at" to item.createdAt,
                    "updated_at" to item.updatedAt
                )
            }
        )

        val json = gson.toJson(exportData)
        val filename = "tuckd_backup_${Instant.now().epochSecond}.json"
        val file = File(context.cacheDir, filename)
        file.writeText(json)

        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    override suspend fun importJson(fileUri: Uri, wardrobeId: String): Result<Int> = runCatching {
        val json = context.contentResolver.openInputStream(fileUri)?.bufferedReader()?.readText()
            ?: error("Cannot read file")

        @Suppress("UNCHECKED_CAST")
        val data = gson.fromJson(json, Map::class.java) as Map<String, Any>
        val items = (data["items"] as? List<*>) ?: emptyList<Any>()

        // TODO: Parse and insert items. For MVP, just return count.
        items.size
    }

    override suspend fun getStorageUsage(wardrobeId: String): Result<StorageUsage> = runCatching {
        val active = clothingItemDao.getActiveCount(wardrobeId).first()
        val archived = clothingItemDao.getArchivedCount(wardrobeId).first()
        val cacheDir = File(context.cacheDir, "photos")
        val cacheSize = if (cacheDir.exists()) cacheDir.walkTopDown().sumOf { it.length() } else 0L

        StorageUsage(
            itemsCount = active + archived,
            photosCount = 0,  // Would need item_photos table query
            photoCacheSizeBytes = cacheSize
        )
    }

    override suspend fun clearPhotoCache(): Result<Long> = runCatching {
        val cacheDir = File(context.cacheDir, "photos")
        var freed = 0L
        if (cacheDir.exists()) {
            cacheDir.walkTopDown().filter { it.isFile }.forEach {
                freed += it.length()
                it.delete()
            }
        }
        freed
    }
}
