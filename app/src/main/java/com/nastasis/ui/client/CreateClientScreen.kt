package com.nastasis.ui.client

import android.util.Patterns
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nastasis.ui.auth.MIN_PASSWORD_LENGTH
import com.nastasis.ui.component.AppScaffold
import com.nastasis.ui.util.PhoneUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateClientScreen(
    onNavigateBack: () -> Unit,
    viewModel: CreateClientViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val isEmailError = uiState.email.isNotEmpty() && !Patterns.EMAIL_ADDRESS.matcher(uiState.email.trim()).matches()
    val cleanPhone10 = PhoneUtils.getClean10Digits(uiState.phone)
    val isPhoneError = cleanPhone10.length in 1..9
    val isPasswordError = uiState.password.isNotEmpty() && uiState.password.length < MIN_PASSWORD_LENGTH

    AppScaffold(
        title = "Добавить клиента",
        onLogoutClick = null
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = uiState.firstName,
                    onValueChange = { viewModel.onFirstNameChange(it) },
                    label = { Text("Имя") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = uiState.lastName,
                    onValueChange = { viewModel.onLastNameChange(it) },
                    label = { Text("Фамилия") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = uiState.email,
                    onValueChange = { viewModel.onEmailChange(it) },
                    label = { Text("Email") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    isError = isEmailError,
                    supportingText = {
                        if (isEmailError) {
                            Text("Введите корректный Email", color = MaterialTheme.colorScheme.error)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = uiState.phone,
                    onValueChange = { viewModel.onPhoneChange(it) },
                    label = { Text("Телефон") },
                    placeholder = { Text("+7 (XXX) XXX-XX-XX") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    isError = isPhoneError,
                    supportingText = {
                        if (isPhoneError) {
                            Text("Введите номер в формате +7 (XXX) XXX-XX-XX", color = MaterialTheme.colorScheme.error)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = uiState.password,
                    onValueChange = { viewModel.onPasswordChange(it) },
                    label = { Text("Пароль для клиента") },
                    singleLine = true,
                    isError = isPasswordError,
                    supportingText = {
                        if (isPasswordError) {
                            Text("Минимум $MIN_PASSWORD_LENGTH символов", color = MaterialTheme.colorScheme.error)
                        } else {
                            Text("Передайте этот пароль клиенту для входа")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                uiState.error?.let { err ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = err,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp),
                            fontSize = 14.sp
                        )
                    }
                }
            }

            Button(
                onClick = { viewModel.saveClient() },
                enabled = viewModel.isFormValid() && !uiState.isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(10.dp)
            ) {
                if (uiState.isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Text("Сохранить", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (uiState.createdClientData != null) {
            val (clientEmail, clientPassword) = uiState.createdClientData!!
            AlertDialog(
                onDismissRequest = {
                    viewModel.dismissSuccessDialog()
                    onNavigateBack()
                },
                title = { Text("Клиент успешно создан!", fontWeight = FontWeight.Bold) },
                text = {
                    Column {
                        Text("Передайте клиенту данные для входа в приложение:")
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Email: $clientEmail", fontWeight = FontWeight.SemiBold)
                        Text("Пароль: $clientPassword", fontWeight = FontWeight.SemiBold)
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        viewModel.dismissSuccessDialog()
                        onNavigateBack()
                    }) {
                        Text("Готово")
                    }
                }
            )
        }
    }
}
