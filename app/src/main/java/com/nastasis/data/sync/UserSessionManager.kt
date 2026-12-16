package com.nastasis.data.sync

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.nastasis.data.local.AppDatabase
import com.nastasis.data.remote.token.TokenManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_session_prefs")

enum class UserRole {
    MASTER, CLIENT
}

data class UserSession(
    val userRole: UserRole,
    val userUuid: String,
    val masterUuid: String? = null,
    val authUserId: String? = null
)

sealed interface SessionState {
    object Loading : SessionState
    data class Authenticated(val session: UserSession) : SessionState
    object Unauthenticated : SessionState
}

@Singleton
class UserSessionManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: AppDatabase,
    private val tokenManager: TokenManager
) {
    private val userRoleKey = stringPreferencesKey("user_role")
    private val userUuidKey = stringPreferencesKey("user_uuid")
    private val masterUuidKey = stringPreferencesKey("master_uuid")
    private val authUserIdKey = stringPreferencesKey("auth_user_id")

    val sessionState: Flow<SessionState> = context.dataStore.data
        .map { prefs ->
            val roleStr = prefs[userRoleKey]
            val userUuid = prefs[userUuidKey]
            val masterUuid = prefs[masterUuidKey]
            val authUserId = prefs[authUserIdKey]

            if (roleStr.isNullOrBlank() || userUuid.isNullOrBlank()) {
                SessionState.Unauthenticated
            } else {
                try {
                    val role = UserRole.valueOf(roleStr)
                    val session = UserSession(
                        userRole = role,
                        userUuid = userUuid,
                        masterUuid = masterUuid,
                        authUserId = authUserId
                    )
                    SessionState.Authenticated(session)
                } catch (e: Exception) {
                    SessionState.Unauthenticated
                }
            }
        }
        .onStart { emit(SessionState.Loading) }

    suspend fun saveSession(
        userRole: UserRole,
        userUuid: String,
        masterUuid: String? = null,
        authUserId: String? = null
    ) {
        context.dataStore.edit { prefs ->
            prefs[userRoleKey] = userRole.name
            prefs[userUuidKey] = userUuid
            prefs[masterUuidKey] = masterUuid ?: userUuid
            if (authUserId != null) {
                prefs[authUserIdKey] = authUserId
            }
        }
    }

    suspend fun getCurrentSession(): UserSession? {
        val state = sessionState.firstOrNull { it !is SessionState.Loading }
        return if (state is SessionState.Authenticated) state.session else null
    }

    suspend fun logout() {
        withContext(Dispatchers.IO + NonCancellable) {
            try {
                tokenManager.clearToken()
                context.dataStore.edit { it.clear() }
                db.clearAllTables()
            } catch (e: Exception) {
                Log.e("LOGOUT", "logout error", e)
            }
        }
    }
}
