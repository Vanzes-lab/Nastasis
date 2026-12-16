package com.nastasis.ui.client

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nastasis.data.local.dao.ClientDao
import com.nastasis.data.local.entity.ClientEntity
import com.nastasis.data.repository.AuthRepository
import com.nastasis.data.sync.SyncTrigger
import com.nastasis.data.sync.UserSessionManager
import com.nastasis.ui.util.PhoneUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CreateClientUiState(
    val firstName: String = "",
    val lastName: String = "",
    val email: String = "",
    val phone: String = "",
    val password: String = "12345678",
    val isLoading: Boolean = false,
    val error: String? = null,
    val createdClientData: Pair<String, String>? = null
)

@HiltViewModel
class CreateClientViewModel @Inject constructor(
    private val sessionManager: UserSessionManager,
    private val authRepository: AuthRepository,
    private val clientDao: ClientDao,
    private val syncTrigger: SyncTrigger
) : ViewModel() {

    private val _uiState = MutableStateFlow(CreateClientUiState())
    val uiState: StateFlow<CreateClientUiState> = _uiState.asStateFlow()

    fun onFirstNameChange(name: String) { _uiState.update { it.copy(firstName = name, error = null) } }
    fun onLastNameChange(name: String) { _uiState.update { it.copy(lastName = name, error = null) } }
    fun onEmailChange(email: String) { _uiState.update { it.copy(email = email, error = null) } }

    fun onPhoneChange(phoneInput: String) {
        val formatted = PhoneUtils.formatPhone(phoneInput)
        _uiState.update { it.copy(phone = formatted, error = null) }
    }

    fun onPasswordChange(password: String) { _uiState.update { it.copy(password = password, error = null) } }

    fun isFormValid(): Boolean {
        val state = _uiState.value
        val isEmailValid = state.email.isNotBlank() && Patterns.EMAIL_ADDRESS.matcher(state.email.trim()).matches()
        val cleanPhone10 = PhoneUtils.getClean10Digits(state.phone)
        return state.firstName.isNotBlank() &&
                isEmailValid &&
                cleanPhone10.length == 10 &&
                state.password.length >= 8
    }

    fun saveClient() {
        if (!isFormValid()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val state = _uiState.value
            val masterUuid = sessionManager.getCurrentSession()?.let { it.masterUuid ?: it.userUuid } ?: ""
            val canonicalPhone = PhoneUtils.toCanonicalDbPhone(state.phone)

            authRepository.createClientUser(state.email.trim(), state.password.trim())
                .onSuccess { authUserId ->
                    val client = ClientEntity(
                        uuid = authUserId,
                        id = authUserId,
                        masterUuid = masterUuid,
                        email = state.email.trim(),
                        firstName = state.firstName.trim(),
                        lastName = state.lastName.trim(),
                        phone = canonicalPhone,
                        password = state.password.trim(),
                        timeStamp = System.currentTimeMillis(),
                        isSynced = false
                    )
                    clientDao.insertOrUpdate(client)
                    syncTrigger.requestSync()

                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            createdClientData = Pair(state.email.trim(), state.password.trim())
                        )
                    }
                }
                .onFailure { exception ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = exception.localizedMessage ?: "Ошибка при создании клиента"
                        )
                    }
                }
        }
    }

    fun dismissSuccessDialog() {
        _uiState.update { it.copy(createdClientData = null) }
    }
}
