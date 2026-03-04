package app.tuckd.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import app.tuckd.data.model.AppPreferences
import app.tuckd.data.model.AppTheme
import app.tuckd.data.model.ViewMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "tuckd_preferences")

@Singleton
class AppPreferencesDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME = stringPreferencesKey("theme")
        val DEFAULT_VIEW_MODE = stringPreferencesKey("default_view_mode")
        val CONFIRM_BEFORE_DELETE = booleanPreferencesKey("confirm_before_delete")
        val REVIEW_PROMPT_OPT_OUT = booleanPreferencesKey("review_prompt_opt_out")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val ACTIVE_WARDROBE_ID = stringPreferencesKey("active_wardrobe_id")
    }

    val preferences: Flow<AppPreferences> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences())
            else throw exception
        }
        .map { prefs ->
            AppPreferences(
                language = prefs[Keys.LANGUAGE] ?: "ru",
                theme = runCatching { AppTheme.valueOf(prefs[Keys.THEME] ?: "") }
                    .getOrDefault(AppTheme.SYSTEM),
                defaultViewMode = runCatching { ViewMode.valueOf(prefs[Keys.DEFAULT_VIEW_MODE] ?: "") }
                    .getOrDefault(ViewMode.GRID),
                confirmBeforeDelete = prefs[Keys.CONFIRM_BEFORE_DELETE] ?: true,
                reviewPromptOptOut = prefs[Keys.REVIEW_PROMPT_OPT_OUT] ?: false,
                onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
                activeWardrobeId = prefs[Keys.ACTIVE_WARDROBE_ID]
            )
        }

    suspend fun setLanguage(language: String) = context.dataStore.edit {
        it[Keys.LANGUAGE] = language
    }

    suspend fun setTheme(theme: AppTheme) = context.dataStore.edit {
        it[Keys.THEME] = theme.name
    }

    suspend fun setDefaultViewMode(viewMode: ViewMode) = context.dataStore.edit {
        it[Keys.DEFAULT_VIEW_MODE] = viewMode.name
    }

    suspend fun setConfirmBeforeDelete(confirm: Boolean) = context.dataStore.edit {
        it[Keys.CONFIRM_BEFORE_DELETE] = confirm
    }

    suspend fun setReviewPromptOptOut(optOut: Boolean) = context.dataStore.edit {
        it[Keys.REVIEW_PROMPT_OPT_OUT] = optOut
    }

    suspend fun setOnboardingCompleted(completed: Boolean) = context.dataStore.edit {
        it[Keys.ONBOARDING_COMPLETED] = completed
    }

    suspend fun setActiveWardrobeId(wardrobeId: String?) = context.dataStore.edit {
        if (wardrobeId != null) it[Keys.ACTIVE_WARDROBE_ID] = wardrobeId
        else it.remove(Keys.ACTIVE_WARDROBE_ID)
    }

    suspend fun clearSensitiveData() = context.dataStore.edit {
        it.remove(Keys.ACTIVE_WARDROBE_ID)
        // Keep theme, language, view mode - they're not sensitive
    }
}
