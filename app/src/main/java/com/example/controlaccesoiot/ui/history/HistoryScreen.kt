package com.example.controlaccesoiot.ui.history

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.controlaccesoiot.data.model.EventoAcceso
import com.example.controlaccesoiot.ui.components.DepartamentoSelector
import com.example.controlaccesoiot.ui.components.StatusBadge
import com.example.controlaccesoiot.ui.components.StatusMessageBanner
import com.example.controlaccesoiot.ui.theme.AppTheme
import com.example.controlaccesoiot.util.DateFormatter

private val FILTROS_HISTORIAL = listOf("TODOS", "PERMITIDO", "DENEGADO")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel
) {
    val uiState by viewModel.uiState.collectAsState()
    val statusColors = AppTheme.statusColors

    LaunchedEffect(Unit) {
        viewModel.loadEventos(isPullRefresh = false)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Historial de Accesos",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${uiState.eventos.size} eventos mostrados",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = { viewModel.loadEventos(isPullRefresh = true) },
                enabled = !uiState.isLoading && !uiState.isRefreshing
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "Actualizar historial")
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (viewModel.isSuperAdmin && uiState.departamentos.isNotEmpty()) {
            DepartamentoSelector(
                departamentos = uiState.departamentos,
                selectedId = uiState.selectedDepartamentoId,
                onSelect = { viewModel.selectDepartamento(it.idDepartamento) }
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FILTROS_HISTORIAL.forEach { filtro ->
                FilterChip(
                    selected = uiState.filtroResultado == filtro,
                    onClick = { viewModel.setFiltro(filtro) },
                    label = {
                        Text(if (filtro == "TODOS") "Todos" else filtro)
                    }
                )
            }
        }

        if (uiState.errorMessage != null) {
            Spacer(modifier = Modifier.height(8.dp))
            StatusMessageBanner(
                text = uiState.errorMessage!!,
                containerColor = statusColors.dangerContainer,
                contentColor = statusColors.onDangerContainer,
                onDismiss = viewModel::clearError
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = { viewModel.loadEventos(isPullRefresh = true) },
            modifier = Modifier.fillMaxSize()
        ) {
            when {
                uiState.isLoading && uiState.eventos.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                uiState.eventos.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "No hay eventos registrados para este filtro.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(uiState.eventos, key = { it.idEvento }) { evento ->
                            EventoCard(evento = evento)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EventoCard(evento: EventoAcceso) {
    val statusColors = AppTheme.statusColors
    val allowed = evento.resultado.equals("PERMITIDO", ignoreCase = true)
    val badgeBg = if (allowed) statusColors.successContainer else statusColors.dangerContainer
    val badgeFg = if (allowed) statusColors.onSuccessContainer else statusColors.onDangerContainer

    val dispositivo = if (!evento.codigoSensor.isNullOrBlank()) {
        "${evento.sensorTipo ?: "RFID"} • UID: ${evento.codigoSensor}"
    } else {
        "App - Llavero digital"
    }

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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                ) {
                    Icon(
                        imageVector = if (allowed) Icons.Default.CheckCircle else Icons.Default.Cancel,
                        contentDescription = null,
                        tint = badgeFg
                    )
                    Text(
                        text = evento.usuarioNombre ?: "Visitante / No identificado",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                StatusBadge(
                    text = evento.resultado,
                    containerColor = badgeBg,
                    contentColor = badgeFg
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Dispositivo: $dispositivo",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${evento.tipoEvento} • ${DateFormatter.formatFechaHora(evento.fechaHora)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!evento.detalle.isNullOrBlank()) {
                Text(
                    text = evento.detalle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
