package app.tuckd.data.repository

import android.net.Uri

data class ExportData(
    val version: Int = 1,
    val exportedAt: String,
    val wardrobeId: String,
    val wardrobeName: String,
    val items: List<Map<String, Any>>
)

interface BackupRepository {
    /** Export all items for a wardrobe as JSON. Returns URI to the saved file. */
    suspend fun exportJson(wardrobeId: String): Result<Uri>

    /** Import items from a JSON file URI. Returns count of imported items. */
    suspend fun importJson(fileUri: Uri, wardrobeId: String): Result<Int>

    /** Get current storage usage info. */
    suspend fun getStorageUsage(wardrobeId: String): Result<StorageUsage>

    /** Clear local photo cache. */
    suspend fun clearPhotoCache(): Result<Long>  // Returns freed bytes
}

data class StorageUsage(
    val itemsCount: Int,
    val photosCount: Int,
    val photoCacheSizeBytes: Long
)
