package com.example.controlaccesoiot.ui.sensors

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.controlaccesoiot.data.model.Departamento
import com.example.controlaccesoiot.data.model.Sensor
import com.example.controlaccesoiot.data.model.Usuario
import com.example.controlaccesoiot.ui.components.StatusBadge
import com.example.controlaccesoiot.ui.components.StatusMessageBanner
import com.example.controlaccesoiot.ui.theme.AppTheme

private val ESTADOS_SENSOR = listOf("ACTIVO", "INACTIVO", "PERDIDO", "BLOQUEADO")
private val FILTROS_SENSOR = listOf("TODOS") + ESTADOS_SENSOR

@Composable
fun SensorsScreen(
    viewModel: SensorsViewModel
) {
    val uiState by viewModel.uiState.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }
    val statusColors = AppTheme.statusColors

    LaunchedEffect(Unit) {
        viewModel.loadData()
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Registrar sensor")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Gestión de Sensores RFID",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${uiState.sensores.size} dispositivos registrados",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = viewModel::loadData, enabled = !uiState.isLoading) {
                    Icon(Icons.Default.Refresh, contentDescription = "Recargar sensores")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FILTROS_SENSOR.forEach { filtro ->
                    FilterChip(
                        selected = uiState.filtroEstado == filtro,
                        onClick = { viewModel.setFiltroEstado(filtro) },
                        label = { Text(if (filtro == "TODOS") "Todos" else filtro) }
                    )
                }
            }

            if (uiState.feedbackMessage != null) {
                Spacer(modifier = Modifier.height(8.dp))
                StatusMessageBanner(
                    text = uiState.feedbackMessage!!,
                    containerColor = statusColors.successContainer,
                    contentColor = statusColors.onSuccessContainer,
                    onDismiss = viewModel::clearMessages
                )
            }

            if (uiState.errorMessage != null) {
                Spacer(modifier = Modifier.height(8.dp))
                StatusMessageBanner(
                    text = uiState.errorMessage!!,
                    containerColor = statusColors.dangerContainer,
                    contentColor = statusColors.onDangerContainer,
                    onDismiss = viewModel::clearMessages
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            when {
                uiState.isLoading && uiState.sensores.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }

                uiState.sensoresFiltrados.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No hay sensores para el filtro seleccionado.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 80.dp)
                    ) {
                        items(uiState.sensoresFiltrados, key = { it.idSensor }) { sensor ->
                            SensorCard(
                                sensor = sensor,
                                showDepto = viewModel.isSuperAdmin,
                                isUpdating = uiState.updatingSensorId == sensor.idSensor,
                                onChangeEstado = { nuevo ->
                                    viewModel.cambiarEstadoSensor(sensor, nuevo)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddSensorDialog(
            isSuperAdmin = viewModel.isSuperAdmin,
            departamentos = uiState.departamentos,
            usuarios = uiState.usuarios,
            isSaving = uiState.isSaving,
            onDismiss = { showAddDialog = false },
            onConfirm = { codigo, tipo, estado, idUsuario, idDepto ->
                viewModel.crearSensor(codigo, tipo, estado, idUsuario, idDepto) {
                    showAddDialog = false
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SensorCard(
    sensor: Sensor,
    showDepto: Boolean,
    isUpdating: Boolean,
    onChangeEstado: (String) -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val isActive = sensor.estado.equals("ACTIVO", ignoreCase = true)
    val (badgeBg, badgeFg) = sensorBadgeColors(sensor.estado)

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                ) {
                    Icon(
                        imageVector = if (sensor.tipo.equals("LLAVERO", ignoreCase = true)) {
                            Icons.Default.Key
                        } else {
                            Icons.Default.CreditCard
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = sensor.codigoSensor,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${sensor.tipo} • ${sensor.usuarioNombre ?: "Sin usuario asignado"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (showDepto && (!sensor.deptoTorre.isNullOrBlank() || !sensor.deptoNumero.isNullOrBlank())) {
                            Text(
                                text = "${sensor.deptoTorre ?: ""} • Depto ${sensor.deptoNumero ?: ""}".trim(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                StatusBadge(
                    text = sensor.estado,
                    containerColor = badgeBg,
                    contentColor = badgeFg
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(
                        checked = isActive,
                        enabled = !isUpdating,
                        onCheckedChange = { checked ->
                            onChangeEstado(if (checked) "ACTIVO" else "INACTIVO")
                        }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isActive) "Habilitado" else "Deshabilitado",
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Box {
                    OutlinedButton(
                        onClick = { menuExpanded = true },
                        enabled = !isUpdating
                    ) {
                        if (isUpdating) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text("Cambiar estado")
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        ESTADOS_SENSOR.forEach { estadoOption ->
                            DropdownMenuItem(
                                text = { Text(estadoOption) },
                                onClick = {
                                    menuExpanded = false
                                    onChangeEstado(estadoOption)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddSensorDialog(
    isSuperAdmin: Boolean,
    departamentos: List<Departamento>,
    usuarios: List<Usuario>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (codigo: String, tipo: String, estado: String, idUsuario: Int?, idDepartamento: Int?) -> Unit
) {
    var codigo by remember { mutableStateOf("") }
    var tipo by remember { mutableStateOf("TARJETA") }
    var estado by remember { mutableStateOf("ACTIVO") }
    var selectedDepto by remember(departamentos) { mutableStateOf(departamentos.firstOrNull()) }
    var deptoMenuExpanded by remember { mutableStateOf(false) }

    val usuariosFiltrados = remember(isSuperAdmin, selectedDepto, usuarios) {
        if (!isSuperAdmin || selectedDepto == null) {
            usuarios
        } else {
            usuarios.filter { it.idDepartamento == selectedDepto?.idDepartamento }
        }
    }

    var selectedUser by remember(selectedDepto) { mutableStateOf<Usuario?>(null) }
    var userMenuExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text("Registrar nuevo sensor") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = codigo,
                    onValueChange = { codigo = it.uppercase() },
                    label = { Text("Código único (UID / MAC RFID)") },
                    placeholder = { Text("Ej: A1B2C3D4") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Tipo de dispositivo",
                    style = MaterialTheme.typography.labelMedium
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("TARJETA", "LLAVERO").forEach { option ->
                        FilterChip(
                            selected = tipo == option,
                            onClick = { tipo = option },
                            label = { Text(option) }
                        )
                    }
                }

                Text(
                    text = "Estado inicial",
                    style = MaterialTheme.typography.labelMedium
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ESTADOS_SENSOR.forEach { option ->
                        FilterChip(
                            selected = estado == option,
                            onClick = { estado = option },
                            label = { Text(option) }
                        )
                    }
                }

                if (isSuperAdmin) {
                    Text(
                        text = "Departamento (Torre / N°)",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Box {
                        OutlinedButton(
                            onClick = { deptoMenuExpanded = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = selectedDepto?.let { "${it.torre} - Depto ${it.numero}" }
                                    ?: "Selecciona departamento",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                        }
                        DropdownMenu(
                            expanded = deptoMenuExpanded,
                            onDismissRequest = { deptoMenuExpanded = false }
                        ) {
                            departamentos.forEach { depto ->
                                DropdownMenuItem(
                                    text = { Text("${depto.torre} - Depto ${depto.numero}") },
                                    onClick = {
                                        selectedDepto = depto
                                        deptoMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "Usuario asignado",
                    style = MaterialTheme.typography.labelMedium
                )
                Box {
                    OutlinedButton(
                        onClick = { userMenuExpanded = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = selectedUser?.let { "${it.nombre} (${it.rol})" } ?: "Sin asignar",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                    }
                    DropdownMenu(
                        expanded = userMenuExpanded,
                        onDismissRequest = { userMenuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Sin asignar") },
                            onClick = {
                                selectedUser = null
                                userMenuExpanded = false
                            }
                        )
                        usuariosFiltrados.forEach { user ->
                            DropdownMenuItem(
                                text = { Text("${user.nombre} (${user.rol})") },
                                onClick = {
                                    selectedUser = user
                                    userMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        codigo,
                        tipo,
                        estado,
                        selectedUser?.idUsuario,
                        selectedDepto?.idDepartamento
                    )
                },
                enabled = !isSaving && codigo.isNotBlank() && (!isSuperAdmin || selectedDepto != null)
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
private fun sensorBadgeColors(estado: String): Pair<Color, Color> {
    val statusColors = AppTheme.statusColors
    return when (estado.uppercase()) {
        "ACTIVO" -> statusColors.successContainer to statusColors.onSuccessContainer
        "PERDIDO" -> statusColors.warningContainer to statusColors.onWarningContainer
        "BLOQUEADO" -> statusColors.dangerContainer to statusColors.onDangerContainer
        else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
}
