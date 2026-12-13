package com.nastasis.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nastasis.data.repository.AuthRepository
import com.nastasis.data.sync.UserRole
import com.nastasis.data.sync.UserSession
import com.nastasis.data.sync.UserSessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface AuthUiState {
    object Idle : AuthUiState
    object Loading : AuthUiState
    data class AuthenticatedOAuth(val email: String) : AuthUiState
    object ClientNotLinked : AuthUiState
    data class Success(val session: UserSession) : AuthUiState
    data class Error(val message: String) : AuthUiState
}

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val sessionManager: UserSessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun mockOAuthLogin() {
        val mockEmail = "test@mail.com"
        _uiState.value = AuthUiState.AuthenticatedOAuth(mockEmail)
    }

    fun selectRoleMaster(email: String) {
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            try {
                val master = authRepository.authenticateMasterOAuth(
                    email = email,
                    firstName = "Мастер",
                    lastName = "Иванов"
                )
                sessionManager.saveSession(
                    userRole = UserRole.MASTER,
                    userUuid = master.uuid,
                    masterUuid = master.uuid
                )
                val session = UserSession(UserRole.MASTER, master.uuid, master.uuid)
                _uiState.value = AuthUiState.Success(session)
            } catch (e: Exception) {
                _uiState.value = AuthUiState.Error(e.localizedMessage ?: "Ошибка авторизации мастера")
            }
        }
    }

    fun selectRoleClient(email: String) {
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            try {
                val client = authRepository.authenticateClientOAuth(email)
                if (client == null) {
                    _uiState.value = AuthUiState.ClientNotLinked
                } else {
                    sessionManager.saveSession(
                        userRole = UserRole.CLIENT,
                        userUuid = client.uuid,
                        masterUuid = client.masterUuid
                    )
                    val session = UserSession(UserRole.CLIENT, client.uuid, client.masterUuid)
                    _uiState.value = AuthUiState.Success(session)
                }
            } catch (e: Exception) {
                _uiState.value = AuthUiState.Error(e.localizedMessage ?: "Ошибка авторизации клиента")
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            sessionManager.logout()
            _uiState.value = AuthUiState.Idle
        }
    }
}
