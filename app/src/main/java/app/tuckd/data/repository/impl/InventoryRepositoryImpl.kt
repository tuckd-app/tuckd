package app.tuckd.data.repository.impl

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import app.tuckd.data.local.dao.ClothingItemDao
import app.tuckd.data.local.entities.ClothingItemEntity
import app.tuckd.data.model.ClothingItem
import app.tuckd.data.model.ItemPhoto
import app.tuckd.data.model.LimitCheckResult
import app.tuckd.data.model.LimitType
import app.tuckd.data.model.UsageLimits
import app.tuckd.data.remote.SupabaseClientProvider
import app.tuckd.data.repository.BillingRepository
import app.tuckd.data.repository.InventoryRepository
import app.tuckd.data.repository.SyncRepository
import app.tuckd.data.sync.ConflictResolver
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import java.io.ByteArrayOutputStream
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
private data class ClothingItemDto(
    val id: String = "",
    val wardrobe_id: String = "",
    val created_by: String = "",
    val name: String = "",
    val item_type: String = "",
    val size: String = "",
    val location: String = "",
    val tags: List<String> = emptyList(),
    val notes: String = "",
    val season: String = "",
    val color: String = "",
    val brand: String = "",
    val is_archived: Boolean = false,
    val archived_at: String? = null,
    val created_at: String = "",
    val updated_at: String = ""
)

@Singleton
class InventoryRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val clothingItemDao: ClothingItemDao,
    private val billingRepository: BillingRepository,
    private val syncRepository: SyncRepository
) : InventoryRepository {

    private val supabase get() = SupabaseClientProvider.client

    override fun getActiveItems(wardrobeId: String): Flow<List<ClothingItem>> =
        clothingItemDao.getAllActive(wardrobeId).map { entities ->
            entities.map { it.toDomain() }
        }

    override fun getArchivedItems(wardrobeId: String): Flow<List<ClothingItem>> =
        clothingItemDao.getAllArchived(wardrobeId).map { entities ->
            entities.map { it.toDomain() }
        }

    override fun searchItems(wardrobeId: String, query: String): Flow<List<ClothingItem>> =
        if (query.isBlank()) getActiveItems(wardrobeId)
        else clothingItemDao.search(wardrobeId, query).map { it.map { e -> e.toDomain() } }

    override fun getItemById(itemId: String): Flow<ClothingItem?> =
        clothingItemDao.getByIdFlow(itemId).map { it?.toDomain() }

    override suspend fun addItem(item: ClothingItem, photoUris: List<Uri>): Result<String> =
        runCatching {
            val now = Instant.now().toString()
            val newItem = item.copy(
                id = UUID.randomUUID().toString(),
                createdAt = now,
                updatedAt = now
            )
            val entity = ClothingItemEntity.fromDomain(newItem)

            // 1. Cache locally first (optimistic — visible immediately)
            clothingItemDao.insert(entity)

            // 2. Try remote; if offline → enqueue for later flush
            runCatching {
                supabase.postgrest.from("clothing_items").insert(newItem.toDto())
                val photos = uploadPhotos(newItem.wardrobeId, newItem.id, photoUris)
                if (photos.isNotEmpty()) {
                    supabase.postgrest.from("item_photos").insert(photos.map { it.toDto() })
                }
            }.onFailure {
                syncRepository.enqueueUpsert(entity)
            }

            newItem.id
        }

    override suspend fun updateItem(
        item: ClothingItem,
        newPhotoUris: List<Uri>,
        photosToDelete: List<String>
    ): Result<Unit> = runCatching {
        val now = Instant.now().toString()
        val updated = item.copy(updatedAt = now)
        val entity = ClothingItemEntity.fromDomain(updated)

        // 1. Update locally first
        clothingItemDao.insert(entity)

        // 2. Try remote; queue if offline
        runCatching {
            supabase.postgrest.from("clothing_items").update(updated.toDto()) {
                filter { eq("id", item.id) }
            }
            photosToDelete.forEach { photoId ->
                runCatching {
                    supabase.postgrest.from("item_photos").delete {
                        filter { eq("id", photoId) }
                    }
                }
            }
            if (newPhotoUris.isNotEmpty()) {
                val existingCount = item.photos.size - photosToDelete.size
                val newPhotos = uploadPhotos(item.wardrobeId, item.id, newPhotoUris, startIndex = existingCount)
                supabase.postgrest.from("item_photos").insert(newPhotos.map { it.toDto() })
            }
        }.onFailure {
            syncRepository.enqueueUpsert(entity)
        }
    }

    override suspend fun archiveItem(itemId: String): Result<Unit> = runCatching {
        val now = Instant.now().toString()

        // Local first
        clothingItemDao.setArchived(itemId, true, now, now)

        // Remote; queue if offline
        runCatching {
            supabase.postgrest.from("clothing_items").update(
                mapOf("is_archived" to true, "archived_at" to now, "updated_at" to now)
            ) { filter { eq("id", itemId) } }
        }.onFailure {
            clothingItemDao.getById(itemId)?.let { entity ->
                syncRepository.enqueueUpsert(entity)
            }
        }
    }

    override suspend fun unarchiveItem(itemId: String): Result<Unit> = runCatching {
        val now = Instant.now().toString()

        // Local first
        clothingItemDao.setArchived(itemId, false, null, now)

        // Remote; queue if offline
        runCatching {
            supabase.postgrest.from("clothing_items").update(
                mapOf("is_archived" to false, "archived_at" to null, "updated_at" to now)
            ) { filter { eq("id", itemId) } }
        }.onFailure {
            clothingItemDao.getById(itemId)?.let { entity ->
                syncRepository.enqueueUpsert(entity)
            }
        }
    }

    override suspend fun deleteItem(itemId: String): Result<Unit> = runCatching {
        val entity = clothingItemDao.getById(itemId)

        // Local first
        clothingItemDao.deleteById(itemId)

        // Remote; queue if offline
        runCatching {
            supabase.postgrest.from("clothing_items").delete {
                filter { eq("id", itemId) }
            }
        }.onFailure {
            if (entity != null) {
                syncRepository.enqueueDelete(itemId, entity.wardrobeId)
            }
        }
    }

    override fun getAllItemTypes(wardrobeId: String) = clothingItemDao.getAllItemTypes(wardrobeId)
    override fun getAllLocations(wardrobeId: String) = clothingItemDao.getAllLocations(wardrobeId)
    override fun getAllSizes(wardrobeId: String) = clothingItemDao.getAllSizes(wardrobeId)
    override fun getActiveCount(wardrobeId: String) = clothingItemDao.getActiveCount(wardrobeId)

    override suspend fun checkAddItemLimit(wardrobeId: String): LimitCheckResult {
        val entitlement = billingRepository.entitlementState.first()
        val limits = UsageLimits.forEntitlement(entitlement)
        val currentCount = clothingItemDao.getActiveCount(wardrobeId).first()
        return if (currentCount < limits.maxItems) LimitCheckResult.Allowed
        else LimitCheckResult.Blocked(LimitType.MAX_ITEMS)
    }

    override suspend fun checkAddPhotoLimit(itemId: String): LimitCheckResult {
        val entitlement = billingRepository.entitlementState.first()
        val limits = UsageLimits.forEntitlement(entitlement)
        val photoCount = runCatching {
            supabase.postgrest
                .from("item_photos")
                .select(Columns.list("id")) { filter { eq("item_id", itemId) } }
                .decodeList<Map<String, String>>()
                .size
        }.getOrElse { 0 }
        return if (photoCount < limits.maxPhotosPerItem) LimitCheckResult.Allowed
        else LimitCheckResult.Blocked(LimitType.MAX_PHOTOS_PER_ITEM)
    }

    override suspend fun syncFromRemote(wardrobeId: String): Result<Unit> = runCatching {
        // Flush pending local changes first so they win the LWW comparison
        syncRepository.flush()

        val remoteEntities = supabase.postgrest
            .from("clothing_items")
            .select { filter { eq("wardrobe_id", wardrobeId) } }
            .decodeList<ClothingItemDto>()
            .map { it.toEntity() }

        val localEntities = clothingItemDao.getAllByWardrobeIdSync(wardrobeId)
        val merged = ConflictResolver.mergeItems(localEntities, remoteEntities)

        clothingItemDao.deleteByWardrobeId(wardrobeId)
        clothingItemDao.insertAll(merged)
    }

    private suspend fun uploadPhotos(
        wardrobeId: String,
        itemId: String,
        uris: List<Uri>,
        startIndex: Int = 0
    ): List<ItemPhoto> {
        return uris.mapIndexedNotNull { idx, uri ->
            runCatching {
                val position = startIndex + idx
                val filename = "${itemId}_${position}.jpg"
                val storagePath = "wardrobes/$wardrobeId/photos/$filename"
                val compressed = compressImage(uri)
                supabase.storage.from("wardrobes").upload(storagePath, compressed) {
                    upsert = true
                }
                val signedUrl = supabase.storage.from("wardrobes")
                    .createSignedUrl(storagePath, expiresIn = 60 * 60 * 24 * 365) // 1 year

                ItemPhoto(
                    id = UUID.randomUUID().toString(),
                    itemId = itemId,
                    storagePath = storagePath,
                    url = signedUrl,
                    position = position,
                    uploadedBy = "",
                    createdAt = Instant.now().toString()
                )
            }.getOrNull()
        }
    }

    private fun compressImage(uri: Uri): ByteArray {
        val inputStream = context.contentResolver.openInputStream(uri)
        val original = BitmapFactory.decodeStream(inputStream)
        inputStream?.close()

        val maxDim = 1024
        val scaled = if (original.width > maxDim || original.height > maxDim) {
            val scale = maxDim.toFloat() / maxOf(original.width, original.height)
            Bitmap.createScaledBitmap(
                original,
                (original.width * scale).toInt(),
                (original.height * scale).toInt(),
                true
            )
        } else original

        return ByteArrayOutputStream().use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 85, out)
            out.toByteArray()
        }
    }

    private fun ClothingItemEntity.toDomain(): ClothingItem = ClothingItem(
        id = id, wardrobeId = wardrobeId, createdBy = createdBy, name = name,
        itemType = itemType, size = size, location = location, tags = tags,
        notes = notes, season = season, color = color, brand = brand,
        isArchived = isArchived, archivedAt = archivedAt,
        createdAt = createdAt, updatedAt = updatedAt
    )

    private fun ClothingItemDto.toEntity() = ClothingItemEntity(
        id = id, wardrobeId = wardrobe_id, createdBy = created_by, name = name,
        itemType = item_type, size = size, location = location, tags = tags,
        notes = notes, season = season, color = color, brand = brand,
        isArchived = is_archived, archivedAt = archived_at,
        createdAt = created_at, updatedAt = updated_at
    )

    private fun ClothingItem.toDto() = mapOf(
        "id" to id, "wardrobe_id" to wardrobeId, "created_by" to createdBy,
        "name" to name, "item_type" to itemType, "size" to size,
        "location" to location, "tags" to tags, "notes" to notes,
        "season" to season, "color" to color, "brand" to brand,
        "is_archived" to isArchived, "updated_at" to updatedAt
    )

    private fun ItemPhoto.toDto() = mapOf(
        "id" to id, "item_id" to itemId, "storage_path" to storagePath,
        "url" to url, "position" to position, "uploaded_by" to uploadedBy
    )
}
