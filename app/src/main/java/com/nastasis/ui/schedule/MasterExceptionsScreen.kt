package com.nastasis.ui.schedule

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nastasis.data.local.entity.MasterScheduleExceptionEntity
import com.nastasis.ui.component.AppScaffold
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MasterExceptionsScreen(
    onNavigateBack: () -> Unit,
    viewModel: MasterExceptionsViewModel = hiltViewModel()
) {
    val exceptions by viewModel.exceptions.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Добавить исключение")
            }
        }
    ) { scaffoldPadding ->
        Box(modifier = Modifier.padding(scaffoldPadding)) {
            AppScaffold(
                title = "Исключения графика",
                onLogoutClick = null
            ) { innerPadding ->
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    color = MaterialTheme.colorScheme.background
                ) {
                    if (exceptions.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Исключения не добавлены. Нажмите +, чтобы добавить.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 15.sp
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(exceptions) { exception ->
                                ExceptionCardItem(
                                    exception = exception,
                                    onDeleteClick = {
                                        viewModel.deleteException(exception)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showAddDialog) {
            AddExceptionDialog(
                onDismiss = { showAddDialog = false },
                onSave = { date, isDayOff, startTime, endTime, reason ->
                    viewModel.addException(date, isDayOff, startTime, endTime, reason)
                    showAddDialog = false
                }
            )
        }
    }
}

@Composable
fun ExceptionCardItem(
    exception: MasterScheduleExceptionEntity,
    onDeleteClick: () -> Unit
) {
    val dateFormatted = remember(exception.exceptionDate) {
        exception.exceptionDate.format(DateTimeFormatter.ofPattern("dd MMMM yyyy", Locale("ru")))
    }
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm") }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = dateFormatted,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(4.dp))

                if (exception.isDayOff) {
                    Text(
                        text = "Выходной день",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.error
                    )
                } else {
                    val startStr = exception.startTime?.format(timeFormatter) ?: "--:--"
                    val endStr = exception.endTime?.format(timeFormatter) ?: "--:--"
                    Text(
                        text = "Рабочие часы: $startStr - $endStr",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (!exception.reason.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Причина: ${exception.reason}",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            IconButton(onClick = onDeleteClick) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Удалить",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
fun AddExceptionDialog(
    onDismiss: () -> Unit,
    onSave: (date: LocalDate, isDayOff: Boolean, startTime: LocalTime?, endTime: LocalTime?, reason: String?) -> Unit
) {
    var dateText by remember { mutableStateOf(LocalDate.now().toString()) }
    var isDayOff by remember { mutableStateOf(true) }
    var startTimeText by remember { mutableStateOf("09:00") }
    var endTimeText by remember { mutableStateOf("18:00") }
    var reason by remember { mutableStateOf("") }

    val parsedDate = try { LocalDate.parse(dateText) } catch (e: Exception) { null }
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val parsedStart = try { LocalTime.parse(startTimeText, timeFormatter) } catch (e: Exception) { null }
    val parsedEnd = try { LocalTime.parse(endTimeText, timeFormatter) } catch (e: Exception) { null }

    val isValid = parsedDate != null && (isDayOff || (parsedStart != null && parsedEnd != null && parsedStart.isBefore(parsedEnd)))

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Добавить исключение", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = dateText,
                    onValueChange = { dateText = it },
                    label = { Text("Дата (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Выходной день")
                    Spacer(modifier = Modifier.width(8.dp))
                    Checkbox(
                        checked = isDayOff,
                        onCheckedChange = { isDayOff = it }
                    )
                }

                if (!isDayOff) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = startTimeText,
                            onValueChange = { startTimeText = it },
                            label = { Text("Начало (HH:mm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = endTimeText,
                            onValueChange = { endTimeText = it },
                            label = { Text("Конец (HH:mm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Причина / Заметка") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    parsedDate?.let { date ->
                        onSave(date, isDayOff, parsedStart, parsedEnd, reason)
                    }
                },
                enabled = isValid
            ) {
                Text("Сохранить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
        }
    )
}
