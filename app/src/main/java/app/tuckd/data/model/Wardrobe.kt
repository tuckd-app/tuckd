package app.tuckd.data.model

data class Wardrobe(
    val id: String,
    val name: String,
    val description: String,
    val ownerId: String,
    val icon: String,            // Emoji e.g. "👗"
    val isDefault: Boolean,
    val itemsCount: Int,
    val createdAt: String,
    val updatedAt: String,
    // Derived from wardrobe_members for current user
    val currentUserRole: MemberRole = MemberRole.MEMBER
)

enum class MemberRole {
    OWNER, ADMIN, MEMBER
}
