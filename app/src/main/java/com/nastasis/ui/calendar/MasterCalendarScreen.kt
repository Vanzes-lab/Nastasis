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
import androidx.compose.material.icons.filled.Mail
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
import androidx.compose.ui.text.style.TextOverflow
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
fun MasterCalendarScreen(
    onLogoutClick: () -> Unit,
    onNavigateToCreateBooking: (LocalDate, LocalTime) -> Unit,
    onNavigateToRequests: () -> Unit,
    onNavigateToClients: () -> Unit,
    onNavigateToProcedures: () -> Unit,
    onNavigateToScheduleSettings: () -> Unit,
    onNavigateToExceptions: () -> Unit,
    viewModel: MasterCalendarViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val currentMonth by viewModel.currentMonth.collectAsStateWithLifecycle()
    val calendarDays by viewModel.calendarDays.collectAsStateWithLifecycle()
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val dayScheduleState by viewModel.dayScheduleState.collectAsStateWithLifecycle()
    val selectedSlotTime by viewModel.selectedSlotTime.collectAsStateWithLifecycle()
    val cancelState by viewModel.cancelState.collectAsStateWithLifecycle()

    var showMenu by remember { mutableStateOf(false) }
    var scheduleToCancel by remember { mutableStateOf<ScheduleEntity?>(null) }
    var cancelReasonText by remember { mutableStateOf("") }

    val monthTitle = remember(currentMonth) {
        val formatter = DateTimeFormatter.ofPattern("LLLL yyyy", Locale("ru"))
        currentMonth.format(formatter).replaceFirstChar { it.uppercase() }
    }

    LaunchedEffect(cancelState.isSuccess, cancelState.isError) {
        if (cancelState.isSuccess) {
            scheduleToCancel = null
            Toast.makeText(context, cancelState.message.ifBlank { "Запись успешно отменена" }, Toast.LENGTH_SHORT).show()
            cancelState.whatsAppIntent?.let { intent ->
                try {
                    context.startActivity(intent)
                } catch (e: Exception) {
                    Toast.makeText(context, "Не удалось открыть WhatsApp", Toast.LENGTH_SHORT).show()
                }
            }
            viewModel.resetCancelState()
        } else if (cancelState.isError) {
            scheduleToCancel = null
            Toast.makeText(
                context,
                cancelState.message.ifBlank { "Не удалось отменить запись, проверьте доступ к интернету и повторите попытку, либо оповестите мастера/клиента по телефону или whatsapp" },
                Toast.LENGTH_LONG
            ).show()
            viewModel.resetCancelState()
        }
    }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNavigateToRequests,
                icon = { Icon(imageVector = Icons.Default.Mail, contentDescription = "Запросы") },
                text = { Text("Запросы") },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    ) { scaffoldPadding ->
        Box(modifier = Modifier.padding(scaffoldPadding)) {
            AppScaffold(
                title = "Календарь мастера",
                onLogoutClick = onLogoutClick
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(imageVector = Icons.Default.MoreVert, contentDescription = "Меню управления")
                        }

                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Клиенты") },
                                onClick = { showMenu = false; onNavigateToClients() }
                            )
                            DropdownMenuItem(
                                text = { Text("Процедуры") },
                                onClick = { showMenu = false; onNavigateToProcedures() }
                            )
                            DropdownMenuItem(
                                text = { Text("График работы") },
                                onClick = { showMenu = false; onNavigateToScheduleSettings() }
                            )
                            DropdownMenuItem(
                                text = { Text("Исключения") },
                                onClick = { showMenu = false; onNavigateToExceptions() }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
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

                    Spacer(modifier = Modifier.height(12.dp))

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
                                    viewModel.selectDate(date)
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
                                text = "Расписание на $dateTitle",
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
                                        title = "График не настроен",
                                        description = "Рабочие часы для этого дня еще не заданы в графике мастера."
                                    )
                                }
                                scheduleState.isDayOff -> {
                                    EmptyDayState(
                                        icon = Icons.Default.EventBusy,
                                        title = "Выходной день",
                                        description = "В этот день вы отдыхаете. Запись клиентов недоступна."
                                    )
                                }
                                scheduleState.slots.isEmpty() -> {
                                    EmptyDayState(
                                        icon = Icons.Default.Schedule,
                                        title = "Нет доступных слотов",
                                        description = "На указанное время слоты отсутствуют."
                                    )
                                }
                                else -> {
                                    LazyColumn(
                                        modifier = Modifier.fillMaxWidth().weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        contentPadding = PaddingValues(vertical = 8.dp)
                                    ) {
                                        items(scheduleState.slots) { slot ->
                                            TimeSlotRow(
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
                                                    onNavigateToCreateBooking(date, time)
                                                }
                                            },
                                            enabled = (selectedSlotTime != null),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(50.dp),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Text(
                                                text = if (selectedSlotTime != null) "Записать клиента на $selectedSlotTime" else "Выберите свободный слот",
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

        scheduleToCancel?.let { schedule ->
            AlertDialog(
                onDismissRequest = { if (!cancelState.isCancelling) scheduleToCancel = null },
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
                            placeholder = { Text("Например: К сожалению, мастер не сможет принять вас в это время...") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 3,
                            enabled = !cancelState.isCancelling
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
                            viewModel.cancelBookingByMaster(schedule.uuid, cancelReasonText)
                        },
                        enabled = cancelReasonText.trim().length >= 20 && !cancelState.isCancelling,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        if (cancelState.isCancelling) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onError)
                        } else {
                            Text("Подтвердить отмену")
                        }
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { scheduleToCancel = null },
                        enabled = !cancelState.isCancelling
                    ) {
                        Text("Отмена")
                    }
                }
            )
        }
    }
}

@Composable
fun CalendarDayCell(
    model: CalendarDayUiModel,
    onDayClick: (LocalDate) -> Unit
) {
    if (model.date == null || model.dayOfMonth == null) {
        Box(modifier = Modifier.aspectRatio(1f))
        return
    }

    val backgroundColor = when (model.dayType) {
        DayType.DAY_OFF -> MaterialTheme.colorScheme.surfaceContainerHigh
        DayType.HAS_BOOKINGS -> MaterialTheme.colorScheme.primaryContainer
        DayType.WORKING_DAY -> Color.Transparent
    }

    val textColor = when (model.dayType) {
        DayType.DAY_OFF -> MaterialTheme.colorScheme.outline
        DayType.HAS_BOOKINGS -> MaterialTheme.colorScheme.onPrimaryContainer
        DayType.WORKING_DAY -> MaterialTheme.colorScheme.onSurface
    }

    val border = if (model.isToday) {
        BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
    } else null

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(CircleShape)
            .background(backgroundColor)
            .then(
                if (border != null) Modifier.border(border, CircleShape) else Modifier
            )
            .clickable {
                onDayClick(model.date)
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = model.dayOfMonth.toString(),
                fontSize = 15.sp,
                fontWeight = if (model.isToday || model.dayType == DayType.HAS_BOOKINGS) FontWeight.Bold else FontWeight.Normal,
                color = textColor
            )

            if (model.dayType == DayType.HAS_BOOKINGS) {
                Spacer(modifier = Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
        }
    }
}

@Composable
fun TimeSlotRow(
    slot: TimeSlotUiModel,
    isSelected: Boolean,
    onSlotClick: () -> Unit,
    onCancelClick: (ScheduleEntity) -> Unit
) {
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val formattedTime = slot.time.format(timeFormatter)

    val isDraft = (slot.schedule?.status == "Draft")
    val isCancelled = (slot.schedule?.status == "Cancelled")
    val cardAlpha = if (isDraft || isCancelled) 0.5f else 1.0f

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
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
                        text = if (isSelected) "Выбрано для записи" else "Свободно",
                        fontSize = 14.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            val containerColor = when {
                isCancelled -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f)
                isDraft -> MaterialTheme.colorScheme.surfaceVariant
                else -> MaterialTheme.colorScheme.secondaryContainer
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
                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = slot.clientName ?: "Занято",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isCancelled) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!slot.procedureName.isNullOrBlank()) {
                            Text(
                                text = slot.procedureName,
                                fontSize = 12.sp,
                                color = if (isCancelled) MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (!isCancelled && slot.schedule != null) {
                        IconButton(
                            onClick = { onCancelClick(slot.schedule) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "Опции отмены",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyDayState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 40.dp, bottom = 40.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(24.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                modifier = Modifier.size(56.dp),
                tint = MaterialTheme.colorScheme.outline
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = title,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = description,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
