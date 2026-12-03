package com.example.controlaccesoiot.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.controlaccesoiot.data.model.EventoAcceso
import com.example.controlaccesoiot.data.repository.AccesoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HistoryUiState(
    val eventos: List<EventoAcceso> = emptyList(),
    val filtroResultado: String = "TODOS", // "TODOS", "PERMITIDO", "DENEGADO"
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null
)

class HistoryViewModel(
    private val repository: AccesoRepository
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

            val filtro = _uiState.value.filtroResultado
            val queryParam = if (filtro == "TODOS") null else filtro
            val result = repository.getEventos(limit = 100, resultado = queryParam)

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

    fun setFiltro(filtro: String) {
        if (_uiState.value.filtroResultado == filtro) return
        _uiState.update { it.copy(filtroResultado = filtro) }
        loadEventos(isPullRefresh = false)
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    class Factory(private val repository: AccesoRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HistoryViewModel(repository) as T
        }
    }
}
