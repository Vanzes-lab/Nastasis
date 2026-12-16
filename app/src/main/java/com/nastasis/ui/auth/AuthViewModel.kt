package com.nastasis.ui.auth

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nastasis.data.repository.AuthRepository
import com.nastasis.data.repository.EmailAlreadyRegisteredException
import com.nastasis.data.repository.InvalidCredentialsException
import com.nastasis.data.repository.MasterBlockedException
import com.nastasis.data.repository.MasterNotAuthorizedException
import com.nastasis.data.sync.SyncTrigger
import com.nastasis.data.sync.UserRole
import com.nastasis.data.sync.UserSessionManager
import com.nastasis.data.remote.token.TokenManager
import com.nastasis.ui.util.PhoneUtils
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
    object NavigateToWelcome : AuthEvent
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
    private val sessionManager: UserSessionManager,
    private val tokenManager: TokenManager,
    private val syncTrigger: SyncTrigger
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

    fun onPhoneChange(phoneInput: String) {
        val formatted = PhoneUtils.formatPhone(phoneInput)
        _uiState.update { it.copy(phone = formatted, error = null) }
    }

    fun onDescriptionChange(desc: String) { _uiState.update { it.copy(description = desc, error = null) } }

    fun isLoginValid(): Boolean {
        val state = _uiState.value
        val isEmailValid = state.email.isNotBlank() && Patterns.EMAIL_ADDRESS.matcher(state.email.trim()).matches()
        return isEmailValid && state.password.length >= MIN_PASSWORD_LENGTH
    }

    fun isRegisterValid(): Boolean {
        val state = _uiState.value
        val isEmailValid = state.email.isNotBlank() && Patterns.EMAIL_ADDRESS.matcher(state.email.trim()).matches()
        val cleanPhone10 = PhoneUtils.getClean10Digits(state.phone)
        return isEmailValid &&
                state.password.length >= MIN_PASSWORD_LENGTH &&
                state.passwordConfirm == state.password &&
                state.firstName.isNotBlank() &&
                state.lastName.isNotBlank() &&
                cleanPhone10.length == 10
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
                        syncTrigger.requestSync()
                        _uiState.update { it.copy(isLoading = false) }
                        _events.send(AuthEvent.NavigateToMasterCalendar)
                    }
                    .onFailure { exception ->
                        val errorMessage = when (exception) {
                            is InvalidCredentialsException -> "Неправильный логин / пароль"
                            is MasterNotAuthorizedException -> "Вы не авторизованы как мастер"
                            is MasterBlockedException -> "Ваш аккаунт заблокирован"
                            is HttpException -> if (exception.code() == 400) "Неправильный логин / пароль" else exception.localizedMessage ?: "Ошибка входа мастера"
                            else -> exception.localizedMessage ?: "Ошибка входа мастера"
                        }
                        _uiState.update { it.copy(isLoading = false, error = errorMessage) }
                    }
            } else {
                authRepository.loginClient(email, password)
                    .onSuccess { client ->
                        _uiState.update { it.copy(isLoading = false) }
                        if (client == null) {
                            tokenManager.clearToken()
                            _events.send(AuthEvent.NavigateToClientNotLinked)
                        } else {
                            sessionManager.saveSession(
                                userRole = UserRole.CLIENT,
                                userUuid = client.uuid,
                                masterUuid = client.masterUuid,
                                authUserId = client.uuid
                            )
                            syncTrigger.requestSync()
                            _events.send(AuthEvent.NavigateToClientCalendar)
                        }
                    }
                    .onFailure { exception ->
                        val errorMessage = when (exception) {
                            is InvalidCredentialsException -> "Неправильный логин / пароль"
                            is HttpException -> if (exception.code() == 400) "Неправильный логин / пароль" else exception.localizedMessage ?: "Ошибка входа клиента"
                            else -> exception.localizedMessage ?: "Ошибка входа клиента"
                        }
                        _uiState.update { it.copy(isLoading = false, error = errorMessage) }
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
            val canonicalPhone = PhoneUtils.toCanonicalDbPhone(state.phone)

            authRepository.registerMaster(
                email = state.email.trim(),
                password = state.password.trim(),
                firstName = state.firstName.trim(),
                lastName = state.lastName.trim(),
                phone = canonicalPhone
            ).onSuccess { master ->
                sessionManager.saveSession(
                    userRole = UserRole.MASTER,
                    userUuid = master.uuid,
                    masterUuid = master.uuid,
                    authUserId = master.uuid
                )
                syncTrigger.requestSync()
                _uiState.update { it.copy(isLoading = false) }
                _events.send(AuthEvent.NavigateToMasterCalendar)
            }.onFailure { exception ->
                val errorMessage = when (exception) {
                    is EmailAlreadyRegisteredException -> "Такая почта уже зарегистрирована. Войдите или используйте другой email."
                    is InvalidCredentialsException -> "Неправильный логин / пароль"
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
            _events.send(AuthEvent.NavigateToWelcome)
        }
    }
}
