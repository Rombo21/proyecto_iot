package com.example.controlaccesoiot.ui.users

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.controlaccesoiot.data.model.Usuario

private val ESTADOS_USUARIO = listOf("ACTIVO", "INACTIVO", "BLOQUEADO")
private val GreenFg = Color(0xFF1B8E3E)
private val GreenBg = Color(0xFFDDF5E3)
private val RedFg = Color(0xFFC62828)
private val RedBg = Color(0xFFFDE2E2)

@Composable
fun UsersScreen(
    viewModel: UsersViewModel
) {
    val uiState by viewModel.uiState.collectAsState()
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingUser by remember { mutableStateOf<Usuario?>(null) }
    var deletingUser by remember { mutableStateOf<Usuario?>(null) }

    LaunchedEffect(Unit) {
        viewModel.loadUsers()
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(onClick = { showCreateDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Agregar operador")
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
                        text = "Gestión de Usuarios",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${uiState.usuarios.size} residentes en el departamento",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = viewModel::loadUsers, enabled = !uiState.isLoading) {
                    Icon(Icons.Default.Refresh, contentDescription = "Recargar usuarios")
                }
            }

            if (uiState.feedbackMessage != null) {
                Spacer(modifier = Modifier.height(8.dp))
                BannerAviso(
                    text = uiState.feedbackMessage!!,
                    containerColor = GreenBg,
                    contentColor = GreenFg,
                    onDismiss = viewModel::clearMessages
                )
            }

            if (uiState.errorMessage != null) {
                Spacer(modifier = Modifier.height(8.dp))
                BannerAviso(
                    text = uiState.errorMessage!!,
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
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

                uiState.usuarios.isEmpty() -> {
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
                        items(uiState.usuarios, key = { it.idUsuario }) { user ->
                            UserCard(
                                usuario = user,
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
            title = "Nuevo usuario operador",
            subtitle = "Por regla del sistema existe 1 único administrador por departamento; los nuevos residentes se crean como OPERADOR.",
            existingUser = null,
            isSaving = uiState.isSaving,
            onDismiss = { showCreateDialog = false },
            onConfirm = { nombre, email, password, estado, otrosDatos ->
                viewModel.crearUsuario(nombre, email, password, estado, otrosDatos) {
                    showCreateDialog = false
                }
            }
        )
    }

    editingUser?.let { user ->
        UserFormDialog(
            title = "Editar usuario",
            subtitle = "Rol: ${user.rol} (deja la contraseña vacía si no deseas cambiarla).",
            existingUser = user,
            isSaving = uiState.isSaving,
            onDismiss = { editingUser = null },
            onConfirm = { nombre, email, password, estado, otrosDatos ->
                viewModel.actualizarUsuario(
                    idUsuario = user.idUsuario,
                    nombre = nombre,
                    email = email,
                    password = password,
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
                    colors = ButtonDefaults.buttonColors(containerColor = RedFg)
                ) {
                    if (uiState.deletingUserId != null) {
                        CircularProgressIndicator(
                            color = Color.White,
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

@Composable
private fun UserCard(
    usuario: Usuario,
    isDeleting: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isAdmin = usuario.rol.equals("ADMIN", ignoreCase = true)
    val (estadoBg, estadoFg) = when (usuario.estado.uppercase()) {
        "ACTIVO" -> GreenBg to GreenFg
        "BLOQUEADO" -> RedBg to RedFg
        else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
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
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (isAdmin) Icons.Default.AdminPanelSettings else Icons.Default.Person,
                        contentDescription = null,
                        tint = if (isAdmin) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                    )
                    Column {
                        Text(
                            text = usuario.nombre,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = usuario.email,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!usuario.otrosDatos.isNullOrBlank()) {
                            Text(
                                text = usuario.otrosDatos,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        color = if (isAdmin) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = usuario.rol,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Surface(color = estadoBg, shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = usuario.estado,
                            color = estadoFg,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onEdit, enabled = !isDeleting) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Modificar")
                }
                if (!isAdmin) {
                    TextButton(
                        onClick = onDelete,
                        enabled = !isDeleting,
                        colors = ButtonDefaults.textButtonColors(contentColor = RedFg)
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

@Composable
private fun UserFormDialog(
    title: String,
    subtitle: String,
    existingUser: Usuario?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (nombre: String, email: String, password: String, estado: String, otrosDatos: String) -> Unit
) {
    var nombre by remember(existingUser) { mutableStateOf(existingUser?.nombre ?: "") }
    var email by remember(existingUser) { mutableStateOf(existingUser?.email ?: "") }
    var password by remember(existingUser) { mutableStateOf("") }
    var estado by remember(existingUser) { mutableStateOf(existingUser?.estado ?: "ACTIVO") }
    var otrosDatos by remember(existingUser) { mutableStateOf(existingUser?.otrosDatos ?: "") }

    val isCreate = existingUser == null
    val canSubmit = nombre.isNotBlank() && email.isNotBlank() && (!isCreate || password.isNotBlank())

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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

                OutlinedTextField(
                    value = otrosDatos,
                    onValueChange = { otrosDatos = it },
                    label = { Text("Otros datos (teléfono, RUT, etc.)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(text = "Estado", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
                onClick = { onConfirm(nombre, email, password, estado, otrosDatos) },
                enabled = !isSaving && canSubmit
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        color = Color.White,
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

@Composable
private fun BannerAviso(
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
