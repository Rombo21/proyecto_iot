package com.example.controlaccesoiot.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.controlaccesoiot.data.model.EventoAcceso
import com.example.controlaccesoiot.data.repository.AccesoRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val estadoBarrera: String = "DESCONOCIDO",
    val comandoPendiente: String? = null,
    val actualizadoEn: String? = null,
    val ultimoEvento: EventoAcceso? = null,
    val eventosRecientes: List<EventoAcceso> = emptyList(),
    val isLoadingInitial: Boolean = true,
    val isSendingAction: Boolean = false,
    val accionEnCurso: String? = null,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null
)

class HomeViewModel(
    private val repository: AccesoRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    /**
     * Refresca estado de barrera y últimos eventos en paralelo.
     */
    suspend fun refreshDashboard(silent: Boolean = false) {
        if (!silent) {
            _uiState.update { it.copy(errorMessage = null) }
        }

        coroutineScope {
            val barreraDeferred = async { repository.getEstadoBarrera() }
            val eventosDeferred = async { repository.getEventos(limit = 5) }

            val barreraResult = barreraDeferred.await()
            val eventosResult = eventosDeferred.await()

            barreraResult.onSuccess { barrera ->
                _uiState.update {
                    it.copy(
                        estadoBarrera = barrera.estadoActual,
                        comandoPendiente = barrera.comandoPendiente,
                        actualizadoEn = barrera.actualizadoEn,
                        isLoadingInitial = false,
                        errorMessage = null
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoadingInitial = false,
                        errorMessage = if (!silent || it.estadoBarrera == "DESCONOCIDO") {
                            err.message ?: "Error al consultar estado de barrera"
                        } else {
                            it.errorMessage
                        }
                    )
                }
            }

            eventosResult.onSuccess { eventos ->
                _uiState.update {
                    it.copy(
                        ultimoEvento = eventos.firstOrNull(),
                        eventosRecientes = eventos,
                        isLoadingInitial = false
                    )
                }
            }.onFailure { err ->
                if (!silent) {
                    _uiState.update {
                        it.copy(
                            isLoadingInitial = false,
                            errorMessage = err.message ?: "Error al consultar eventos"
                        )
                    }
                }
            }
        }
    }

    fun manualRefresh() {
        viewModelScope.launch {
            refreshDashboard(silent = false)
        }
    }

    fun enviarAccionBarrera(accion: String) {
        if (_uiState.value.isSendingAction) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSendingAction = true,
                    accionEnCurso = accion,
                    feedbackMessage = null,
                    errorMessage = null
                )
            }

            val result = repository.ejecutarAccionBarrera(accion)
            result.fold(
                onSuccess = { res ->
                    val mensaje = when (accion) {
                        "ABRIR" -> "Orden enviada: Abrir barrera"
                        "CERRAR" -> "Orden enviada: Cerrar barrera"
                        "PERMITIR" -> "Acceso permitido: aro LED verde y barrera abierta"
                        "DENEGAR" -> "Acceso denegado: aro LED rojo y barrera cerrada"
                        else -> "Acción ejecutada ($accion)"
                    }
                    _uiState.update {
                        it.copy(
                            estadoBarrera = res.estadoActual,
                            comandoPendiente = res.comandoEnviado,
                            isSendingAction = false,
                            accionEnCurso = null,
                            feedbackMessage = mensaje
                        )
                    }
                    refreshDashboard(silent = true)
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isSendingAction = false,
                            accionEnCurso = null,
                            errorMessage = err.message ?: "No se pudo enviar la acción"
                        )
                    }
                }
            )
        }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(feedbackMessage = null, errorMessage = null) }
    }

    class Factory(private val repository: AccesoRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(repository) as T
        }
    }
}
