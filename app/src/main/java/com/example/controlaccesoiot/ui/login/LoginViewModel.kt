package com.example.controlaccesoiot.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.controlaccesoiot.data.repository.AccesoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val serverStatus: String? = null,
    val isCheckingServer: Boolean = false,
    val isAuthenticated: Boolean = false
)

class LoginViewModel(
    private val repository: AccesoRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, errorMessage = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, errorMessage = null) }
    }

    fun checkServerConnection() {
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingServer = true, serverStatus = null) }
            val result = repository.checkHealth()
            result.fold(
                onSuccess = { health ->
                    val status = if (health.ok) {
                        "Servidor AWS conectado (BD: ${health.db ?: "ok"})"
                    } else {
                        "Servidor respondió con error"
                    }
                    _uiState.update { it.copy(isCheckingServer = false, serverStatus = status) }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isCheckingServer = false,
                            serverStatus = "Sin conexión al servidor: ${error.message}"
                        )
                    }
                }
            )
        }
    }

    fun login() {
        val email = _uiState.value.email.trim()
        val password = _uiState.value.password

        if (email.isBlank() || password.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Ingresa tu correo y contraseña") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = repository.login(email, password)
            result.fold(
                onSuccess = {
                    _uiState.update { it.copy(isLoading = false, isAuthenticated = true) }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "Error al iniciar sesión"
                        )
                    }
                }
            )
        }
    }

    fun consumeAuthEvent() {
        _uiState.update { it.copy(isAuthenticated = false) }
    }

    class Factory(private val repository: AccesoRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LoginViewModel(repository) as T
        }
    }
}
