package com.example.runtrack.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.runtrack.data.entity.PuntoGPS

@Dao
interface PuntoGpsDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(puntos: List<PuntoGPS>)

    @Query("SELECT * FROM puntos_gps WHERE id_sesion_local = :idSesionLocal ORDER BY timestamp ASC")
    suspend fun getBySession(idSesionLocal: Int): List<PuntoGPS>

    @Query("DELETE FROM puntos_gps WHERE id_sesion_local = :idSesionLocal")
    suspend fun deleteBySession(idSesionLocal: Int)
}
