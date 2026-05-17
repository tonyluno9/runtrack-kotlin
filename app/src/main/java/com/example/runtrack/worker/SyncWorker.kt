package com.example.runtrack.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.runtrack.data.AppDatabase
import com.example.runtrack.data.remote.CoordenadaRequest
import com.example.runtrack.data.remote.RetrofitClient
import com.example.runtrack.data.remote.SesionRequest

class SyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val database = AppDatabase.getDatabase(applicationContext)
        val sesionDao = database.sesionDao()
        val puntoGpsDao = database.puntoGpsDao()

        try {
            val pendientes = sesionDao.getPendientesSync()
            Log.d("SyncWorker", "Iniciando sincronización de ${pendientes.size} sesiones pendientes")

            for (sesion in pendientes) {
                val puntos = puntoGpsDao.getBySession(sesion.idSesionLocal)
                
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
                    Log.d("SyncWorker", "Sesión ${sesion.idSesionLocal} sincronizada correctamente")
                }
            }
            return Result.success()
        } catch (e: Exception) {
            Log.e("SyncWorker", "Error durante la sincronización", e)
            return Result.retry()
        }
    }
}
