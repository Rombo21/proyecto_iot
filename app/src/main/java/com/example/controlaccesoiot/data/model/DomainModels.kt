package com.example.controlaccesoiot.data.model

import com.google.gson.annotations.SerializedName

data class Departamento(
    @SerializedName("id_departamento") val idDepartamento: Int,
    @SerializedName("numero") val numero: String,
    @SerializedName("torre") val torre: String,
    @SerializedName("otros_datos") val otrosDatos: String? = null,
    @SerializedName("admin_nombre") val adminNombre: String? = null,
    @SerializedName("total_usuarios") val totalUsuarios: Int = 0
)

data class Usuario(
    @SerializedName("id_usuario") val idUsuario: Int,
    @SerializedName("id_departamento") val idDepartamento: Int? = null,
    @SerializedName("nombre") val nombre: String,
    @SerializedName("email") val email: String,
    @SerializedName("rol") val rol: String, // "SUPER_ADMIN", "ADMIN" o "OPERADOR"
    @SerializedName("estado") val estado: String, // "ACTIVO", "INACTIVO", "BLOQUEADO"
    @SerializedName("otros_datos") val otrosDatos: String? = null,
    @SerializedName("depto_numero") val deptoNumero: String? = null,
    @SerializedName("depto_torre") val deptoTorre: String? = null,
    @SerializedName("departamento") val departamento: Departamento? = null
)

data class Sensor(
    @SerializedName("id_sensor") val idSensor: Int,
    @SerializedName("codigo_sensor") val codigoSensor: String,
    @SerializedName("estado") val estado: String, // "ACTIVO", "INACTIVO", "PERDIDO", "BLOQUEADO"
    @SerializedName("id_departamento") val idDepartamento: Int,
    @SerializedName("id_usuario") val idUsuario: Int? = null,
    @SerializedName("usuario_nombre") val usuarioNombre: String? = null,
    @SerializedName("depto_numero") val deptoNumero: String? = null,
    @SerializedName("depto_torre") val deptoTorre: String? = null,
    @SerializedName("tipo") val tipo: String, // "LLAVERO" o "TARJETA"
    @SerializedName("fecha_alta") val fechaAlta: String? = null,
    @SerializedName("fecha_baja") val fechaBaja: String? = null
)

data class EventoAcceso(
    @SerializedName("id_evento") val idEvento: Int,
    @SerializedName("id_departamento") val idDepartamento: Int,
    @SerializedName("id_sensor") val idSensor: Int? = null,
    @SerializedName("id_usuario") val idUsuario: Int? = null,
    @SerializedName("tipo_evento") val tipoEvento: String,
    @SerializedName("fecha_hora") val fechaHora: String,
    @SerializedName("resultado") val resultado: String, // "PERMITIDO" o "DENEGADO"
    @SerializedName("detalle") val detalle: String? = null,
    @SerializedName("usuario_nombre") val usuarioNombre: String? = null,
    @SerializedName("codigo_sensor") val codigoSensor: String? = null,
    @SerializedName("sensor_tipo") val sensorTipo: String? = null
)
