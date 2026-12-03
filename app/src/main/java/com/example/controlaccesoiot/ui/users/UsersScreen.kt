package com.example.controlaccesoiot.ui.users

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
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SupervisorAccount
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.controlaccesoiot.data.model.Departamento
import com.example.controlaccesoiot.data.model.Usuario
import com.example.controlaccesoiot.ui.components.StatusBadge
import com.example.controlaccesoiot.ui.components.StatusMessageBanner
import com.example.controlaccesoiot.ui.theme.AppTheme

private val ESTADOS_USUARIO = listOf("ACTIVO", "INACTIVO", "BLOQUEADO")
private val ROLES_ASIGNABLES = listOf("OPERADOR", "ADMIN")

@Composable
fun UsersScreen(
    viewModel: UsersViewModel
) {
    val uiState by viewModel.uiState.collectAsState()
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingUser by remember { mutableStateOf<Usuario?>(null) }
    var deletingUser by remember { mutableStateOf<Usuario?>(null) }
    val statusColors = AppTheme.statusColors

    LaunchedEffect(Unit) {
        viewModel.loadUsers()
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(onClick = { showCreateDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Agregar usuario")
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
                        text = "Gestión de Usuarios",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (viewModel.isSuperAdmin) {
                            "${uiState.usuariosFiltrados.size} usuarios en condominio"
                        } else {
                            "${uiState.usuarios.size} residentes en el departamento"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = viewModel::loadUsers, enabled = !uiState.isLoading) {
                    Icon(Icons.Default.Refresh, contentDescription = "Recargar usuarios")
                }
            }

            if (viewModel.isSuperAdmin && uiState.departamentos.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = uiState.filtroDeptoId == null,
                        onClick = { viewModel.setFiltroDepto(null) },
                        label = { Text("Todos") }
                    )
                    uiState.departamentos.forEach { depto ->
                        FilterChip(
                            selected = uiState.filtroDeptoId == depto.idDepartamento,
                            onClick = { viewModel.setFiltroDepto(depto.idDepartamento) },
                            label = { Text("${depto.torre} - ${depto.numero}") }
                        )
                    }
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
                uiState.isLoading && uiState.usuarios.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                uiState.usuariosFiltrados.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "No hay usuarios registrados.",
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
                        items(uiState.usuariosFiltrados, key = { it.idUsuario }) { user ->
                            UserCard(
                                usuario = user,
                                isSuperAdminViewer = viewModel.isSuperAdmin,
                                isDeleting = uiState.deletingUserId == user.idUsuario,
                                onEdit = { editingUser = user },
                                onDelete = { deletingUser = user }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        UserFormDialog(
            title = if (viewModel.isSuperAdmin) "Nuevo usuario" else "Nuevo usuario operador",
            subtitle = if (viewModel.isSuperAdmin) {
                "Asigna rol (ADMIN u OPERADOR) y la Torre / Departamento."
            } else {
                "Por regla del sistema existe 1 único administrador por departamento; los nuevos residentes se crean como OPERADOR."
            },
            existingUser = null,
            isSuperAdmin = viewModel.isSuperAdmin,
            departamentos = uiState.departamentos,
            isSaving = uiState.isSaving,
            onDismiss = { showCreateDialog = false },
            onConfirm = { nombre, email, password, rol, idDepto, torre, numero, estado, otrosDatos ->
                viewModel.crearUsuario(
                    nombre = nombre,
                    email = email,
                    password = password,
                    rol = rol,
                    estado = estado,
                    otrosDatos = otrosDatos,
                    idDepartamento = idDepto,
                    torre = torre,
                    numero = numero
                ) {
                    showCreateDialog = false
                }
            }
        )
    }

    editingUser?.let { user ->
        UserFormDialog(
            title = "Editar usuario",
            subtitle = "Deja la contraseña vacía si no deseas cambiarla.",
            existingUser = user,
            isSuperAdmin = viewModel.isSuperAdmin,
            departamentos = uiState.departamentos,
            isSaving = uiState.isSaving,
            onDismiss = { editingUser = null },
            onConfirm = { nombre, email, password, rol, idDepto, _, _, estado, otrosDatos ->
                viewModel.actualizarUsuario(
                    idUsuario = user.idUsuario,
                    nombre = nombre,
                    email = email,
                    password = password,
                    rol = rol,
                    idDepartamento = idDepto,
                    estado = estado,
                    otrosDatos = otrosDatos
                ) {
                    editingUser = null
                }
            }
        )
    }

    deletingUser?.let { user ->
        AlertDialog(
            onDismissRequest = { if (uiState.deletingUserId == null) deletingUser = null },
            title = { Text("Eliminar usuario") },
            text = {
                Text("¿Seguro que deseas eliminar a ${user.nombre} (${user.email})? Esta acción no se puede deshacer.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.eliminarUsuario(user) { deletingUser = null }
                    },
                    enabled = uiState.deletingUserId == null,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = statusColors.dangerSolid,
                        contentColor = statusColors.onDangerSolid
                    )
                ) {
                    if (uiState.deletingUserId != null) {
                        CircularProgressIndicator(
                            color = statusColors.onDangerSolid,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { deletingUser = null },
                    enabled = uiState.deletingUserId == null
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UserCard(
    usuario: Usuario,
    isSuperAdminViewer: Boolean,
    isDeleting: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val statusColors = AppTheme.statusColors
    val isSuper = usuario.rol.equals("SUPER_ADMIN", ignoreCase = true)
    val isAdmin = usuario.rol.equals("ADMIN", ignoreCase = true)
    val canDelete = !isSuper && (isSuperAdminViewer || !isAdmin)

    val (estadoBg, estadoFg) = when (usuario.estado.uppercase()) {
        "ACTIVO" -> statusColors.successContainer to statusColors.onSuccessContainer
        "BLOQUEADO" -> statusColors.dangerContainer to statusColors.onDangerContainer
        else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }

    val deptoLabel = if (!usuario.deptoTorre.isNullOrBlank() || !usuario.deptoNumero.isNullOrBlank()) {
        "${usuario.deptoTorre ?: ""} • Depto ${usuario.deptoNumero ?: ""}".trim()
    } else if (isSuper) {
        "Administración General"
    } else {
        null
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                ) {
                    Icon(
                        imageVector = when {
                            isSuper -> Icons.Default.SupervisorAccount
                            isAdmin -> Icons.Default.AdminPanelSettings
                            else -> Icons.Default.Person
                        },
                        contentDescription = null,
                        tint = if (isSuper || isAdmin) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = usuario.nombre,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = usuario.email,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (deptoLabel != null) {
                            Text(
                                text = deptoLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (!usuario.otrosDatos.isNullOrBlank()) {
                            Text(
                                text = usuario.otrosDatos,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    StatusBadge(
                        text = usuario.rol,
                        containerColor = if (isSuper || isAdmin) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = if (isSuper || isAdmin) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    StatusBadge(
                        text = usuario.estado,
                        containerColor = estadoBg,
                        contentColor = estadoFg
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TextButton(onClick = onEdit, enabled = !isDeleting) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Modificar")
                }
                if (canDelete) {
                    TextButton(
                        onClick = onDelete,
                        enabled = !isDeleting,
                        colors = ButtonDefaults.textButtonColors(contentColor = statusColors.onDangerContainer)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Eliminar")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UserFormDialog(
    title: String,
    subtitle: String,
    existingUser: Usuario?,
    isSuperAdmin: Boolean,
    departamentos: List<Departamento>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (
        nombre: String,
        email: String,
        password: String,
        rol: String,
        idDepartamento: Int?,
        torre: String?,
        numero: String?,
        estado: String,
        otrosDatos: String
    ) -> Unit
) {
    val isCreate = existingUser == null
    val isEditingSuper = existingUser?.rol.equals("SUPER_ADMIN", ignoreCase = true)

    var nombre by remember(existingUser) { mutableStateOf(existingUser?.nombre ?: "") }
    var email by remember(existingUser) { mutableStateOf(existingUser?.email ?: "") }
    var password by remember(existingUser) { mutableStateOf("") }
    var rol by remember(existingUser) { mutableStateOf(existingUser?.rol ?: "OPERADOR") }
    var estado by remember(existingUser) { mutableStateOf(existingUser?.estado ?: "ACTIVO") }
    var otrosDatos by remember(existingUser) { mutableStateOf(existingUser?.otrosDatos ?: "") }

    var crearDeptoNuevo by remember(existingUser) { mutableStateOf(false) }
    var selectedDepto by remember(existingUser, departamentos) {
        mutableStateOf(
            departamentos.find { it.idDepartamento == existingUser?.idDepartamento }
                ?: departamentos.firstOrNull()
        )
    }
    var deptoMenuExpanded by remember { mutableStateOf(false) }
    var nuevaTorre by remember { mutableStateOf("") }
    var nuevoNumero by remember { mutableStateOf("") }

    val deptoValido = if (!isSuperAdmin || isEditingSuper) {
        true
    } else if (crearDeptoNuevo) {
        nuevaTorre.isNotBlank() && nuevoNumero.isNotBlank()
    } else {
        selectedDepto != null
    }

    val canSubmit = nombre.isNotBlank() && email.isNotBlank() && (!isCreate || password.isNotBlank()) && deptoValido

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
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = nombre,
                    onValueChange = { nombre = it },
                    label = { Text("Nombre completo") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Correo electrónico") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(if (isCreate) "Contraseña" else "Nueva contraseña (opcional)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )

                if (isSuperAdmin && !isEditingSuper) {
                    Text(text = "Rol en el departamento", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ROLES_ASIGNABLES.forEach { option ->
                            FilterChip(
                                selected = rol == option,
                                onClick = { rol = option },
                                label = { Text(option) }
                            )
                        }
                    }

                    Text(text = "Torre y Departamento", style = MaterialTheme.typography.labelMedium)
                    if (isCreate) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = !crearDeptoNuevo,
                                onClick = { crearDeptoNuevo = false },
                                label = { Text("Existente") }
                            )
                            FilterChip(
                                selected = crearDeptoNuevo,
                                onClick = { crearDeptoNuevo = true },
                                label = { Text("Nueva Torre / Depto") }
                            )
                        }
                    }

                    if (crearDeptoNuevo && isCreate) {
                        OutlinedTextField(
                            value = nuevaTorre,
                            onValueChange = { nuevaTorre = it },
                            label = { Text("Torre (ej: Torre B)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = nuevoNumero,
                            onValueChange = { nuevoNumero = it },
                            label = { Text("N° Depto (ej: 101)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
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
                }

                OutlinedTextField(
                    value = otrosDatos,
                    onValueChange = { otrosDatos = it },
                    label = { Text("Otros datos (teléfono, RUT, etc.)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(text = "Estado", style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ESTADOS_USUARIO.forEach { option ->
                        FilterChip(
                            selected = estado == option,
                            onClick = { estado = option },
                            label = { Text(option) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        nombre,
                        email,
                        password,
                        rol,
                        if (crearDeptoNuevo && isCreate) null else selectedDepto?.idDepartamento,
                        if (crearDeptoNuevo && isCreate) nuevaTorre else null,
                        if (crearDeptoNuevo && isCreate) nuevoNumero else null,
                        estado,
                        otrosDatos
                    )
                },
                enabled = !isSaving && canSubmit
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
