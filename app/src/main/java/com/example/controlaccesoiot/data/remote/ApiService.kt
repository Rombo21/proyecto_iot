package com.example.controlaccesoiot.data.remote

import com.example.controlaccesoiot.data.model.AccionBarreraRequest
import com.example.controlaccesoiot.data.model.AccionBarreraResponse
import com.example.controlaccesoiot.data.model.ActualizarDepartamentoRequest
import com.example.controlaccesoiot.data.model.ActualizarUsuarioRequest
import com.example.controlaccesoiot.data.model.CambiarEstadoSensorRequest
import com.example.controlaccesoiot.data.model.CrearDepartamentoRequest
import com.example.controlaccesoiot.data.model.CrearSensorRequest
import com.example.controlaccesoiot.data.model.CrearUsuarioRequest
import com.example.controlaccesoiot.data.model.DeleteResponse
import com.example.controlaccesoiot.data.model.Departamento
import com.example.controlaccesoiot.data.model.EstadoBarreraResponse
import com.example.controlaccesoiot.data.model.EventoAcceso
import com.example.controlaccesoiot.data.model.HealthResponse
import com.example.controlaccesoiot.data.model.LoginRequest
import com.example.controlaccesoiot.data.model.LoginResponse
import com.example.controlaccesoiot.data.model.Sensor
import com.example.controlaccesoiot.data.model.Usuario
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {

    @GET("health")
    suspend fun checkHealth(): Response<HealthResponse>

    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

    @GET("departamentos")
    suspend fun getDepartamentos(): Response<List<Departamento>>

    @POST("departamentos")
    suspend fun crearDepartamento(@Body request: CrearDepartamentoRequest): Response<Departamento>

    @PUT("departamentos/{idDepartamento}")
    suspend fun actualizarDepartamento(
        @Path("idDepartamento") idDepartamento: Int,
        @Body request: ActualizarDepartamentoRequest
    ): Response<Departamento>

    @GET("departamentos/{idDepartamento}/barrera/estado")
    suspend fun getEstadoBarrera(
        @Path("idDepartamento") idDepartamento: Int
    ): Response<EstadoBarreraResponse>

    @POST("departamentos/{idDepartamento}/barrera/accion")
    suspend fun ejecutarAccionBarrera(
        @Path("idDepartamento") idDepartamento: Int,
        @Body request: AccionBarreraRequest
    ): Response<AccionBarreraResponse>

    @GET("departamentos/{idDepartamento}/eventos")
    suspend fun getEventos(
        @Path("idDepartamento") idDepartamento: Int,
        @Query("limit") limit: Int = 50,
        @Query("resultado") resultado: String? = null
    ): Response<List<EventoAcceso>>

    @GET("sensores")
    suspend fun getSensores(
        @Query("id_departamento") idDepartamento: Int? = null
    ): Response<List<Sensor>>

    @POST("sensores")
    suspend fun crearSensor(@Body request: CrearSensorRequest): Response<Sensor>

    @PATCH("sensores/{idSensor}/estado")
    suspend fun cambiarEstadoSensor(
        @Path("idSensor") idSensor: Int,
        @Body request: CambiarEstadoSensorRequest
    ): Response<Sensor>

    @GET("usuarios")
    suspend fun getUsuarios(
        @Query("id_departamento") idDepartamento: Int? = null
    ): Response<List<Usuario>>

    @POST("usuarios")
    suspend fun crearUsuario(@Body request: CrearUsuarioRequest): Response<Usuario>

    @PUT("usuarios/{idUsuario}")
    suspend fun actualizarUsuario(
        @Path("idUsuario") idUsuario: Int,
        @Body request: ActualizarUsuarioRequest
    ): Response<Usuario>

    @DELETE("usuarios/{idUsuario}")
    suspend fun eliminarUsuario(@Path("idUsuario") idUsuario: Int): Response<DeleteResponse>
}
