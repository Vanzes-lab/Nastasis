package com.nastasis.ui.chat

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nastasis.data.local.entity.RequestToBookEntity
import com.nastasis.ui.component.AppScaffold
import com.nastasis.ui.requests.model.ChatAction
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    onNavigateBack: () -> Unit,
    viewModel: ChatViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val client by viewModel.client.collectAsStateWithLifecycle()
    val masterProcedures by viewModel.masterProcedures.collectAsStateWithLifecycle()

    val clientTitle = remember(client) {
        if (client != null) "${client?.firstName} ${client?.lastName}" else "Клиент"
    }

    LaunchedEffect(uiState.whatsAppIntent) {
        uiState.whatsAppIntent?.let { intent ->
            try {
                context.startActivity(intent)
            } catch (e: Exception) {
                Toast.makeText(context, "Не удалось открыть WhatsApp", Toast.LENGTH_SHORT).show()
            }
        }
    }

    AppScaffold(
        title = "Чат с $clientTitle",
        onLogoutClick = null
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                items(chatMessages) { message ->
                    ChatMessageItem(message = message)
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                tonalElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = uiState.messageInput,
                            onValueChange = { viewModel.onMessageInputChanged(it) },
                            placeholder = { Text("Сообщение клиенту...") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(24.dp)
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        IconButton(
                            onClick = { viewModel.sendMessage(ChatAction.REPLY) },
                            enabled = uiState.messageInput.isNotBlank() && !uiState.isSending,
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(imageVector = Icons.AutoMirrored.Filled.Send, contentDescription = "Отправить")
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.showRejectDialog(true) },
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) {
                            Icon(imageVector = Icons.Default.Cancel, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Отклонить", fontSize = 14.sp)
                        }

                        Button(
                            onClick = { viewModel.showAcceptDialog(true) },
                            enabled = !uiState.isSending,
                            modifier = Modifier
                                .weight(1.2f)
                                .height(44.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
                        ) {
                            Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Записать клиента", fontSize = 14.sp)
                        }
                    }
                }
            }
        }

        // Диалог выбора процедур при нажатии "Записать клиента" (ACCEPT)
        if (uiState.showAcceptDialog) {
            AlertDialog(
                onDismissRequest = { viewModel.showAcceptDialog(false) },
                title = { Text("Подтверждение записи", fontWeight = FontWeight.Bold) },
                text = {
                    Column {
                        Text(
                            text = "Выберите процедуры для записи клиента:",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        if (masterProcedures.isEmpty()) {
                            Text(
                                text = "У вас нет настроенных процедур",
                                color = MaterialTheme.colorScheme.error,
                                fontSize = 14.sp
                            )
                        } else {
                            masterProcedures.forEach { procedure ->
                                val isChecked = uiState.selectedProceduresForAccept.any { it.uuid == procedure.uuid }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { viewModel.toggleAcceptProcedure(procedure) }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = isChecked,
                                        onCheckedChange = { viewModel.toggleAcceptProcedure(procedure) }
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(text = procedure.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                        Text(
                                            text = "${procedure.price} ₽ • ${procedure.duration} мин",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = uiState.customDurationMinutes,
                            onValueChange = { viewModel.onAcceptDurationChanged(it) },
                            label = { Text("Итоговая длительность (мин)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { viewModel.sendMessage(ChatAction.ACCEPT) },
                        enabled = uiState.selectedProceduresForAccept.isNotEmpty() && !uiState.isSending,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
                    ) {
                        Text("Подтвердить запись")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.showAcceptDialog(false) }) {
                        Text("Отмена")
                    }
                }
            )
        }

        // Диалог отклонения с причиной 20+ символов
        if (uiState.showRejectDialog) {
            AlertDialog(
                onDismissRequest = { viewModel.showRejectDialog(false) },
                title = { Text("Отклонение запроса", fontWeight = FontWeight.Bold) },
                text = {
                    Column {
                        Text(
                            text = "Укажите причину отказа (минимум 20 символов):",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = uiState.rejectReasonText,
                            onValueChange = { viewModel.onRejectReasonChanged(it) },
                            placeholder = { Text("Например: К сожалению, мастер не работает в это время...") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 3,
                            isError = uiState.error != null
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        val length = uiState.rejectReasonText.trim().length
                        Text(
                            text = "Символов: $length / 20 мин.",
                            fontSize = 12.sp,
                            color = if (length < 20) MaterialTheme.colorScheme.error else Color(0xFF2E7D32)
                        )

                        uiState.error?.let { err ->
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(text = err, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { viewModel.sendMessage(ChatAction.REJECT) },
                        enabled = uiState.rejectReasonText.trim().length >= 20 && !uiState.isSending,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Подтвердить отказ")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.showRejectDialog(false) }) {
                        Text("Отмена")
                    }
                }
            )
        }
    }
}
