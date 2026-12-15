package com.nastasis.ui.calendar

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nastasis.data.local.entity.ScheduleEntity
import com.nastasis.ui.calendar.model.CalendarDayUiModel
import com.nastasis.ui.calendar.model.DayType
import com.nastasis.ui.calendar.model.TimeSlotUiModel
import com.nastasis.ui.component.AppScaffold
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientCalendarScreen(
    onLogoutClick: () -> Unit,
    onNavigateToRequestBooking: (LocalDate, LocalTime) -> Unit,
    onNavigateToRequests: () -> Unit,
    viewModel: ClientCalendarViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val currentMonth by viewModel.currentMonth.collectAsStateWithLifecycle()
    val calendarDays by viewModel.calendarDays.collectAsStateWithLifecycle()
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val dayScheduleState by viewModel.dayScheduleState.collectAsStateWithLifecycle()
    val selectedSlotTime by viewModel.selectedSlotTime.collectAsStateWithLifecycle()
    val cancelState by viewModel.cancelState.collectAsStateWithLifecycle()

    var scheduleToCancel by remember { mutableStateOf<ScheduleEntity?>(null) }
    var cancelReasonText by remember { mutableStateOf("") }

    val monthTitle = remember(currentMonth) {
        val formatter = DateTimeFormatter.ofPattern("LLLL yyyy", Locale("ru"))
        currentMonth.format(formatter).replaceFirstChar { it.uppercase() }
    }

    LaunchedEffect(cancelState.isSuccess) {
        if (cancelState.isSuccess) {
            Toast.makeText(context, cancelState.message.ifBlank { "Запись успешно отменена" }, Toast.LENGTH_SHORT).show()
            cancelState.whatsAppIntent?.let { intent ->
                try {
                    context.startActivity(intent)
                } catch (e: Exception) {
                    Toast.makeText(context, "Не удалось открыть WhatsApp", Toast.LENGTH_SHORT).show()
                }
            }
            viewModel.resetCancelState()
        }
    }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNavigateToRequests,
                icon = { Icon(imageVector = Icons.Default.ListAlt, contentDescription = "Мои запросы") },
                text = { Text("Мои запросы") },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    ) { scaffoldPadding ->
        Box(modifier = Modifier.padding(scaffoldPadding)) {
            AppScaffold(
                title = "Календарь клиента",
                onLogoutClick = onLogoutClick
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(horizontal = 16.dp)
                ) {
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { viewModel.previousMonth() }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Предыдущий месяц"
                            )
                        }

                        Text(
                            text = monthTitle,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        IconButton(onClick = { viewModel.nextMonth() }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Следующий месяц"
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    val daysOfWeek = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        for (dayName in daysOfWeek) {
                            Text(
                                text = dayName,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(7),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(calendarDays) { dayModel ->
                            CalendarDayCell(
                                model = dayModel,
                                onDayClick = { date ->
                                    if (dayModel.dayType != DayType.DAY_OFF) {
                                        viewModel.selectDate(date)
                                    }
                                }
                            )
                        }
                    }
                }

                selectedDate?.let { date ->
                    val dateTitle = remember(date) {
                        val formatter = DateTimeFormatter.ofPattern("dd MMMM yyyy", Locale("ru"))
                        date.format(formatter)
                    }

                    ModalBottomSheet(
                        onDismissRequest = { viewModel.dismissBottomSheet() },
                        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                        modifier = Modifier.fillMaxHeight(0.85f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp)
                        ) {
                            Text(
                                text = "Свободные слоты на $dateTitle",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )

                            HorizontalDivider()

                            Spacer(modifier = Modifier.height(12.dp))

                            val scheduleState = dayScheduleState

                            when {
                                scheduleState == null -> {
                                    Box(
                                        modifier = Modifier.fillMaxWidth().weight(1f),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator()
                                    }
                                }
                                !scheduleState.isScheduleConfigured -> {
                                    EmptyDayState(
                                        icon = Icons.Default.Schedule,
                                        title = "Мастер не настроил график",
                                        description = "На этот день недели график работы еще не задан."
                                    )
                                }
                                scheduleState.isDayOff -> {
                                    EmptyDayState(
                                        icon = Icons.Default.EventBusy,
                                        title = "Выходной день",
                                        description = "Мастер отдыхает в этот день."
                                    )
                                }
                                scheduleState.slots.isEmpty() -> {
                                    EmptyDayState(
                                        icon = Icons.Default.Schedule,
                                        title = "Нет свободных слотов",
                                        description = "Все слоты на этот день уже заняты."
                                    )
                                }
                                else -> {
                                    LazyColumn(
                                        modifier = Modifier.fillMaxWidth().weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        contentPadding = PaddingValues(vertical = 8.dp)
                                    ) {
                                        items(scheduleState.slots) { slot ->
                                            ClientTimeSlotRow(
                                                slot = slot,
                                                isSelected = (selectedSlotTime == slot.time),
                                                onSlotClick = {
                                                    if (slot.isAvailable) {
                                                        viewModel.selectSlotTime(slot.time)
                                                    }
                                                },
                                                onCancelClick = { schedule ->
                                                    scheduleToCancel = schedule
                                                    cancelReasonText = ""
                                                }
                                            )
                                        }
                                    }

                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 12.dp),
                                        color = MaterialTheme.colorScheme.surface
                                    ) {
                                        Button(
                                            onClick = {
                                                selectedSlotTime?.let { time ->
                                                    viewModel.dismissBottomSheet()
                                                    onNavigateToRequestBooking(date, time)
                                                }
                                            },
                                            enabled = (selectedSlotTime != null),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(50.dp),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Text(
                                                text = if (selectedSlotTime != null) "Запросить запись на $selectedSlotTime" else "Выберите свободное время",
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Диалог отмены записи клиентом
        scheduleToCancel?.let { schedule ->
            AlertDialog(
                onDismissRequest = { scheduleToCancel = null },
                title = { Text("Отмена записи", fontWeight = FontWeight.Bold) },
                text = {
                    Column {
                        Text(
                            text = "Укажите причину отмены (минимум 20 символов):",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = cancelReasonText,
                            onValueChange = { cancelReasonText = it },
                            placeholder = { Text("Например: К сожалению, изменились планы...") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 3
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        val length = cancelReasonText.trim().length
                        Text(
                            text = "Символов: $length / 20 мин.",
                            fontSize = 12.sp,
                            color = if (length < 20) MaterialTheme.colorScheme.error else Color(0xFF2E7D32)
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.cancelBookingByClient(schedule.uuid, cancelReasonText)
                            scheduleToCancel = null
                        },
                        enabled = cancelReasonText.trim().length >= 20,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Подтвердить отмену")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { scheduleToCancel = null }) {
                        Text("Отмена")
                    }
                }
            )
        }
    }
}

@Composable
fun ClientTimeSlotRow(
    slot: TimeSlotUiModel,
    isSelected: Boolean,
    onSlotClick: () -> Unit,
    onCancelClick: (ScheduleEntity) -> Unit
) {
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val formattedTime = slot.time.format(timeFormatter)

    val isCancelled = (slot.schedule?.status == "Cancelled")
    val isMyBooking = (slot.clientName == "Моя запись")
    val cardAlpha = if (isCancelled) 0.5f else 1.0f

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = formattedTime,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.width(56.dp)
        )

        Spacer(modifier = Modifier.width(8.dp))

        if (slot.isAvailable) {
            val containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer
            val borderColor = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null

            Card(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable { onSlotClick() },
                shape = RoundedCornerShape(10.dp),
                border = borderColor,
                colors = CardDefaults.cardColors(containerColor = containerColor)
            ) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = if (isSelected) "Выбрано для запроса" else "Свободно",
                        fontSize = 14.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            val containerColor = when {
                isCancelled -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f)
                isMyBooking -> MaterialTheme.colorScheme.primaryContainer
                else -> MaterialTheme.colorScheme.surfaceContainerHigh
            }

            Card(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .graphicsLayer { alpha = cardAlpha },
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = containerColor)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = slot.clientName ?: "Занято",
                        fontSize = 14.sp,
                        fontWeight = if (isMyBooking) FontWeight.Bold else FontWeight.Normal,
                        color = if (isCancelled) MaterialTheme.colorScheme.onErrorContainer else if (isMyBooking) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.outline
                    )

                    if (isMyBooking && !isCancelled && slot.schedule != null) {
                        IconButton(
                            onClick = { onCancelClick(slot.schedule) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "Отмена своей записи",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }
    }
}
