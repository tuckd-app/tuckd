package app.tuckd.data.model

enum class AppTheme {
    SYSTEM, LIGHT, DARK
}

enum class ViewMode {
    LIST, GRID
}

data class AppPreferences(
    val language: String = "ru",           // "ru" | "en"
    val theme: AppTheme = AppTheme.SYSTEM,
    val defaultViewMode: ViewMode = ViewMode.GRID,
    val confirmBeforeDelete: Boolean = true,
    val reviewPromptOptOut: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val activeWardrobeId: String? = null
)
