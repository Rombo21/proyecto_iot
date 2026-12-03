package com.example.controlaccesoiot.data.model

import com.google.gson.annotations.SerializedName

data class HealthResponse(
    @SerializedName("ok") val ok: Boolean,
    @SerializedName("service") val service: String? = null,
    @SerializedName("db") val db: String? = null
)

data class LoginRequest(
    @SerializedName("email") val email: String,
    @SerializedName("password") val password: String
)

data class LoginResponse(
    @SerializedName("token") val token: String,
    @SerializedName("usuario") val usuario: Usuario
)

data class CrearDepartamentoRequest(
    @SerializedName("torre") val torre: String,
    @SerializedName("numero") val numero: String,
    @SerializedName("otros_datos") val otrosDatos: String? = null
)

data class ActualizarDepartamentoRequest(
    @SerializedName("torre") val torre: String,
    @SerializedName("numero") val numero: String,
    @SerializedName("otros_datos") val otrosDatos: String? = null
)

data class EstadoBarreraResponse(
    @SerializedName("id_departamento") val idDepartamento: Int,
    @SerializedName("estado_actual") val estadoActual: String, // "ABIERTA" o "CERRADA"
    @SerializedName("comando_pendiente") val comandoPendiente: String? = null,
    @SerializedName("actualizado_en") val actualizadoEn: String? = null
)

data class AccionBarreraRequest(
    @SerializedName("accion") val accion: String // "ABRIR", "CERRAR", "PERMITIR", "DENEGAR"
)

data class AccionBarreraResponse(
    @SerializedName("ok") val ok: Boolean,
    @SerializedName("id_evento") val idEvento: Int,
    @SerializedName("estado_actual") val estadoActual: String,
    @SerializedName("comando_enviado") val comandoEnviado: String,
    @SerializedName("resultado") val resultado: String
)

data class CrearSensorRequest(
    @SerializedName("codigo_sensor") val codigoSensor: String,
    @SerializedName("tipo") val tipo: String,
    @SerializedName("estado") val estado: String,
    @SerializedName("id_usuario") val idUsuario: Int? = null,
    @SerializedName("id_departamento") val idDepartamento: Int? = null
)

data class CambiarEstadoSensorRequest(
    @SerializedName("estado") val estado: String
)

data class CrearUsuarioRequest(
    @SerializedName("nombre") val nombre: String,
    @SerializedName("email") val email: String,
    @SerializedName("password") val password: String,
    @SerializedName("rol") val rol: String = "OPERADOR",
    @SerializedName("estado") val estado: String = "ACTIVO",
    @SerializedName("otros_datos") val otrosDatos: String? = null,
    @SerializedName("id_departamento") val idDepartamento: Int? = null,
    @SerializedName("torre") val torre: String? = null,
    @SerializedName("numero") val numero: String? = null
)

data class ActualizarUsuarioRequest(
    @SerializedName("nombre") val nombre: String? = null,
    @SerializedName("email") val email: String? = null,
    @SerializedName("password") val password: String? = null,
    @SerializedName("estado") val estado: String? = null,
    @SerializedName("otros_datos") val otrosDatos: String? = null,
    @SerializedName("rol") val rol: String? = null,
    @SerializedName("id_departamento") val idDepartamento: Int? = null
)

data class DeleteResponse(
    @SerializedName("ok") val ok: Boolean,
    @SerializedName("id_usuario") val idUsuario: Int
)

data class ApiErrorResponse(
    @SerializedName("error") val error: String? = null
)
