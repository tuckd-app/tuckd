package app.tuckd.data.model

data class WardrobeMember(
    val id: String,
    val wardrobeId: String,
    val userId: String,
    val role: MemberRole,
    val joinedAt: String,
    // Joined from users table
    val displayName: String = "",
    val email: String = "",
    val avatarUrl: String? = null
)
