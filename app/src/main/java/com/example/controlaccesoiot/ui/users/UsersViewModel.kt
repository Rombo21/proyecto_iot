package com.example.controlaccesoiot.ui.users

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.controlaccesoiot.data.model.Departamento
import com.example.controlaccesoiot.data.model.Usuario
import com.example.controlaccesoiot.data.repository.AccesoRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UsersUiState(
    val usuarios: List<Usuario> = emptyList(),
    val departamentos: List<Departamento> = emptyList(),
    val filtroDeptoId: Int? = null,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val deletingUserId: Int? = null,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null
) {
    val usuariosFiltrados: List<Usuario>
        get() = if (filtroDeptoId == null) {
            usuarios
        } else {
            usuarios.filter { it.idDepartamento == filtroDeptoId }
        }
}

class UsersViewModel(
    private val repository: AccesoRepository,
    val isSuperAdmin: Boolean
) : ViewModel() {

    private val _uiState = MutableStateFlow(UsersUiState())
    val uiState: StateFlow<UsersUiState> = _uiState.asStateFlow()

    fun loadUsers() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            coroutineScope {
                val usersDeferred = async { repository.getUsuarios() }
                val deptsDeferred = async {
                    if (isSuperAdmin) repository.getDepartamentos() else Result.success(emptyList())
                }

                val usersRes = usersDeferred.await()
                val deptsRes = deptsDeferred.await()

                usersRes.fold(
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

                deptsRes.onSuccess { deptos ->
                    _uiState.update { it.copy(departamentos = deptos) }
                }
            }
        }
    }

    fun setFiltroDepto(idDepartamento: Int?) {
        _uiState.update { it.copy(filtroDeptoId = idDepartamento) }
    }

    fun crearUsuario(
        nombre: String,
        email: String,
        password: String,
        rol: String,
        estado: String,
        otrosDatos: String?,
        idDepartamento: Int?,
        torre: String?,
        numero: String?,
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
                rol = if (isSuperAdmin) rol else "OPERADOR",
                estado = estado,
                otrosDatos = otrosDatos?.trim()?.takeIf { it.isNotBlank() },
                idDepartamento = if (isSuperAdmin) idDepartamento else null,
                torre = if (isSuperAdmin) torre?.trim()?.takeIf { it.isNotBlank() } else null,
                numero = if (isSuperAdmin) numero?.trim()?.takeIf { it.isNotBlank() } else null
            )
            result.fold(
                onSuccess = { creado ->
                    _uiState.update { state ->
                        state.copy(
                            usuarios = state.usuarios + creado,
                            isSaving = false,
                            feedbackMessage = "Usuario ${creado.nombre} creado (${creado.rol})"
                        )
                    }
                    if (isSuperAdmin) {
                        repository.getDepartamentos().onSuccess { deptos ->
                            _uiState.update { it.copy(departamentos = deptos) }
                        }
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
        rol: String?,
        idDepartamento: Int?,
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
                otrosDatos = otrosDatos?.trim(),
                rol = if (isSuperAdmin) rol else null,
                idDepartamento = if (isSuperAdmin) idDepartamento else null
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

    class Factory(
        private val repository: AccesoRepository,
        private val isSuperAdmin: Boolean
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return UsersViewModel(repository, isSuperAdmin) as T
        }
    }
}
