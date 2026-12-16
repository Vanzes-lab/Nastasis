package com.nastasis.ui.component

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nastasis.data.sync.SessionState
import com.nastasis.data.sync.UserRole
import com.nastasis.data.sync.UserSessionManager
import com.nastasis.ui.sync.SyncViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppScaffold(
    title: String,
    onLogoutClick: (() -> Unit)? = null,
    onNavigateToClients: (() -> Unit)? = null,
    onNavigateToProcedures: (() -> Unit)? = null,
    onNavigateToScheduleSettings: (() -> Unit)? = null,
    onNavigateToExceptions: (() -> Unit)? = null,
    onNavigateToRequests: (() -> Unit)? = null,
    onNavigateToSettings: (() -> Unit)? = null,
    sessionManager: UserSessionManager? = null,
    content: @Composable (PaddingValues) -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }

    val sessionState = sessionManager?.sessionState?.collectAsStateWithLifecycle(initialValue = SessionState.Loading)?.value
    val userRole = if (sessionState is SessionState.Authenticated) sessionState.session.userRole else null

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = title,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    }
                },
                actions = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SyncStatusIndicator()

                        if (onLogoutClick != null || onNavigateToSettings != null) {
                            Box {
                                IconButton(onClick = { showMenu = true }) {
                                    Icon(
                                        imageVector = Icons.Default.MoreVert,
                                        contentDescription = "Меню"
                                    )
                                }

                                DropdownMenu(
                                    expanded = showMenu,
                                    onDismissRequest = { showMenu = false }
                                ) {
                                    if (userRole == UserRole.MASTER) {
                                        onNavigateToClients?.let {
                                            DropdownMenuItem(
                                                text = { Text("Клиенты") },
                                                onClick = { showMenu = false; it() }
                                            )
                                        }
                                        onNavigateToProcedures?.let {
                                            DropdownMenuItem(
                                                text = { Text("Процедуры") },
                                                onClick = { showMenu = false; it() }
                                            )
                                        }
                                        onNavigateToScheduleSettings?.let {
                                            DropdownMenuItem(
                                                text = { Text("График работы") },
                                                onClick = { showMenu = false; it() }
                                            )
                                        }
                                        onNavigateToExceptions?.let {
                                            DropdownMenuItem(
                                                text = { Text("Исключения") },
                                                onClick = { showMenu = false; it() }
                                            )
                                        }
                                    } else if (userRole == UserRole.CLIENT) {
                                        onNavigateToRequests?.let {
                                            DropdownMenuItem(
                                                text = { Text("Мои запросы") },
                                                onClick = { showMenu = false; it() }
                                            )
                                        }
                                    }

                                    onNavigateToSettings?.let {
                                        DropdownMenuItem(
                                            text = { Text("Настройки") },
                                            onClick = { showMenu = false; it() }
                                        )
                                    }

                                    onLogoutClick?.let {
                                        DropdownMenuItem(
                                            text = { Text("Выход", color = MaterialTheme.colorScheme.error) },
                                            onClick = { showMenu = false; it() }
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { innerPadding ->
        content(innerPadding)
    }
}

@Composable
fun SyncStatusIndicator(
    syncViewModel: SyncViewModel = hiltViewModel()
) {
    val syncStatus by syncViewModel.syncStatus.collectAsStateWithLifecycle()

    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.padding(end = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            when (syncStatus) {
                is com.nastasis.data.sync.SyncStatus.Loading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(12.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Синхронизация...", fontSize = 11.sp)
                }
                is com.nastasis.data.sync.SyncStatus.Success -> {
                    Text("Синхронизировано", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                }
                is com.nastasis.data.sync.SyncStatus.Error -> {
                    Text("Ошибка сети", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                }
                else -> {
                    Text("Готово", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
