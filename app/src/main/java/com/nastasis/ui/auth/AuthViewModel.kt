package com.nastasis.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nastasis.data.repository.AuthRepository
import com.nastasis.data.sync.UserRole
import com.nastasis.data.sync.UserSessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AuthUiState(
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
    val isSuccess: Boolean = false,
    val loggedInRole: UserRole? = null
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val sessionManager: UserSessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun onEmailChange(email: String) {
        _uiState.update { it.copy(email = email, error = null) }
    }

    fun onPasswordChange(password: String) {
        _uiState.update { it.copy(password = password, error = null) }
    }

    fun isFormValid(): Boolean {
        val state = _uiState.value
        return state.email.contains("@") && state.password.length >= 6
    }

    fun loginAsMaster() {
        if (!isFormValid()) {
            _uiState.update { it.copy(error = "Введите корректный email и пароль от 6 символов") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val email = _uiState.value.email.trim()
            val password = _uiState.value.password.trim()

            authRepository.loginMaster(email, password)
                .onSuccess { master ->
                    sessionManager.saveSession(
                        userRole = UserRole.MASTER,
                        userUuid = master.uuid,
                        masterUuid = master.uuid,
                        authUserId = master.uuid
                    )
                    _uiState.update { it.copy(isLoading = false, isSuccess = true, loggedInRole = UserRole.MASTER) }
                }
                .onFailure { exception ->
                    _uiState.update { it.copy(isLoading = false, error = exception.localizedMessage ?: "Ошибка входа мастера") }
                }
        }
    }

    fun registerMaster() {
        if (!isFormValid()) {
            _uiState.update { it.copy(error = "Введите корректный email и пароль от 6 символов") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val email = _uiState.value.email.trim()
            val password = _uiState.value.password.trim()

            authRepository.registerMaster(email, password)
                .onSuccess { master ->
                    sessionManager.saveSession(
                        userRole = UserRole.MASTER,
                        userUuid = master.uuid,
                        masterUuid = master.uuid,
                        authUserId = master.uuid
                    )
                    _uiState.update { it.copy(isLoading = false, isSuccess = true, loggedInRole = UserRole.MASTER) }
                }
                .onFailure { exception ->
                    _uiState.update { it.copy(isLoading = false, error = exception.localizedMessage ?: "Ошибка регистрации мастера") }
                }
        }
    }

    fun loginAsClient() {
        if (!isFormValid()) {
            _uiState.update { it.copy(error = "Введите корректный email и пароль от 6 символов") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val email = _uiState.value.email.trim()
            val password = _uiState.value.password.trim()

            authRepository.loginClient(email, password)
                .onSuccess { client ->
                    if (client == null) {
                        _uiState.update { it.copy(isLoading = false, error = "CLIENT_NOT_LINKED") }
                    } else {
                        sessionManager.saveSession(
                            userRole = UserRole.CLIENT,
                            userUuid = client.uuid,
                            masterUuid = client.masterUuid,
                            authUserId = client.uuid
                        )
                        _uiState.update { it.copy(isLoading = false, isSuccess = true, loggedInRole = UserRole.CLIENT) }
                    }
                }
                .onFailure { exception ->
                    _uiState.update { it.copy(isLoading = false, error = exception.localizedMessage ?: "Ошибка входа клиента") }
                }
        }
    }

    fun logout() {
        viewModelScope.launch {
            sessionManager.logout()
            _uiState.value = AuthUiState()
        }
    }
}
