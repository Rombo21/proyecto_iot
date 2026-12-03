package com.example.controlaccesoiot.ui.sensors

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.controlaccesoiot.data.model.Departamento
import com.example.controlaccesoiot.data.model.Sensor
import com.example.controlaccesoiot.data.model.Usuario
import com.example.controlaccesoiot.data.repository.AccesoRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SensorsUiState(
    val sensores: List<Sensor> = emptyList(),
    val usuarios: List<Usuario> = emptyList(),
    val departamentos: List<Departamento> = emptyList(),
    val filtroEstado: String = "TODOS",
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val updatingSensorId: Int? = null,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null
) {
    val sensoresFiltrados: List<Sensor>
        get() = if (filtroEstado == "TODOS") {
            sensores
        } else {
            sensores.filter { it.estado.equals(filtroEstado, ignoreCase = true) }
        }
}

class SensorsViewModel(
    private val repository: AccesoRepository,
    val isSuperAdmin: Boolean
) : ViewModel() {

    private val _uiState = MutableStateFlow(SensorsUiState())
    val uiState: StateFlow<SensorsUiState> = _uiState.asStateFlow()

    fun loadData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            coroutineScope {
                val sensoresDeferred = async { repository.getSensores() }
                val usuariosDeferred = async { repository.getUsuarios() }
                val deptosDeferred = async {
                    if (isSuperAdmin) repository.getDepartamentos() else Result.success(emptyList())
                }

                val sensoresRes = sensoresDeferred.await()
                val usuariosRes = usuariosDeferred.await()
                val deptosRes = deptosDeferred.await()

                sensoresRes.fold(
                    onSuccess = { lista ->
                        _uiState.update {
                            it.copy(
                                sensores = lista,
                                isLoading = false
                            )
                        }
                    },
                    onFailure = { err ->
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = err.message ?: "Error al cargar sensores"
                            )
                        }
                    }
                )

                usuariosRes.onSuccess { users ->
                    _uiState.update { it.copy(usuarios = users) }
                }
                deptosRes.onSuccess { deptos ->
                    _uiState.update { it.copy(departamentos = deptos) }
                }
            }
        }
    }

    fun setFiltroEstado(estado: String) {
        _uiState.update { it.copy(filtroEstado = estado) }
    }

    fun crearSensor(
        codigoSensor: String,
        tipo: String,
        estado: String,
        idUsuario: Int?,
        idDepartamento: Int?,
        onCreated: () -> Unit
    ) {
        val codigoNorm = codigoSensor.trim().uppercase()
        if (codigoNorm.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Ingresa el código UID/MAC del sensor") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null, feedbackMessage = null) }
            val result = repository.crearSensor(
                codigoSensor = codigoNorm,
                tipo = tipo,
                estado = estado,
                idUsuario = idUsuario,
                idDepartamento = if (isSuperAdmin) idDepartamento else null
            )
            result.fold(
                onSuccess = { nuevo ->
                    _uiState.update { state ->
                        state.copy(
                            sensores = listOf(nuevo) + state.sensores,
                            isSaving = false,
                            feedbackMessage = "Sensor ${nuevo.codigoSensor} registrado (${nuevo.estado})"
                        )
                    }
                    onCreated()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = err.message ?: "No se pudo registrar el sensor"
                        )
                    }
                }
            )
        }
    }

    fun cambiarEstadoSensor(sensor: Sensor, nuevoEstado: String) {
        if (sensor.estado.equals(nuevoEstado, ignoreCase = true)) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    updatingSensorId = sensor.idSensor,
                    errorMessage = null,
                    feedbackMessage = null
                )
            }
            val result = repository.cambiarEstadoSensor(sensor.idSensor, nuevoEstado)
            result.fold(
                onSuccess = { actualizado ->
                    _uiState.update { state ->
                        state.copy(
                            sensores = state.sensores.map {
                                if (it.idSensor == actualizado.idSensor) actualizado else it
                            },
                            updatingSensorId = null,
                            feedbackMessage = "Sensor ${actualizado.codigoSensor} ahora está ${actualizado.estado}"
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            updatingSensorId = null,
                            errorMessage = err.message ?: "No se pudo actualizar el estado"
                        )
                    }
                }
            )
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(feedbackMessage = null, errorMessage = null) }
    }

    class Factory(
        private val repository: AccesoRepository,
        private val isSuperAdmin: Boolean
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SensorsViewModel(repository, isSuperAdmin) as T
        }
    }
}
