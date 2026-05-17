package com.example.runtrack.data.dao

import androidx.room.*
import com.example.runtrack.data.entity.SesionEntrenamiento
import kotlinx.coroutines.flow.Flow

@Dao
interface SesionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(sesion: SesionEntrenamiento): Long

    @Query("UPDATE sesiones_entrenamiento SET esta_sincronizado = 1, id_sesion_remota = :idSesionRemota WHERE id_sesion_local = :idSesionLocal")
    suspend fun updateSyncStatus(idSesionLocal: Int, idSesionRemota: Int)

    @Query("SELECT * FROM sesiones_entrenamiento WHERE esta_sincronizado = 0")
    suspend fun getPendientesSync(): List<SesionEntrenamiento>

    @Query("SELECT * FROM sesiones_entrenamiento WHERE id_usuario_local = :idUsuario ORDER BY fecha_hora_inicio DESC")
    fun getAllByUsuario(idUsuario: Int): Flow<List<SesionEntrenamiento>>

    @Query("SELECT * FROM sesiones_entrenamiento WHERE id_sesion_local = :idSesionLocal")
    suspend fun getById(idSesionLocal: Int): SesionEntrenamiento?
}
