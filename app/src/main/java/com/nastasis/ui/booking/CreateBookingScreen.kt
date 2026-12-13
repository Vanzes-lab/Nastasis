package com.nastasis.ui.booking

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nastasis.ui.component.AppScaffold
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateBookingScreen(
    onNavigateBack: () -> Unit,
    viewModel: CreateBookingViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val clients by viewModel.clients.collectAsStateWithLifecycle()
    val procedures by viewModel.procedures.collectAsStateWithLifecycle()

    val dateFormatted = remember(viewModel.date) {
        viewModel.date.format(DateTimeFormatter.ofPattern("dd MMMM yyyy", Locale("ru")))
    }
    val timeFormatted = remember(viewModel.time) {
        viewModel.time.format(DateTimeFormatter.ofPattern("HH:mm"))
    }

    LaunchedEffect(uiState.isSuccess) {
        if (uiState.isSuccess) {
            Toast.makeText(context, "Запись успешно сохранена", Toast.LENGTH_SHORT).show()

            uiState.whatsAppIntent?.let { intent ->
                try {
                    context.startActivity(intent)
                } catch (e: Exception) {
                    Toast.makeText(context, "Не удалось открыть WhatsApp", Toast.LENGTH_SHORT).show()
                }
            }

            onNavigateBack()
        }
    }

    AppScaffold(
        title = "Запись клиента",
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
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.CalendarToday, contentDescription = "Дата", tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = dateFormatted, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Schedule, contentDescription = "Время", tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = timeFormatted, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Выбор клиента
                var clientExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = clientExpanded,
                    onExpandedChange = { clientExpanded = !clientExpanded }
                ) {
                    OutlinedTextField(
                        value = uiState.selectedClient?.let { "${it.firstName} ${it.lastName} (${it.phone})" } ?: "",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Клиент") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = clientExpanded) },
                        colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().menuAnchor()
                    )

                    ExposedDropdownMenu(
                        expanded = clientExpanded,
                        onDismissRequest = { clientExpanded = false }
                    ) {
                        if (clients.isEmpty()) {
                            DropdownMenuItem(text = { Text("Нет доступных клиентов") }, onClick = { clientExpanded = false })
                        } else {
                            clients.forEach { client ->
                                DropdownMenuItem(
                                    text = { Text("${client.firstName} ${client.lastName} (${client.phone})") },
                                    onClick = {
                                        viewModel.onClientSelected(client)
                                        clientExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Выбор процедуры
                var procedureExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = procedureExpanded,
                    onExpandedChange = { procedureExpanded = !procedureExpanded }
                ) {
                    OutlinedTextField(
                        value = uiState.selectedProcedure?.let { "${it.name} (${it.price} ₽, ${it.duration} мин)" } ?: "",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Процедура") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = procedureExpanded) },
                        colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().menuAnchor()
                    )

                    ExposedDropdownMenu(
                        expanded = procedureExpanded,
                        onDismissRequest = { procedureExpanded = false }
                    ) {
                        if (procedures.isEmpty()) {
                            DropdownMenuItem(text = { Text("Нет доступных процедур") }, onClick = { procedureExpanded = false })
                        } else {
                            procedures.forEach { procedure ->
                                DropdownMenuItem(
                                    text = { Text("${procedure.name} (${procedure.price} ₽, ${procedure.duration} мин)") },
                                    onClick = {
                                        viewModel.onProcedureSelected(procedure)
                                        procedureExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Ввод длительности
                OutlinedTextField(
                    value = uiState.durationMinutes,
                    onValueChange = { viewModel.onDurationChanged(it) },
                    label = { Text("Длительность (минуты, кратно 15)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    isError = uiState.durationMinutes.toIntOrNull()?.let { it <= 0 || it % 15 != 0 } == true
                )

                uiState.error?.let { errorMsg ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMsg,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp),
                            fontSize = 14.sp
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.saveDraftAndExit() },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Вернуться")
                    }

                    TextButton(
                        onClick = { viewModel.resetForm() },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Сбросить")
                    }
                }

                Button(
                    onClick = { viewModel.saveBooking() },
                    enabled = viewModel.isFormValid() && !uiState.isSaving,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    if (uiState.isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary)
                    } else {
                        Text("Записать", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
