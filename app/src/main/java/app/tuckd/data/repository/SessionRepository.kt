package app.tuckd.data.repository

import app.tuckd.data.model.UserProfile
import kotlinx.coroutines.flow.Flow

interface SessionRepository {
    /** Current auth state. null = not signed in. */
    val currentUser: Flow<UserProfile?>

    /** Returns true if user is currently authenticated. */
    suspend fun isSignedIn(): Boolean

    /**
     * Sign in with Google credential.
     * @param idToken Google ID token from Credential Manager.
     */
    suspend fun signInWithGoogle(idToken: String): Result<UserProfile>

    /** Sign out and clear session. */
    suspend fun signOut(): Result<Unit>

    /** Delete account and all user data. */
    suspend fun deleteAccount(): Result<Unit>

    /** Refresh current user profile from server. */
    suspend fun refreshProfile(): Result<UserProfile>
}
