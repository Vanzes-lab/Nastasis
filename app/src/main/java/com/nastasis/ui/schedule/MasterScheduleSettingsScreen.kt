package com.nastasis.ui.schedule

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nastasis.data.local.entity.MasterScheduleEntity
import com.nastasis.ui.component.AppScaffold
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MasterScheduleSettingsScreen(
    onNavigateBack: () -> Unit,
    viewModel: MasterScheduleViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val schedules by viewModel.schedules.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val isSuccess by viewModel.isSuccess.collectAsStateWithLifecycle()

    LaunchedEffect(isSuccess) {
        if (isSuccess) {
            Toast.makeText(context, "График работы сохранен", Toast.LENGTH_SHORT).show()
            onNavigateBack()
        }
    }

    AppScaffold(
        title = "Настройка графика",
        onLogoutClick = null
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(schedules) { scheduleItem ->
                    ScheduleDayRowItem(
                        item = scheduleItem,
                        onUpdate = { dayOfWeek, isDayOff, startTime, endTime ->
                            viewModel.updateScheduleDay(dayOfWeek, isDayOff, startTime, endTime)
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = { viewModel.saveAll() },
                enabled = !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(10.dp)
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Text("Сохранить график", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun ScheduleDayRowItem(
    item: MasterScheduleEntity,
    onUpdate: (dayOfWeek: Int, isDayOff: Boolean, startTime: LocalTime, endTime: LocalTime) -> Unit
) {
    val dayName = when (item.dayOfWeek) {
        1 -> "Понедельник"
        2 -> "Вторник"
        3 -> "Среда"
        4 -> "Четверг"
        5 -> "Пятница"
        6 -> "Суббота"
        7 -> "Воскресенье"
        else -> "День ${item.dayOfWeek}"
    }

    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm") }

    var startTimeText by remember(item.startTime) { mutableStateOf(item.startTime.format(timeFormatter)) }
    var endTimeText by remember(item.endTime) { mutableStateOf(item.endTime.format(timeFormatter)) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (item.isDayOff) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainer
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = dayName,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (item.isDayOff) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Выходной", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.width(4.dp))
                    Checkbox(
                        checked = item.isDayOff,
                        onCheckedChange = { checked ->
                            onUpdate(item.dayOfWeek, checked, item.startTime, item.endTime)
                        }
                    )
                }
            }

            if (!item.isDayOff) {
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = startTimeText,
                        onValueChange = { input ->
                            startTimeText = input
                            val parsed = try { LocalTime.parse(input, timeFormatter) } catch (e: Exception) { null }
                            if (parsed != null) {
                                onUpdate(item.dayOfWeek, item.isDayOff, parsed, item.endTime)
                            }
                        },
                        label = { Text("Начало") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )

                    OutlinedTextField(
                        value = endTimeText,
                        onValueChange = { input ->
                            endTimeText = input
                            val parsed = try { LocalTime.parse(input, timeFormatter) } catch (e: Exception) { null }
                            if (parsed != null) {
                                onUpdate(item.dayOfWeek, item.isDayOff, item.startTime, parsed)
                            }
                        },
                        label = { Text("Конец") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
