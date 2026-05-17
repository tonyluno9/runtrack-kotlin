package com.example.runtrack.data.remote

import com.example.runtrack.data.entity.PuntoGPS
import com.example.runtrack.data.entity.SesionEntrenamiento
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

data class SesionRequest(
    val id_usuario: Int,
    val tipo_carrera: String,
    val fecha_hora_inicio: String,
    val fecha_hora_fin: String,
    val distancia_total_km: Float,
    val duracion_total_segundos: Int,
    val ritmo_promedio_min_km: Float,
    val calorias_estimadas: Int,
    val coordenadas: List<CoordenadaRequest>
)

data class CoordenadaRequest(
    val latitud: Double,
    val longitud: Double,
    val altitud: Double,
    val timestamp: String
)

data class SesionResponse(
    val success: Boolean,
    val id_sesion_remota: Int,
    val message: String?
)

interface ApiService {
    @POST("sesion")
    suspend fun syncSesion(@Body request: SesionRequest): Response<SesionResponse>

    @POST("usuario/login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

    @POST("usuario/registro")
    suspend fun register(@Body request: RegisterRequest): Response<RegisterResponse>
}

data class LoginRequest(
    val email: String,
    val password: String
)

data class LoginResponse(
    val success: Boolean,
    val message: String?,
    val id_usuario: String?,
    val nombre: String?
)

data class RegisterRequest(
    val nombre: String,
    val email: String,
    val password: String
)

data class RegisterResponse(
    val success: Boolean,
    val message: String?,
    val id_usuario: String?
)
