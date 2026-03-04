package app.tuckd.data.local.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import app.tuckd.data.model.ClothingItem

@Entity(
    tableName = "clothing_items",
    indices = [
        Index("wardrobe_id"),
        Index("is_archived")
    ]
)
data class ClothingItemEntity(
    @PrimaryKey val id: String,
    val wardrobeId: String,
    val createdBy: String,
    val name: String,
    val itemType: String,
    val size: String,
    val location: String,
    val tags: List<String>,
    val notes: String,
    val season: String,
    val color: String,
    val brand: String,
    val isArchived: Boolean,
    val archivedAt: String?,
    val createdAt: String,
    val updatedAt: String
) {
    fun toDomain(photos: List<app.tuckd.data.model.ItemPhoto> = emptyList()) = ClothingItem(
        id = id,
        wardrobeId = wardrobeId,
        createdBy = createdBy,
        name = name,
        itemType = itemType,
        size = size,
        location = location,
        tags = tags,
        notes = notes,
        season = season,
        color = color,
        brand = brand,
        isArchived = isArchived,
        archivedAt = archivedAt,
        createdAt = createdAt,
        updatedAt = updatedAt,
        photos = photos
    )

    companion object {
        fun fromDomain(item: ClothingItem) = ClothingItemEntity(
            id = item.id,
            wardrobeId = item.wardrobeId,
            createdBy = item.createdBy,
            name = item.name,
            itemType = item.itemType,
            size = item.size,
            location = item.location,
            tags = item.tags,
            notes = item.notes,
            season = item.season,
            color = item.color,
            brand = item.brand,
            isArchived = item.isArchived,
            archivedAt = item.archivedAt,
            createdAt = item.createdAt,
            updatedAt = item.updatedAt
        )
    }
}
