package com.nastasis.ui.auth

import android.util.Patterns
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nastasis.data.sync.UserRole

@Composable
fun WelcomeScreen(
    onLoginSuccessMaster: () -> Unit,
    onLoginSuccessClient: () -> Unit,
    onClientNotLinked: () -> Unit,
    onRegisterMaster: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedRole by viewModel.selectedRole.collectAsStateWithLifecycle()

    var passwordVisible by remember { mutableStateOf(false) }
    var showClientDialog by remember { mutableStateOf(false) }

    val isEmailError = uiState.email.isNotEmpty() && !Patterns.EMAIL_ADDRESS.matcher(uiState.email.trim()).matches()
    val isPasswordError = uiState.password.isNotEmpty() && uiState.password.length < MIN_PASSWORD_LENGTH

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is AuthEvent.NavigateToMasterCalendar -> onLoginSuccessMaster()
                is AuthEvent.NavigateToClientCalendar -> onLoginSuccessClient()
                is AuthEvent.NavigateToClientNotLinked -> onClientNotLinked()
                is AuthEvent.NavigateToRegisterMaster -> onRegisterMaster()
                is AuthEvent.ShowClientCannotRegisterDialog -> showClientDialog = true
                is AuthEvent.NavigateToWelcome -> {}
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Nastasis App",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Планирование и запись к мастерам",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(24.dp))

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (selectedRole == UserRole.MASTER) "Я мастер" else "Я клиент",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Switch(
                        checked = (selectedRole == UserRole.MASTER),
                        onCheckedChange = { isChecked ->
                            viewModel.onRoleChanged(isChecked)
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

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

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = uiState.password,
                onValueChange = { viewModel.onPasswordChange(it) },
                label = { Text("Пароль (мин. $MIN_PASSWORD_LENGTH символов)") },
                singleLine = true,
                isError = isPasswordError,
                supportingText = {
                    if (isPasswordError) {
                        Text("Минимум $MIN_PASSWORD_LENGTH символов", color = MaterialTheme.colorScheme.error)
                    }
                },
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    val image = if (passwordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(imageVector = image, contentDescription = "Показать пароль")
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            if (uiState.error != null && uiState.error != "CLIENT_NOT_LINKED") {
                Spacer(modifier = Modifier.height(12.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = uiState.error!!,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = { viewModel.login() },
                enabled = viewModel.isLoginValid() && !uiState.isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(10.dp)
            ) {
                if (uiState.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text("Войти", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            TextButton(
                onClick = { viewModel.onRegisterClick() },
                enabled = !uiState.isLoading,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Зарегистрироваться", fontSize = 15.sp)
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Клиенты не регистрируются самостоятельно — попросите мастера добавить вас",
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (showClientDialog) {
            AlertDialog(
                onDismissRequest = { showClientDialog = false },
                title = { Text("Информация для клиентов", fontWeight = FontWeight.Bold) },
                text = {
                    Text(
                        "Клиенты не регистрируются самостоятельно.\n\nПопросите мастера добавить вас — он передаст вам email и пароль для входа."
                    )
                },
                confirmButton = {
                    Button(onClick = { showClientDialog = false }) {
                        Text("Понятно")
                    }
                }
            )
        }
    }
}
