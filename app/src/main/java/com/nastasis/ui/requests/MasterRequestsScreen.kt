package com.nastasis.ui.requests

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nastasis.ui.component.AppScaffold
import com.nastasis.ui.requests.model.RequestUiModel
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun MasterRequestsScreen(
    onNavigateToChat: (String) -> Unit,
    onNavigateBack: () -> Unit,
    viewModel: MasterRequestsViewModel = hiltViewModel()
) {
    val requests by viewModel.requests.collectAsStateWithLifecycle()

    AppScaffold(
        title = "Входящие запросы",
        onLogoutClick = null
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            color = MaterialTheme.colorScheme.background
        ) {
            if (requests.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "У вас пока нет входящих запросов",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 16.sp
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(requests) { model ->
                        RequestCardItem(
                            model = model,
                            onClick = {
                                onNavigateToChat(model.request.uuid)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RequestCardItem(
    model: RequestUiModel,
    onClick: () -> Unit
) {
    val dateFormatted = remember(model.request.date) {
        model.request.date.format(DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale("ru")))
    }
    val timeFormatted = remember(model.request.time) {
        model.request.time.format(DateTimeFormatter.ofPattern("HH:mm"))
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = model.clientName,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                StatusBadge(status = model.request.status)
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Запрос на $dateFormatted в $timeFormatted",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = model.request.messageText,
                fontSize = 14.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun StatusBadge(status: String) {
    val (text, containerColor, contentColor) = when (status) {
        "Responded" -> Triple("Отвечено", Color(0xFFE3F2FD), Color(0xFF1976D2))
        "Accepted" -> Triple("Принято", Color(0xE8E8F5E9), Color(0xFF2E7D32))
        "Rejected" -> Triple("Отклонено", Color(0xFFFFEBEE), Color(0xFFC62828))
        else -> Triple("Ожидает", Color(0xFFFFF3E0), Color(0xFFE65100))
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        modifier = Modifier.padding(start = 8.dp)
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
