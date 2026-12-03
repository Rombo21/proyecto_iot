package com.example.controlaccesoiot.ui.users

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.controlaccesoiot.data.model.Usuario
import com.example.controlaccesoiot.data.repository.AccesoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UsersUiState(
    val usuarios: List<Usuario> = emptyList(),
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val deletingUserId: Int? = null,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null
)

class UsersViewModel(
    private val repository: AccesoRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(UsersUiState())
    val uiState: StateFlow<UsersUiState> = _uiState.asStateFlow()

    fun loadUsers() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = repository.getUsuarios()
            result.fold(
                onSuccess = { lista ->
                    _uiState.update { it.copy(usuarios = lista, isLoading = false) }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.message ?: "Error al cargar usuarios"
                        )
                    }
                }
            )
        }
    }

    fun crearUsuario(
        nombre: String,
        email: String,
        password: String,
        estado: String,
        otrosDatos: String?,
        onSuccess: () -> Unit
    ) {
        if (nombre.isBlank() || email.isBlank() || password.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Nombre, email y contraseña son obligatorios") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null, feedbackMessage = null) }
            val result = repository.crearUsuario(
                nombre = nombre.trim(),
                email = email.trim(),
                password = password,
                rol = "OPERADOR",
                estado = estado,
                otrosDatos = otrosDatos?.trim()?.takeIf { it.isNotBlank() }
            )
            result.fold(
                onSuccess = { creado ->
                    _uiState.update { state ->
                        state.copy(
                            usuarios = state.usuarios + creado,
                            isSaving = false,
                            feedbackMessage = "Usuario ${creado.nombre} agregado como OPERADOR"
                        )
                    }
                    onSuccess()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = err.message ?: "No se pudo crear el usuario"
                        )
                    }
                }
            )
        }
    }

    fun actualizarUsuario(
        idUsuario: Int,
        nombre: String,
        email: String,
        password: String?,
        estado: String,
        otrosDatos: String?,
        onSuccess: () -> Unit
    ) {
        if (nombre.isBlank() || email.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Nombre y email son obligatorios") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null, feedbackMessage = null) }
            val result = repository.actualizarUsuario(
                idUsuario = idUsuario,
                nombre = nombre.trim(),
                email = email.trim(),
                password = password?.takeIf { it.isNotBlank() },
                estado = estado,
                otrosDatos = otrosDatos?.trim()
            )
            result.fold(
                onSuccess = { actualizado ->
                    _uiState.update { state ->
                        state.copy(
                            usuarios = state.usuarios.map {
                                if (it.idUsuario == actualizado.idUsuario) actualizado else it
                            },
                            isSaving = false,
                            feedbackMessage = "Usuario ${actualizado.nombre} actualizado"
                        )
                    }
                    onSuccess()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = err.message ?: "No se pudo actualizar el usuario"
                        )
                    }
                }
            )
        }
    }

    fun eliminarUsuario(usuario: Usuario, onDeleted: () -> Unit) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    deletingUserId = usuario.idUsuario,
                    errorMessage = null,
                    feedbackMessage = null
                )
            }
            val result = repository.eliminarUsuario(usuario.idUsuario)
            result.fold(
                onSuccess = {
                    _uiState.update { state ->
                        state.copy(
                            usuarios = state.usuarios.filterNot { it.idUsuario == usuario.idUsuario },
                            deletingUserId = null,
                            feedbackMessage = "Usuario ${usuario.nombre} eliminado"
                        )
                    }
                    onDeleted()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            deletingUserId = null,
                            errorMessage = err.message ?: "No se pudo eliminar el usuario"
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
            return UsersViewModel(repository) as T
        }
    }
}
