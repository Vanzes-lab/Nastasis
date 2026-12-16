package com.nastasis.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nastasis.data.repository.AuthRepository
import com.nastasis.data.repository.EmailAlreadyRegisteredException
import com.nastasis.data.sync.UserRole
import com.nastasis.data.sync.UserSessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import retrofit2.HttpException
import javax.inject.Inject

const val MIN_PASSWORD_LENGTH = 8

sealed interface AuthEvent {
    object NavigateToMasterCalendar : AuthEvent
    object NavigateToClientCalendar : AuthEvent
    object NavigateToClientNotLinked : AuthEvent
    object NavigateToRegisterMaster : AuthEvent
    object ShowClientCannotRegisterDialog : AuthEvent
}

data class AuthUiState(
    val email: String = "",
    val password: String = "",
    val passwordConfirm: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val phone: String = "",
    val description: String = "",
    val isLoading: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val sessionManager: UserSessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val _selectedRole = MutableStateFlow(UserRole.CLIENT)
    val selectedRole: StateFlow<UserRole> = _selectedRole.asStateFlow()

    private val _events = Channel<AuthEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun onRoleChanged(isMaster: Boolean) {
        _selectedRole.value = if (isMaster) UserRole.MASTER else UserRole.CLIENT
        _uiState.update { it.copy(error = null) }
    }

    fun onEmailChange(email: String) { _uiState.update { it.copy(email = email, error = null) } }
    fun onPasswordChange(password: String) { _uiState.update { it.copy(password = password, error = null) } }
    fun onPasswordConfirmChange(confirm: String) { _uiState.update { it.copy(passwordConfirm = confirm, error = null) } }
    fun onFirstNameChange(name: String) { _uiState.update { it.copy(firstName = name, error = null) } }
    fun onLastNameChange(name: String) { _uiState.update { it.copy(lastName = name, error = null) } }
    fun onPhoneChange(phone: String) { _uiState.update { it.copy(phone = phone, error = null) } }
    fun onDescriptionChange(desc: String) { _uiState.update { it.copy(description = desc, error = null) } }

    fun isLoginValid(): Boolean {
        val state = _uiState.value
        return state.email.contains("@") && state.password.length >= MIN_PASSWORD_LENGTH
    }

    fun isRegisterValid(): Boolean {
        val state = _uiState.value
        val cleanPhone = state.phone.replace(Regex("[^0-9]"), "")
        return state.email.contains("@") &&
                state.password.length >= MIN_PASSWORD_LENGTH &&
                state.passwordConfirm == state.password &&
                state.firstName.isNotBlank() &&
                state.lastName.isNotBlank() &&
                cleanPhone.length >= 10
    }

    fun login() {
        if (!isLoginValid()) {
            _uiState.update { it.copy(error = "Введите корректный email и пароль от $MIN_PASSWORD_LENGTH символов") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val email = _uiState.value.email.trim()
            val password = _uiState.value.password.trim()

            if (_selectedRole.value == UserRole.MASTER) {
                authRepository.loginMaster(email, password)
                    .onSuccess { master ->
                        sessionManager.saveSession(
                            userRole = UserRole.MASTER,
                            userUuid = master.uuid,
                            masterUuid = master.uuid,
                            authUserId = master.uuid
                        )
                        _uiState.update { it.copy(isLoading = false) }
                        _events.send(AuthEvent.NavigateToMasterCalendar)
                    }
                    .onFailure { exception ->
                        _uiState.update { it.copy(isLoading = false, error = exception.localizedMessage ?: "Ошибка входа мастера") }
                    }
            } else {
                authRepository.loginClient(email, password)
                    .onSuccess { client ->
                        _uiState.update { it.copy(isLoading = false) }
                        if (client == null) {
                            _events.send(AuthEvent.NavigateToClientNotLinked)
                        } else {
                            sessionManager.saveSession(
                                userRole = UserRole.CLIENT,
                                userUuid = client.uuid,
                                masterUuid = client.masterUuid,
                                authUserId = client.uuid
                            )
                            _events.send(AuthEvent.NavigateToClientCalendar)
                        }
                    }
                    .onFailure { exception ->
                        _uiState.update { it.copy(isLoading = false, error = exception.localizedMessage ?: "Ошибка входа клиента") }
                    }
            }
        }
    }

    fun onRegisterClick() {
        if (_selectedRole.value == UserRole.CLIENT) {
            viewModelScope.launch {
                _events.send(AuthEvent.ShowClientCannotRegisterDialog)
            }
        } else {
            viewModelScope.launch {
                _events.send(AuthEvent.NavigateToRegisterMaster)
            }
        }
    }

    fun registerMaster() {
        if (!isRegisterValid()) {
            _uiState.update { it.copy(error = "Заполните все обязательные поля корректно") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val state = _uiState.value

            authRepository.registerMaster(
                email = state.email.trim(),
                password = state.password.trim(),
                firstName = state.firstName.trim(),
                lastName = state.lastName.trim(),
                phone = state.phone.trim()
            ).onSuccess { master ->
                sessionManager.saveSession(
                    userRole = UserRole.MASTER,
                    userUuid = master.uuid,
                    masterUuid = master.uuid,
                    authUserId = master.uuid
                )
                _uiState.update { it.copy(isLoading = false) }
                _events.send(AuthEvent.NavigateToMasterCalendar)
            }.onFailure { exception ->
                val errorMessage = when (exception) {
                    is EmailAlreadyRegisteredException -> "Такая почта уже зарегистрирована. Войдите или используйте другой email."
                    is HttpException -> {
                        if (exception.code() == 400) {
                            "Такая почта уже зарегистрирована. Войдите или используйте другой email."
                        } else {
                            exception.localizedMessage ?: "Ошибка регистрации мастера"
                        }
                    }
                    else -> exception.localizedMessage ?: "Ошибка регистрации мастера"
                }
                _uiState.update { it.copy(isLoading = false, error = errorMessage) }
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
