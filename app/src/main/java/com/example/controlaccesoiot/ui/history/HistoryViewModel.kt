package com.example.controlaccesoiot.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.controlaccesoiot.data.model.Departamento
import com.example.controlaccesoiot.data.model.EventoAcceso
import com.example.controlaccesoiot.data.repository.AccesoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HistoryUiState(
    val departamentos: List<Departamento> = emptyList(),
    val selectedDepartamentoId: Int? = null,
    val eventos: List<EventoAcceso> = emptyList(),
    val filtroResultado: String = "TODOS", // "TODOS", "PERMITIDO", "DENEGADO"
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null
)

class HistoryViewModel(
    private val repository: AccesoRepository,
    val isSuperAdmin: Boolean
) : ViewModel() {

    private val _uiState = MutableStateFlow(HistoryUiState())
    val uiState: StateFlow<HistoryUiState> = _uiState.asStateFlow()

    fun loadEventos(isPullRefresh: Boolean = false) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = !isPullRefresh && it.eventos.isEmpty(),
                    isRefreshing = isPullRefresh,
                    errorMessage = null
                )
            }

            if (isSuperAdmin && (_uiState.value.departamentos.isEmpty() || isPullRefresh)) {
                repository.getDepartamentos().onSuccess { deptos ->
                    _uiState.update { state ->
                        val nextId = state.selectedDepartamentoId
                            ?.takeIf { id -> deptos.any { it.idDepartamento == id } }
                            ?: deptos.firstOrNull()?.idDepartamento
                        state.copy(departamentos = deptos, selectedDepartamentoId = nextId)
                    }
                }
            }

            val deptId = if (isSuperAdmin) _uiState.value.selectedDepartamentoId else null
            if (isSuperAdmin && deptId == null) {
                _uiState.update { it.copy(isLoading = false, isRefreshing = false) }
                return@launch
            }

            val filtro = _uiState.value.filtroResultado
            val queryParam = if (filtro == "TODOS") null else filtro
            val result = repository.getEventos(
                limit = 100,
                resultado = queryParam,
                idDepartamento = deptId
            )

            result.fold(
                onSuccess = { lista ->
                    _uiState.update {
                        it.copy(
                            eventos = lista,
                            isLoading = false,
                            isRefreshing = false
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            errorMessage = err.message ?: "Error al cargar el historial"
                        )
                    }
                }
            )
        }
    }

    fun selectDepartamento(idDepartamento: Int) {
        if (_uiState.value.selectedDepartamentoId == idDepartamento) return
        _uiState.update { it.copy(selectedDepartamentoId = idDepartamento, eventos = emptyList()) }
        loadEventos(isPullRefresh = false)
    }

    fun setFiltro(filtro: String) {
        if (_uiState.value.filtroResultado == filtro) return
        _uiState.update { it.copy(filtroResultado = filtro) }
        loadEventos(isPullRefresh = false)
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    class Factory(
        private val repository: AccesoRepository,
        private val isSuperAdmin: Boolean
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HistoryViewModel(repository, isSuperAdmin) as T
        }
    }
}
