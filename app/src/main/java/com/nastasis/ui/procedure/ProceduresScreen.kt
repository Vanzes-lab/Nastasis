package com.nastasis.ui.procedure

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nastasis.data.local.entity.ProcedureEntity
import com.nastasis.ui.component.AppScaffold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProceduresScreen(
    onNavigateBack: () -> Unit,
    viewModel: ProceduresViewModel = hiltViewModel()
) {
    val procedures by viewModel.procedures.collectAsStateWithLifecycle()
    var editingProcedure by remember { mutableStateOf<ProcedureEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingProcedure = null
                    showAddDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Добавить процедуру")
            }
        }
    ) { scaffoldPadding ->
        Box(modifier = Modifier.padding(scaffoldPadding)) {
            AppScaffold(
                title = "Процедуры мастера",
                onLogoutClick = null
            ) { innerPadding ->
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    color = MaterialTheme.colorScheme.background
                ) {
                    if (procedures.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Список процедур пуст. Нажмите +, чтобы добавить.",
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
                            items(procedures) { procedure ->
                                ProcedureCardItem(
                                    procedure = procedure,
                                    onEditClick = {
                                        editingProcedure = procedure
                                        showAddDialog = true
                                    },
                                    onDeleteClick = {
                                        viewModel.deleteProcedure(procedure)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showAddDialog) {
            AddEditProcedureDialog(
                procedure = editingProcedure,
                onDismiss = { showAddDialog = false },
                onSave = { name, desc, price, duration ->
                    viewModel.saveProcedure(
                        existingUuid = editingProcedure?.uuid,
                        name = name,
                        description = desc,
                        price = price,
                        duration = duration
                    )
                    showAddDialog = false
                }
            )
        }
    }
}

@Composable
fun ProcedureCardItem(
    procedure: ProcedureEntity,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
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
                    text = procedure.name,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (procedure.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = procedure.description,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "${procedure.price} ₽ • ${procedure.duration} мин",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Row {
                IconButton(onClick = onEditClick) {
                    Icon(imageVector = Icons.Default.Edit, contentDescription = "Редактировать")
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
}

@Composable
fun AddEditProcedureDialog(
    procedure: ProcedureEntity?,
    onDismiss: () -> Unit,
    onSave: (name: String, description: String, price: Double, duration: Int) -> Unit
) {
    var name by remember { mutableStateOf(procedure?.name ?: "") }
    var description by remember { mutableStateOf(procedure?.description ?: "") }
    var priceStr by remember { mutableStateOf(procedure?.price?.toString() ?: "") }
    var durationStr by remember { mutableStateOf(procedure?.duration?.toString() ?: "30") }

    val isPriceValid = priceStr.toDoubleOrNull()?.let { it > 0 } == true
    val isDurationValid = durationStr.toIntOrNull()?.let { it > 0 && it % 15 == 0 } == true
    val isValid = name.isNotBlank() && isPriceValid && isDurationValid

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (procedure == null) "Добавить процедуру" else "Редактировать процедуру",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Название") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Описание") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = priceStr,
                    onValueChange = { priceStr = it },
                    label = { Text("Цена (руб)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = durationStr,
                    onValueChange = { durationStr = it },
                    label = { Text("Длительность (мин, кратно 15)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    isError = !isDurationValid && durationStr.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name,
                        description,
                        priceStr.toDoubleOrNull() ?: 0.0,
                        durationStr.toIntOrNull() ?: 30
                    )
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
