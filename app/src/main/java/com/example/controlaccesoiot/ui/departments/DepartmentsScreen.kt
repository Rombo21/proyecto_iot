package com.example.controlaccesoiot.ui.departments

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.controlaccesoiot.data.model.Departamento
import com.example.controlaccesoiot.ui.components.StatusBadge
import com.example.controlaccesoiot.ui.components.StatusMessageBanner
import com.example.controlaccesoiot.ui.theme.AppTheme

@Composable
fun DepartmentsScreen(
    viewModel: DepartmentsViewModel
) {
    val uiState by viewModel.uiState.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }
    var editingDepto by remember { mutableStateOf<Departamento?>(null) }
    val statusColors = AppTheme.statusColors

    LaunchedEffect(Unit) {
        viewModel.loadDepartamentos()
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Nuevo departamento")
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
                        text = "Torres y Departamentos",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${uiState.departamentos.size} departamentos en el condominio",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = viewModel::loadDepartamentos, enabled = !uiState.isLoading) {
                    Icon(Icons.Default.Refresh, contentDescription = "Recargar departamentos")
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
                uiState.isLoading && uiState.departamentos.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                uiState.departamentos.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "No hay departamentos registrados.",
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
                        items(uiState.departamentos, key = { it.idDepartamento }) { depto ->
                            DepartamentoCard(
                                depto = depto,
                                onEdit = { editingDepto = depto }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        DepartamentoFormDialog(
            title = "Nuevo departamento",
            existingDepto = null,
            isSaving = uiState.isSaving,
            onDismiss = { showAddDialog = false },
            onConfirm = { torre, numero, otros ->
                viewModel.crearDepartamento(torre, numero, otros) {
                    showAddDialog = false
                }
            }
        )
    }

    editingDepto?.let { depto ->
        DepartamentoFormDialog(
            title = "Editar departamento",
            existingDepto = depto,
            isSaving = uiState.isSaving,
            onDismiss = { editingDepto = null },
            onConfirm = { torre, numero, otros ->
                viewModel.actualizarDepartamento(
                    idDepartamento = depto.idDepartamento,
                    torre = torre,
                    numero = numero,
                    otrosDatos = otros
                ) {
                    editingDepto = null
                }
            }
        )
    }
}

@Composable
private fun DepartamentoCard(
    depto: Departamento,
    onEdit: () -> Unit
) {
    val statusColors = AppTheme.statusColors
    val hasAdmin = !depto.adminNombre.isNullOrBlank()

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
                        imageVector = Icons.Default.Apartment,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${depto.torre} • Depto ${depto.numero}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (hasAdmin) "Admin: ${depto.adminNombre}" else "Sin administrador asignado",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (hasAdmin) MaterialTheme.colorScheme.onSurfaceVariant else statusColors.onWarningContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!depto.otrosDatos.isNullOrBlank()) {
                            Text(
                                text = depto.otrosDatos,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                StatusBadge(
                    text = "${depto.totalUsuarios} usuarios",
                    containerColor = if (hasAdmin) MaterialTheme.colorScheme.primaryContainer else statusColors.warningContainer,
                    contentColor = if (hasAdmin) MaterialTheme.colorScheme.onPrimaryContainer else statusColors.onWarningContainer
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Editar")
                }
            }
        }
    }
}

@Composable
private fun DepartamentoFormDialog(
    title: String,
    existingDepto: Departamento?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (torre: String, numero: String, otrosDatos: String) -> Unit
) {
    var torre by remember(existingDepto) { mutableStateOf(existingDepto?.torre ?: "") }
    var numero by remember(existingDepto) { mutableStateOf(existingDepto?.numero ?: "") }
    var otrosDatos by remember(existingDepto) { mutableStateOf(existingDepto?.otrosDatos ?: "") }
    val isCreate = existingDepto == null

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = torre,
                    onValueChange = { torre = it },
                    label = { Text("Torre / Edificio") },
                    placeholder = { Text("Ej: Torre B") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = numero,
                    onValueChange = { numero = it },
                    label = { Text("Número de departamento") },
                    placeholder = { Text("Ej: 101") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = otrosDatos,
                    onValueChange = { otrosDatos = it },
                    label = { Text("Otros datos (piso, referencia)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(torre, numero, otrosDatos) },
                enabled = !isSaving && torre.isNotBlank() && numero.isNotBlank()
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(if (isCreate) "Crear" else "Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text("Cancelar")
            }
        }
    )
}
