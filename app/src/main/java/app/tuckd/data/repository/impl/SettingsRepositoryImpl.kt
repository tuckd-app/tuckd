package app.tuckd.data.repository.impl

import app.tuckd.data.datastore.AppPreferencesDataStore
import app.tuckd.data.model.AppPreferences
import app.tuckd.data.model.AppTheme
import app.tuckd.data.model.ViewMode
import app.tuckd.data.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val dataStore: AppPreferencesDataStore
) : SettingsRepository {

    override val preferences: Flow<AppPreferences> = dataStore.preferences

    override suspend fun setLanguage(language: String) = dataStore.setLanguage(language)
    override suspend fun setTheme(theme: AppTheme) = dataStore.setTheme(theme)
    override suspend fun setDefaultViewMode(viewMode: ViewMode) = dataStore.setDefaultViewMode(viewMode)
    override suspend fun setConfirmBeforeDelete(confirm: Boolean) = dataStore.setConfirmBeforeDelete(confirm)
    override suspend fun setReviewPromptOptOut(optOut: Boolean) = dataStore.setReviewPromptOptOut(optOut)
    override suspend fun setOnboardingCompleted(completed: Boolean) = dataStore.setOnboardingCompleted(completed)
    override suspend fun setActiveWardrobeId(wardrobeId: String?) = dataStore.setActiveWardrobeId(wardrobeId)
    override suspend fun clearSensitiveData() = dataStore.clearSensitiveData()
}
