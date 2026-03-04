package app.tuckd.data.model

data class ClothingItem(
    val id: String,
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
    val updatedAt: String,
    // Loaded separately from item_photos
    val photos: List<ItemPhoto> = emptyList()
) {
    val mainPhotoUrl: String? get() = photos.firstOrNull()?.url
    val additionalPhotos: List<ItemPhoto> get() = photos.drop(1)
}
