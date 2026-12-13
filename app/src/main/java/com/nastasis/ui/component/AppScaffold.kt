package com.nastasis.ui.component

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nastasis.data.sync.SyncStatus
import com.nastasis.ui.sync.SyncViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppScaffold(
    title: String,
    onLogoutClick: (() -> Unit)? = null,
    syncViewModel: SyncViewModel = hiltViewModel(),
    content: @Composable (PaddingValues) -> Unit
) {
    val syncStatus by syncViewModel.syncStatus.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                actions = {
                    // Индикатор статуса синхронизации
                    SyncStatusIndicator(status = syncStatus)

                    // Кнопка выхода (logout)
                    if (onLogoutClick != null) {
                        IconButton(onClick = onLogoutClick) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                contentDescription = "Выйти"
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            )
        }
    ) { innerPadding ->
        content(innerPadding)
    }
}

@Composable
fun SyncStatusIndicator(status: SyncStatus) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.padding(end = 8.dp)
    ) {
        when (status) {
            is SyncStatus.Loading -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            is SyncStatus.Success -> {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Синхронизировано",
                    tint = Color(0xFF4CAF50),
                    modifier = Modifier.size(20.dp)
                )
            }
            is SyncStatus.Offline -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.CloudOff,
                        contentDescription = "Офлайн",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Offline",
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
            is SyncStatus.Error -> {
                Text(
                    text = "Ошибка",
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 12.sp,
                    style = MaterialTheme.typography.labelMedium
                )
            }
            is SyncStatus.Idle -> {
                // Ничего не показыввать
            }
        }
    }
}
