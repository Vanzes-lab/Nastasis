package com.nastasis.ui.calendar

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nastasis.ui.component.AppScaffold

@Composable
fun ClientCalendarScreen(
    onLogoutClick: () -> Unit
) {
    AppScaffold(
        title = "Календарь клиента",
        onLogoutClick = onLogoutClick
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Календарь клиента",
                    fontSize = 22.sp,
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Здесь будут ваши онлайн-записи к мастеру",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
