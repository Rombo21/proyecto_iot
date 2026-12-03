package com.example.controlaccesoiot.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.controlaccesoiot.data.model.EventoAcceso
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

private val GreenAccess = Color(0xFF1B8E3E)
private val GreenContainer = Color(0xFFDDF5E3)
private val RedDenied = Color(0xFFC62828)
private val RedContainer = Color(0xFFFDE2E2)

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    userName: String,
    userRole: String
) {
    val uiState by viewModel.uiState.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current

    // Polling en tiempo real solo mientras HomeScreen está visible y la app en estado STARTED
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var firstLoad = true
            while (isActive) {
                viewModel.refreshDashboard(silent = !firstLoad)
                firstLoad = false
                delay(2000L)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (uiState.feedbackMessage != null) {
            StatusBanner(
                text = uiState.feedbackMessage!!,
                containerColor = GreenContainer,
                contentColor = GreenAccess,
                onDismiss = viewModel::clearFeedback
            )
        }

        if (uiState.errorMessage != null) {
            StatusBanner(
                text = uiState.errorMessage!!,
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                onDismiss = viewModel::clearFeedback
            )
        }

        // 1. Tarjeta de Estado de Barrera + Llavero Digital
        BarreraControlCard(
            uiState = uiState,
            userName = userName,
            userRole = userRole,
            onRefresh = viewModel::manualRefresh,
            onOpenBarrier = { viewModel.enviarAccionBarrera("ABRIR") },
            onCloseBarrier = { viewModel.enviarAccionBarrera("CERRAR") }
        )

        // 2. Tarjeta de Monitoreo en Tiempo Real (Intentos RFID)
        RealTimeAccessCard(
            ultimoEvento = uiState.ultimoEvento,
            isSendingAction = uiState.isSendingAction,
            accionEnCurso = uiState.accionEnCurso,
            onAllowAccess = { viewModel.enviarAccionBarrera("PERMITIR") },
            onDenyAccess = { viewModel.enviarAccionBarrera("DENEGAR") }
        )

        // 3. Vista rápida de últimos movimientos
        RecentEventsSummaryCard(eventos = uiState.eventosRecientes)
    }
}

@Composable
private fun BarreraControlCard(
    uiState: HomeUiState,
    userName: String,
    userRole: String,
    onRefresh: () -> Unit,
    onOpenBarrier: () -> Unit,
    onCloseBarrier: () -> Unit
) {
    val isOpen = uiState.estadoBarrera.equals("ABIERTA", ignoreCase = true)
    val badgeBg = if (isOpen) GreenContainer else MaterialTheme.colorScheme.surfaceVariant
    val badgeFg = if (isOpen) GreenAccess else MaterialTheme.colorScheme.onSurfaceVariant

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Llavero Digital",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$userName ($userRole)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onRefresh) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Actualizar estado"
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Surface(
                color = badgeBg,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = if (isOpen) Icons.Default.LockOpen else Icons.Default.Lock,
                        contentDescription = null,
                        tint = badgeFg,
                        modifier = Modifier.size(28.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Estado actual de la barrera",
                            style = MaterialTheme.typography.labelMedium,
                            color = badgeFg
                        )
                        Text(
                            text = if (uiState.isLoadingInitial && uiState.estadoBarrera == "DESCONOCIDO") {
                                "Consultando..."
                            } else {
                                uiState.estadoBarrera
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = badgeFg
                        )
                    }
                }
            }

            if (!uiState.comandoPendiente.isNullOrBlank() && uiState.comandoPendiente != "NINGUNO") {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Comando pendiente para NodeMCU: ${uiState.comandoPendiente}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onOpenBarrier,
                    enabled = !uiState.isSendingAction,
                    colors = ButtonDefaults.buttonColors(containerColor = GreenAccess),
                    modifier = Modifier.weight(1f)
                ) {
                    if (uiState.isSendingAction && uiState.accionEnCurso == "ABRIR") {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Abrir barrera")
                }

                OutlinedButton(
                    onClick = onCloseBarrier,
                    enabled = !uiState.isSendingAction,
                    modifier = Modifier.weight(1f)
                ) {
                    if (uiState.isSendingAction && uiState.accionEnCurso == "CERRAR") {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    } else {
                        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Cerrar barrera")
                }
            }
        }
    }
}

@Composable
private fun RealTimeAccessCard(
    ultimoEvento: EventoAcceso?,
    isSendingAction: Boolean,
    accionEnCurso: String?,
    onAllowAccess: () -> Unit,
    onDenyAccess: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(GreenAccess)
                )
                Icon(
                    imageVector = Icons.Default.Sensors,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Monitor en Tiempo Real",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (ultimoEvento == null) {
                Text(
                    text = "Sin eventos registrados aún. Cuando alguien acerque una tarjeta/llavero al lector RFID o uses la app, aparecerá aquí al instante.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val isAllowed = ultimoEvento.resultado.equals("PERMITIDO", ignoreCase = true)
                val statusBg = if (isAllowed) GreenContainer else RedContainer
                val statusFg = if (isAllowed) GreenAccess else RedDenied
                val statusLabel = if (isAllowed) "VÁLIDO • PERMITIDO" else "FALLIDO • DENEGADO"

                Surface(
                    color = statusBg,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (isAllowed) Icons.Default.CheckCircle else Icons.Default.Warning,
                                contentDescription = null,
                                tint = statusFg
                            )
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = statusFg
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "Persona: ${ultimoEvento.usuarioNombre ?: "Visitante / No asignado"}",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        val origenText = if (!ultimoEvento.codigoSensor.isNullOrBlank()) {
                            "${ultimoEvento.sensorTipo ?: "RFID"} • UID: ${ultimoEvento.codigoSensor}"
                        } else {
                            "App Móvil (Llavero digital)"
                        }
                        Text(
                            text = "Dispositivo: $origenText",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Evento: ${ultimoEvento.tipoEvento} • ${formatFechaHora(ultimoEvento.fechaHora)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!ultimoEvento.detalle.isNullOrBlank()) {
                            Text(
                                text = ultimoEvento.detalle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Respuesta directa al portón (Aro LED + Servo):",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onAllowAccess,
                    enabled = !isSendingAction,
                    colors = ButtonDefaults.buttonColors(containerColor = GreenAccess),
                    modifier = Modifier.weight(1f)
                ) {
                    if (isSendingAction && accionEnCurso == "PERMITIR") {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Permitir Acceso")
                }

                Button(
                    onClick = onDenyAccess,
                    enabled = !isSendingAction,
                    colors = ButtonDefaults.buttonColors(containerColor = RedDenied),
                    modifier = Modifier.weight(1f)
                ) {
                    if (isSendingAction && accionEnCurso == "DENEGAR") {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(Icons.Default.Block, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Denegar Acceso")
                }
            }
        }
    }
}

@Composable
private fun RecentEventsSummaryCard(eventos: List<EventoAcceso>) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Últimos movimientos",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))

            if (eventos.isEmpty()) {
                Text(
                    text = "No hay movimientos recientes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                eventos.forEachIndexed { index, evento ->
                    val allowed = evento.resultado.equals("PERMITIDO", ignoreCase = true)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = evento.usuarioNombre ?: (evento.codigoSensor ?: "Desconocido"),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "${evento.tipoEvento} • ${formatFechaHora(evento.fechaHora)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = evento.resultado,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (allowed) GreenAccess else RedDenied
                        )
                    }
                    if (index < eventos.lastIndex) {
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusBanner(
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
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(24.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Cerrar aviso",
                    tint = contentColor,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

private fun formatFechaHora(raw: String): String {
    return raw.replace("T", " ").replace("Z", "").substringBefore(".")
}
