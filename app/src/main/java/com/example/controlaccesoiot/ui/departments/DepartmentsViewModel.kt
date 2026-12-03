package com.example.controlaccesoiot.ui.departments

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.controlaccesoiot.data.model.Departamento
import com.example.controlaccesoiot.data.repository.AccesoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DepartmentsUiState(
    val departamentos: List<Departamento> = emptyList(),
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null
)

class DepartmentsViewModel(
    private val repository: AccesoRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DepartmentsUiState())
    val uiState: StateFlow<DepartmentsUiState> = _uiState.asStateFlow()

    fun loadDepartamentos() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = repository.getDepartamentos()
            result.fold(
                onSuccess = { lista ->
                    _uiState.update { it.copy(departamentos = lista, isLoading = false) }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.message ?: "Error al cargar departamentos"
                        )
                    }
                }
            )
        }
    }

    fun crearDepartamento(
        torre: String,
        numero: String,
        otrosDatos: String?,
        onSuccess: () -> Unit
    ) {
        if (torre.isBlank() || numero.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Torre y número son obligatorios") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null, feedbackMessage = null) }
            val result = repository.crearDepartamento(
                torre = torre.trim(),
                numero = numero.trim(),
                otrosDatos = otrosDatos?.trim()?.takeIf { it.isNotBlank() }
            )
            result.fold(
                onSuccess = { creado ->
                    _uiState.update { state ->
                        state.copy(
                            departamentos = state.departamentos + creado,
                            isSaving = false,
                            feedbackMessage = "Creado ${creado.torre} - Depto ${creado.numero}"
                        )
                    }
                    onSuccess()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = err.message ?: "No se pudo crear el departamento"
                        )
                    }
                }
            )
        }
    }

    fun actualizarDepartamento(
        idDepartamento: Int,
        torre: String,
        numero: String,
        otrosDatos: String?,
        onSuccess: () -> Unit
    ) {
        if (torre.isBlank() || numero.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Torre y número son obligatorios") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null, feedbackMessage = null) }
            val result = repository.actualizarDepartamento(
                idDepartamento = idDepartamento,
                torre = torre.trim(),
                numero = numero.trim(),
                otrosDatos = otrosDatos?.trim()?.takeIf { it.isNotBlank() }
            )
            result.fold(
                onSuccess = { actualizado ->
                    _uiState.update { state ->
                        state.copy(
                            departamentos = state.departamentos.map {
                                if (it.idDepartamento == actualizado.idDepartamento) actualizado else it
                            },
                            isSaving = false,
                            feedbackMessage = "Actualizado ${actualizado.torre} - Depto ${actualizado.numero}"
                        )
                    }
                    onSuccess()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = err.message ?: "No se pudo actualizar el departamento"
                        )
                    }
                }
            )
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(feedbackMessage = null, errorMessage = null) }
    }

    class Factory(private val repository: AccesoRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DepartmentsViewModel(repository) as T
        }
    }
}
