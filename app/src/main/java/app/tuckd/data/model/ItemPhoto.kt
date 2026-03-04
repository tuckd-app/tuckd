package app.tuckd.data.model

data class ItemPhoto(
    val id: String,
    val itemId: String,
    val storagePath: String,
    val url: String,
    val position: Int,          // 0-based, max 2 for free / unlimited for premium
    val uploadedBy: String,
    val createdAt: String
)
