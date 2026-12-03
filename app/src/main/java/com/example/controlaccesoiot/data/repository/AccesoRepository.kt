package com.example.controlaccesoiot.data.repository

import com.example.controlaccesoiot.data.local.SessionManager
import com.example.controlaccesoiot.data.model.AccionBarreraRequest
import com.example.controlaccesoiot.data.model.AccionBarreraResponse
import com.example.controlaccesoiot.data.model.ActualizarDepartamentoRequest
import com.example.controlaccesoiot.data.model.ActualizarUsuarioRequest
import com.example.controlaccesoiot.data.model.ApiErrorResponse
import com.example.controlaccesoiot.data.model.CambiarEstadoSensorRequest
import com.example.controlaccesoiot.data.model.CrearDepartamentoRequest
import com.example.controlaccesoiot.data.model.CrearSensorRequest
import com.example.controlaccesoiot.data.model.CrearUsuarioRequest
import com.example.controlaccesoiot.data.model.Departamento
import com.example.controlaccesoiot.data.model.EstadoBarreraResponse
import com.example.controlaccesoiot.data.model.EventoAcceso
import com.example.controlaccesoiot.data.model.HealthResponse
import com.example.controlaccesoiot.data.model.LoginRequest
import com.example.controlaccesoiot.data.model.LoginResponse
import com.example.controlaccesoiot.data.model.Sensor
import com.example.controlaccesoiot.data.model.Usuario
import com.example.controlaccesoiot.data.remote.ApiService
import com.google.gson.Gson
import retrofit2.Response

class AccesoRepository(
    private val api: ApiService,
    private val sessionManager: SessionManager
) {
    private val gson = Gson()

    private fun resolveDeptId(explicitId: Int?): Int {
        return explicitId?.takeIf { it > 0 }
            ?: sessionManager.getDepartamentoId().takeIf { it > 0 }
            ?: 1
    }

    suspend fun checkHealth(): Result<HealthResponse> = safeCall { api.checkHealth() }

    suspend fun login(email: String, password: String): Result<LoginResponse> {
        val result = safeCall { api.login(LoginRequest(email, password)) }
        result.onSuccess { sessionManager.saveSession(it) }
        return result
    }

    suspend fun getDepartamentos(): Result<List<Departamento>> =
        safeCall { api.getDepartamentos() }

    suspend fun crearDepartamento(
        torre: String,
        numero: String,
        otrosDatos: String? = null
    ): Result<Departamento> =
        safeCall { api.crearDepartamento(CrearDepartamentoRequest(torre, numero, otrosDatos)) }

    suspend fun actualizarDepartamento(
        idDepartamento: Int,
        torre: String,
        numero: String,
        otrosDatos: String? = null
    ): Result<Departamento> =
        safeCall {
            api.actualizarDepartamento(
                idDepartamento,
                ActualizarDepartamentoRequest(torre, numero, otrosDatos)
            )
        }

    suspend fun getEstadoBarrera(idDepartamento: Int? = null): Result<EstadoBarreraResponse> =
        safeCall { api.getEstadoBarrera(resolveDeptId(idDepartamento)) }

    suspend fun ejecutarAccionBarrera(
        accion: String,
        idDepartamento: Int? = null
    ): Result<AccionBarreraResponse> =
        safeCall {
            api.ejecutarAccionBarrera(
                resolveDeptId(idDepartamento),
                AccionBarreraRequest(accion)
            )
        }

    suspend fun getEventos(
        limit: Int = 50,
        resultado: String? = null,
        idDepartamento: Int? = null
    ): Result<List<EventoAcceso>> =
        safeCall { api.getEventos(resolveDeptId(idDepartamento), limit, resultado) }

    suspend fun getSensores(idDepartamento: Int? = null): Result<List<Sensor>> =
        safeCall { api.getSensores(idDepartamento) }

    suspend fun crearSensor(
        codigoSensor: String,
        tipo: String,
        estado: String,
        idUsuario: Int?,
        idDepartamento: Int? = null
    ): Result<Sensor> =
        safeCall {
            api.crearSensor(
                CrearSensorRequest(codigoSensor, tipo, estado, idUsuario, idDepartamento)
            )
        }

    suspend fun cambiarEstadoSensor(idSensor: Int, estado: String): Result<Sensor> =
        safeCall { api.cambiarEstadoSensor(idSensor, CambiarEstadoSensorRequest(estado)) }

    suspend fun getUsuarios(idDepartamento: Int? = null): Result<List<Usuario>> =
        safeCall { api.getUsuarios(idDepartamento) }

    suspend fun crearUsuario(
        nombre: String,
        email: String,
        password: String,
        rol: String = "OPERADOR",
        estado: String = "ACTIVO",
        otrosDatos: String? = null,
        idDepartamento: Int? = null,
        torre: String? = null,
        numero: String? = null
    ): Result<Usuario> =
        safeCall {
            api.crearUsuario(
                CrearUsuarioRequest(
                    nombre = nombre,
                    email = email,
                    password = password,
                    rol = rol,
                    estado = estado,
                    otrosDatos = otrosDatos,
                    idDepartamento = idDepartamento,
                    torre = torre,
                    numero = numero
                )
            )
        }

    suspend fun actualizarUsuario(
        idUsuario: Int,
        nombre: String?,
        email: String?,
        password: String?,
        estado: String?,
        otrosDatos: String?,
        rol: String? = null,
        idDepartamento: Int? = null
    ): Result<Usuario> =
        safeCall {
            api.actualizarUsuario(
                idUsuario,
                ActualizarUsuarioRequest(
                    nombre = nombre,
                    email = email,
                    password = password,
                    estado = estado,
                    otrosDatos = otrosDatos,
                    rol = rol,
                    idDepartamento = idDepartamento
                )
            )
        }

    suspend fun eliminarUsuario(idUsuario: Int): Result<Unit> =
        safeCall { api.eliminarUsuario(idUsuario) }.map { }

    private suspend fun <T> safeCall(call: suspend () -> Response<T>): Result<T> {
        return try {
            val response = call()
            val body = response.body()
            if (response.isSuccessful && body != null) {
                Result.success(body)
            } else {
                val rawError = response.errorBody()?.string()
                val parsed = try {
                    gson.fromJson(rawError, ApiErrorResponse::class.java)?.error
                } catch (_: Exception) {
                    null
                }
                Result.failure(Exception(parsed ?: "Error HTTP ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(Exception(e.localizedMessage ?: "Error de conexión con el servidor"))
        }
    }
}
