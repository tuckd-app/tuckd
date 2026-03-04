package app.tuckd.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import app.tuckd.data.model.MemberRole
import app.tuckd.data.model.Wardrobe

@Entity(tableName = "wardrobes")
data class WardrobeEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val ownerId: String,
    val icon: String,
    val isDefault: Boolean,
    val itemsCount: Int,
    val currentUserRole: String,   // Serialized MemberRole
    val createdAt: String,
    val updatedAt: String
) {
    fun toDomain() = Wardrobe(
        id = id,
        name = name,
        description = description,
        ownerId = ownerId,
        icon = icon,
        isDefault = isDefault,
        itemsCount = itemsCount,
        createdAt = createdAt,
        updatedAt = updatedAt,
        currentUserRole = runCatching { MemberRole.valueOf(currentUserRole) }.getOrDefault(MemberRole.MEMBER)
    )

    companion object {
        fun fromDomain(wardrobe: Wardrobe) = WardrobeEntity(
            id = wardrobe.id,
            name = wardrobe.name,
            description = wardrobe.description,
            ownerId = wardrobe.ownerId,
            icon = wardrobe.icon,
            isDefault = wardrobe.isDefault,
            itemsCount = wardrobe.itemsCount,
            currentUserRole = wardrobe.currentUserRole.name,
            createdAt = wardrobe.createdAt,
            updatedAt = wardrobe.updatedAt
        )
    }
}
