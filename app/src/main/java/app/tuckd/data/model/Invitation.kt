package app.tuckd.data.model

data class Invitation(
    val id: String,
    val wardrobeId: String,
    val wardrobeName: String,   // For display in accept screen
    val code: String,
    val createdBy: String,
    val role: MemberRole,
    val expiresAt: String?,
    val maxUses: Int,
    val usesCount: Int,
    val isActive: Boolean,
    val createdAt: String
) {
    val remainingUses: Int get() = maxUses - usesCount
    val deepLink: String get() = "https://tuckd.app/invite/$code"
}
