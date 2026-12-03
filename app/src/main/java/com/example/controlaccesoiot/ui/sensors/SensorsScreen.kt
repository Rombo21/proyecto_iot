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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.dp
import com.example.controlaccesoiot.data.model.Sensor
import com.example.controlaccesoiot.data.model.Usuario

private val ESTADOS_SENSOR = listOf("ACTIVO", "INACTIVO", "PERDIDO", "BLOQUEADO")
private val FILTROS_SENSOR = listOf("TODOS") + ESTADOS_SENSOR

private val GreenFg = Color(0xFF1B8E3E)
private val GreenBg = Color(0xFFDDF5E3)
private val AmberFg = Color(0xFFB45309)
private val AmberBg = Color(0xFFFEF3C7)
private val RedFg = Color(0xFFC62828)
private val RedBg = Color(0xFFFDE2E2)

@Composable
fun SensorsScreen(
    viewModel: SensorsViewModel
) {
    val uiState by viewModel.uiState.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }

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
                Column {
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
                        label = { Text(filtro) }
                    )
                }
            }

            if (uiState.feedbackMessage != null) {
                Spacer(modifier = Modifier.height(8.dp))
                MessageBanner(
                    text = uiState.feedbackMessage!!,
                    containerColor = GreenBg,
                    contentColor = GreenFg,
                    onDismiss = viewModel::clearMessages
                )
            }

            if (uiState.errorMessage != null) {
                Spacer(modifier = Modifier.height(8.dp))
                MessageBanner(
                    text = uiState.errorMessage!!,
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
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
            usuarios = uiState.usuarios,
            isSaving = uiState.isSaving,
            onDismiss = { showAddDialog = false },
            onConfirm = { codigo, tipo, estado, idUsuario ->
                viewModel.crearSensor(codigo, tipo, estado, idUsuario) {
                    showAddDialog = false
                }
            }
        )
    }
}

@Composable
private fun SensorCard(
    sensor: Sensor,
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
                    modifier = Modifier.weight(1f)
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
                    Column {
                        Text(
                            text = sensor.codigoSensor,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${sensor.tipo} • ${sensor.usuarioNombre ?: "Sin usuario asignado"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    color = badgeBg,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = sensor.estado,
                        color = badgeFg,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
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
    usuarios: List<Usuario>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (codigo: String, tipo: String, estado: String, idUsuario: Int?) -> Unit
) {
    var codigo by remember { mutableStateOf("") }
    var tipo by remember { mutableStateOf("TARJETA") }
    var estado by remember { mutableStateOf("ACTIVO") }
    var selectedUser by remember { mutableStateOf<Usuario?>(null) }
    var userMenuExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text("Registrar nuevo sensor") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        usuarios.forEach { user ->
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
                onClick = { onConfirm(codigo, tipo, estado, selectedUser?.idUsuario) },
                enabled = !isSaving && codigo.isNotBlank()
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        color = Color.White,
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
private fun MessageBanner(
    text: String,
    containerColor: Color,
    contentColor: Color,
    onDismiss: () -> Unit
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = text,
                color = contentColor,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Cerrar",
                    tint = contentColor,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun sensorBadgeColors(estado: String): Pair<Color, Color> {
    return when (estado.uppercase()) {
        "ACTIVO" -> GreenBg to GreenFg
        "PERDIDO" -> AmberBg to AmberFg
        "BLOQUEADO" -> RedBg to RedFg
        else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
}
