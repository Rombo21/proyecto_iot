package com.example.controlaccesoiot.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.controlaccesoiot.data.model.EventoAcceso
import com.example.controlaccesoiot.ui.components.DepartamentoSelector
import com.example.controlaccesoiot.ui.components.StatusBadge
import com.example.controlaccesoiot.ui.components.StatusMessageBanner
import com.example.controlaccesoiot.ui.theme.AppTheme
import com.example.controlaccesoiot.util.DateFormatter
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    userName: String,
    userRole: String
) {
    val uiState by viewModel.uiState.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current
    val statusColors = AppTheme.statusColors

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
        if (viewModel.isSuperAdmin && uiState.departamentos.isNotEmpty()) {
            DepartamentoSelector(
                departamentos = uiState.departamentos,
                selectedId = uiState.selectedDepartamentoId,
                onSelect = { viewModel.selectDepartamento(it.idDepartamento) },
                labelPrefix = "Monitoreando"
            )
        }

        if (uiState.feedbackMessage != null) {
            StatusMessageBanner(
                text = uiState.feedbackMessage!!,
                containerColor = statusColors.successContainer,
                contentColor = statusColors.onSuccessContainer,
                onDismiss = viewModel::clearFeedback
            )
        }

        if (uiState.errorMessage != null) {
            StatusMessageBanner(
                text = uiState.errorMessage!!,
                containerColor = statusColors.dangerContainer,
                contentColor = statusColors.onDangerContainer,
                onDismiss = viewModel::clearFeedback
            )
        }

        BarreraControlCard(
            uiState = uiState,
            userName = userName,
            userRole = userRole,
            onRefresh = viewModel::manualRefresh,
            onOpenBarrier = { viewModel.enviarAccionBarrera("ABRIR") },
            onCloseBarrier = { viewModel.enviarAccionBarrera("CERRAR") }
        )

        RealTimeAccessCard(
            ultimoEvento = uiState.ultimoEvento,
            isSendingAction = uiState.isSendingAction,
            accionEnCurso = uiState.accionEnCurso,
            onAllowAccess = { viewModel.enviarAccionBarrera("PERMITIR") },
            onDenyAccess = { viewModel.enviarAccionBarrera("DENEGAR") }
        )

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
    val statusColors = AppTheme.statusColors
    val isOpen = uiState.estadoBarrera.equals("ABIERTA", ignoreCase = true)
    val badgeBg = if (isOpen) statusColors.successContainer else MaterialTheme.colorScheme.surfaceVariant
    val badgeFg = if (isOpen) statusColors.onSuccessContainer else MaterialTheme.colorScheme.onSurfaceVariant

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
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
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
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            ResponsiveDualButtons(
                leftText = "Abrir barrera",
                leftIcon = Icons.Default.LockOpen,
                leftLoading = uiState.isSendingAction && uiState.accionEnCurso == "ABRIR",
                leftContainerColor = statusColors.successSolid,
                leftContentColor = statusColors.onSuccessSolid,
                onLeftClick = onOpenBarrier,
                rightText = "Cerrar barrera",
                rightIcon = Icons.Default.Lock,
                rightLoading = uiState.isSendingAction && uiState.accionEnCurso == "CERRAR",
                rightOutlined = true,
                rightContainerColor = Color.Transparent,
                rightContentColor = MaterialTheme.colorScheme.onSurface,
                enabled = !uiState.isSendingAction,
                onRightClick = onCloseBarrier
            )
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
    val statusColors = AppTheme.statusColors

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
                        .background(statusColors.successSolid)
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
                val statusBg = if (isAllowed) statusColors.successContainer else statusColors.dangerContainer
                val statusFg = if (isAllowed) statusColors.onSuccessContainer else statusColors.onDangerContainer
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
                            color = statusFg
                        )

                        val origenText = if (!ultimoEvento.codigoSensor.isNullOrBlank()) {
                            "${ultimoEvento.sensorTipo ?: "RFID"} • UID: ${ultimoEvento.codigoSensor}"
                        } else {
                            "App Móvil (Llavero digital)"
                        }
                        Text(
                            text = "Dispositivo: $origenText",
                            style = MaterialTheme.typography.bodySmall,
                            color = statusFg.copy(alpha = 0.9f)
                        )
                        Text(
                            text = "Evento: ${ultimoEvento.tipoEvento} • ${DateFormatter.formatFechaHora(ultimoEvento.fechaHora)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = statusFg.copy(alpha = 0.85f)
                        )
                        if (!ultimoEvento.detalle.isNullOrBlank()) {
                            Text(
                                text = ultimoEvento.detalle,
                                style = MaterialTheme.typography.bodySmall,
                                color = statusFg.copy(alpha = 0.85f)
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

            ResponsiveDualButtons(
                leftText = "Permitir Acceso",
                leftIcon = Icons.Default.CheckCircle,
                leftLoading = isSendingAction && accionEnCurso == "PERMITIR",
                leftContainerColor = statusColors.successSolid,
                leftContentColor = statusColors.onSuccessSolid,
                onLeftClick = onAllowAccess,
                rightText = "Denegar Acceso",
                rightIcon = Icons.Default.Block,
                rightLoading = isSendingAction && accionEnCurso == "DENEGAR",
                rightOutlined = false,
                rightContainerColor = statusColors.dangerSolid,
                rightContentColor = statusColors.onDangerSolid,
                enabled = !isSendingAction,
                onRightClick = onDenyAccess
            )
        }
    }
}

@Composable
private fun ResponsiveDualButtons(
    leftText: String,
    leftIcon: ImageVector,
    leftLoading: Boolean,
    leftContainerColor: Color,
    leftContentColor: Color,
    onLeftClick: () -> Unit,
    rightText: String,
    rightIcon: ImageVector,
    rightLoading: Boolean,
    rightOutlined: Boolean,
    rightContainerColor: Color,
    rightContentColor: Color,
    enabled: Boolean,
    onRightClick: () -> Unit
) {
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val stackVertically = maxWidth < 330.dp || fontScale > 1.15f
        val compactPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)

        if (stackVertically) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ActionButtonContent(
                    text = leftText,
                    icon = leftIcon,
                    loading = leftLoading,
                    outlined = false,
                    containerColor = leftContainerColor,
                    contentColor = leftContentColor,
                    enabled = enabled,
                    contentPadding = compactPadding,
                    onClick = onLeftClick,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                )
                ActionButtonContent(
                    text = rightText,
                    icon = rightIcon,
                    loading = rightLoading,
                    outlined = rightOutlined,
                    containerColor = rightContainerColor,
                    contentColor = rightContentColor,
                    enabled = enabled,
                    contentPadding = compactPadding,
                    onClick = onRightClick,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ActionButtonContent(
                    text = leftText,
                    icon = leftIcon,
                    loading = leftLoading,
                    outlined = false,
                    containerColor = leftContainerColor,
                    contentColor = leftContentColor,
                    enabled = enabled,
                    contentPadding = compactPadding,
                    onClick = onLeftClick,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                )
                ActionButtonContent(
                    text = rightText,
                    icon = rightIcon,
                    loading = rightLoading,
                    outlined = rightOutlined,
                    containerColor = rightContainerColor,
                    contentColor = rightContentColor,
                    enabled = enabled,
                    contentPadding = compactPadding,
                    onClick = onRightClick,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                )
            }
        }
    }
}

@Composable
private fun ActionButtonContent(
    text: String,
    icon: ImageVector,
    loading: Boolean,
    outlined: Boolean,
    containerColor: Color,
    contentColor: Color,
    enabled: Boolean,
    contentPadding: PaddingValues,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (outlined) {
        OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            contentPadding = contentPadding,
            modifier = modifier
        ) {
            if (loading) {
                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
            } else {
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    } else {
        Button(
            onClick = onClick,
            enabled = enabled,
            contentPadding = contentPadding,
            colors = ButtonDefaults.buttonColors(
                containerColor = containerColor,
                contentColor = contentColor,
                disabledContainerColor = containerColor.copy(alpha = 0.5f),
                disabledContentColor = contentColor.copy(alpha = 0.8f)
            ),
            modifier = modifier
        ) {
            if (loading) {
                CircularProgressIndicator(
                    color = contentColor,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
            } else {
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun RecentEventsSummaryCard(eventos: List<EventoAcceso>) {
    val statusColors = AppTheme.statusColors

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
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp)
                        ) {
                            Text(
                                text = evento.usuarioNombre ?: (evento.codigoSensor ?: "Desconocido"),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${evento.tipoEvento} • ${DateFormatter.formatFechaHora(evento.fechaHora)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        StatusBadge(
                            text = evento.resultado,
                            containerColor = if (allowed) statusColors.successContainer else statusColors.dangerContainer,
                            contentColor = if (allowed) statusColors.onSuccessContainer else statusColors.onDangerContainer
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
