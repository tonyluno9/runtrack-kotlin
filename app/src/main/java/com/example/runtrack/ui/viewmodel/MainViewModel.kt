package com.example.runtrack.ui.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.runtrack.data.AppDatabase
import com.example.runtrack.data.entity.PuntoGPS
import com.mapbox.geojson.Point
import com.example.runtrack.data.entity.SesionEntrenamiento
import com.example.runtrack.data.remote.CoordenadaRequest
import com.example.runtrack.data.remote.RetrofitClient
import com.example.runtrack.data.remote.SesionRequest
import com.example.runtrack.service.TrackingService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

enum class SyncStatus { IDLE, SYNCING, SUCCESS, ERROR }

class MainViewModel(application: Application) : AndroidViewModel(application) {


    private val db = AppDatabase.getDatabase(application)
    private val sesionDao = db.sesionDao()
    private val puntoGpsDao = db.puntoGpsDao()

    private val usuarioDao = db.usuarioDao()

    // Sesión de usuario
    private val sharedPrefs = application.getSharedPreferences("runtrack_prefs", Context.MODE_PRIVATE)
    
    private val _isLoggedIn = MutableStateFlow(sharedPrefs.contains("id_usuario"))
    val isLoggedIn = _isLoggedIn.asStateFlow()

    private val _userId = MutableStateFlow(sharedPrefs.getInt("id_usuario", -1))
    val userId = _userId.asStateFlow()

    private val _userName = MutableStateFlow(sharedPrefs.getString("nombre", ""))
    val userName = _userName.asStateFlow()

    // Sesiones del historial
    val sesiones: Flow<List<SesionEntrenamiento>> = userId.flatMapLatest { id ->
        if (id != -1) sesionDao.getAllByUsuario(id) else flowOf(emptyList())
    }

    // Total KM acumulados
    val totalKm: StateFlow<Float> = sesiones.map { list ->
        list.sumOf { it.distanciaTotalKm.toDouble() }.toFloat()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0f)

    // Estado de autenticación
    private val _authState = MutableStateFlow<SyncStatus>(SyncStatus.IDLE)
    val authState = _authState.asStateFlow()

    private val _authMessage = MutableStateFlow<String?>(null)
    val authMessage = _authMessage.asStateFlow()

    // Estado de sincronización de sesiones
    private val _syncStatus = MutableStateFlow(SyncStatus.IDLE)
    val syncStatus = _syncStatus.asStateFlow()

    fun login(email: String, contrasena: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _authState.value = SyncStatus.SYNCING
            try {
                val response = RetrofitClient.apiService.login(com.example.runtrack.data.remote.LoginRequest(email, contrasena))
                if (response.isSuccessful && response.body()?.success == true) {
                    val body = response.body()!!
                    saveSessionLocallyWithUser(body.id_usuario?.toInt() ?: -1, body.nombre ?: "")
                    _authState.value = SyncStatus.SUCCESS
                } else {
                    _authMessage.value = response.body()?.message ?: "Error al iniciar sesión"
                    _authState.value = SyncStatus.ERROR
                }
            } catch (e: Exception) {
                _authMessage.value = "Error de conexión"
                _authState.value = SyncStatus.ERROR
            }
        }
    }

    fun register(nombre: String, email: String, contrasena: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _authState.value = SyncStatus.SYNCING
            try {
                val response = RetrofitClient.apiService.register(com.example.runtrack.data.remote.RegisterRequest(nombre, email, contrasena))
                if (response.isSuccessful && response.body()?.success == true) {
                    val id = response.body()?.id_usuario?.toInt() ?: -1
                    saveSessionLocallyWithUser(id, nombre)
                    _authState.value = SyncStatus.SUCCESS
                } else {
                    _authMessage.value = response.body()?.message ?: "Error al registrar"
                    _authState.value = SyncStatus.ERROR
                }
            } catch (e: Exception) {
                _authMessage.value = "Error de conexión"
                _authState.value = SyncStatus.ERROR
            }
        }
    }

    private suspend fun saveSessionLocallyWithUser(id: Int, nombre: String) {
        // Primero insertar usuario en Room
        try {
            val usuario = com.example.runtrack.data.entity.Usuario(
                id = id,
                nombre = nombre,
                email = "",
                passwordHash = "",
                fechaRegistro = LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
            )
            usuarioDao.insert(usuario)
        } catch (e: Exception) {
            // Usuario ya existe, ignorar
        }

        // Luego actualizar SharedPreferences y estado
        sharedPrefs.edit().apply {
            putInt("id_usuario", id)
            putString("nombre", nombre)
            apply()
        }
        _userId.value = id
        _userName.value = nombre
        _isLoggedIn.value = true
    }

    fun logout() {
        sharedPrefs.edit().clear().apply()
        _userId.value = -1
        _userName.value = ""
        _isLoggedIn.value = false
    }

    fun resetAuthState() {
        _authState.value = SyncStatus.IDLE
        _authMessage.value = null
    }

    private val _latestSessionId = MutableStateFlow<Int?>(null)
    val latestSessionId = _latestSessionId.asStateFlow()

    // Observando el servicio directamente
    val isTracking = TrackingService.isTracking
    val pathPoints = TrackingService.pathPoints
    val distanceKm = TrackingService.distanceKm
    val durationSeconds = TrackingService.durationSeconds
    val currentSteps = TrackingService.currentSteps

    private val _selectedRunType = MutableStateFlow("Libre")
    val selectedRunType = _selectedRunType.asStateFlow()

    fun setRunType(type: String) {
        _selectedRunType.value = type
    }

    fun startTracking(context: Context) {
        val intent = Intent(context, TrackingService::class.java).apply {
            action = "ACTION_START"
        }
        context.startService(intent)
    }

    fun stopTracking(context: Context) {
        val intent = Intent(context, TrackingService::class.java).apply {
            action = "ACTION_STOP"
        }
        context.startService(intent)
        saveSession()
    }

    private fun saveSession() {
        viewModelScope.launch(Dispatchers.IO) {
            val startTime = LocalDateTime.now().minusSeconds(durationSeconds.value.toLong())
            val endTime = LocalDateTime.now()
            val formatter = DateTimeFormatter.ISO_LOCAL_DATE_TIME

            val distance = distanceKm.value
            val duration = durationSeconds.value
            val pace = if (distance > 0) (duration / 60f) / distance else 0f
            val calories = (distance * 70).toInt() // ~70 kcal por km (peso promedio)

            val nuevaSesion = SesionEntrenamiento(
                idUsuarioLocal = userId.value,
                tipoCarrera = selectedRunType.value,
                fechaHoraInicio = startTime.format(formatter),
                fechaHoraFin = endTime.format(formatter),
                distanciaTotalKm = distance,
                duracionTotalSegundos = duration,
                ritmoPromedioMinKm = pace,
                caloriasEstimadas = calories,
                estaSincronizado = false
            )

            val idLocal = sesionDao.insert(nuevaSesion).toInt()
            _latestSessionId.value = idLocal

            // Guardar puntos GPS
            val puntos = pathPoints.value.map { point ->
                PuntoGPS(
                    idSesionLocal = idLocal,
                    latitud = point.latitude(),
                    longitud = point.longitude(),
                    altitud = 0.0,
                    timestamp = LocalDateTime.now().format(formatter)
                )
            }
            puntoGpsDao.insertAll(puntos)

            // Intentar sincronizar
            syncSession(nuevaSesion.copy(idSesionLocal = idLocal), puntos)
        }
    }

    private fun syncSession(sesion: SesionEntrenamiento, puntos: List<PuntoGPS>) {
        viewModelScope.launch(Dispatchers.IO) {
            _syncStatus.value = SyncStatus.SYNCING
            try {
                val request = SesionRequest(
                    id_usuario = sesion.idUsuarioLocal,
                    tipo_carrera = sesion.tipoCarrera,
                    fecha_hora_inicio = sesion.fechaHoraInicio,
                    fecha_hora_fin = sesion.fechaHoraFin,
                    distancia_total_km = sesion.distanciaTotalKm,
                    duracion_total_segundos = sesion.duracionTotalSegundos,
                    ritmo_promedio_min_km = sesion.ritmoPromedioMinKm,
                    calorias_estimadas = sesion.caloriasEstimadas,
                    coordenadas = puntos.map { 
                        CoordenadaRequest(it.latitud, it.longitud, it.altitud, it.timestamp) 
                    }
                )

                val response = RetrofitClient.apiService.syncSesion(request)
                if (response.isSuccessful && response.body()?.success == true) {
                    val idRemoto = response.body()?.id_sesion_remota ?: 0
                    sesionDao.updateSyncStatus(sesion.idSesionLocal, idRemoto)
                    _syncStatus.value = SyncStatus.SUCCESS
                } else {
                    _syncStatus.value = SyncStatus.ERROR
                }
            } catch (e: Exception) {
                _syncStatus.value = SyncStatus.ERROR
            }
        }
    }

    fun retrySyncPending() {
        viewModelScope.launch(Dispatchers.IO) {
            val pendientes = sesionDao.getPendientesSync()
            pendientes.forEach { sesion ->
                val puntos = puntoGpsDao.getBySession(sesion.idSesionLocal)
                syncSession(sesion, puntos)
            }
        }
    }

    fun updateSessionPhoto(sessionId: Int, photoPath: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val sesion = sesionDao.getById(sessionId)
            if (sesion != null) {
                sesionDao.insert(sesion.copy(rutaFotoLocal = photoPath))
            }
        }
    }

    fun getSesionById(id: Int): Flow<SesionEntrenamiento?> = flow {
        emit(sesionDao.getById(id))
    }.flowOn(Dispatchers.IO)

    fun getPuntosBySesion(id: Int): Flow<List<PuntoGPS>> = flow {
        emit(puntoGpsDao.getBySession(id))
    }.flowOn(Dispatchers.IO)

    fun retrySyncSingle(sessionId: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val sesion = sesionDao.getById(sessionId)
            if (sesion != null && !sesion.estaSincronizado) {
                val puntos = puntoGpsDao.getBySession(sessionId)
                syncSession(sesion, puntos)
            }
        }
    }
}
