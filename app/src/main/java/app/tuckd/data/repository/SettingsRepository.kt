package app.tuckd.data.repository

import app.tuckd.data.model.AppPreferences
import app.tuckd.data.model.AppTheme
import app.tuckd.data.model.ViewMode
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val preferences: Flow<AppPreferences>

    suspend fun setLanguage(language: String)
    suspend fun setTheme(theme: AppTheme)
    suspend fun setDefaultViewMode(viewMode: ViewMode)
    suspend fun setConfirmBeforeDelete(confirm: Boolean)
    suspend fun setReviewPromptOptOut(optOut: Boolean)
    suspend fun setOnboardingCompleted(completed: Boolean)
    suspend fun setActiveWardrobeId(wardrobeId: String?)
    suspend fun clearSensitiveData()
}
