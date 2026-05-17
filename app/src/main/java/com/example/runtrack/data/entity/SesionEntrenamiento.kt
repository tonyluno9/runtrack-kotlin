package com.example.runtrack.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(
    tableName = "sesiones_entrenamiento"
)
data class SesionEntrenamiento(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id_sesion_local")
    val idSesionLocal: Int = 0,

    @ColumnInfo(name = "id_usuario_local")
    val idUsuarioLocal: Int,

    @ColumnInfo(name = "id_sesion_remota")
    val idSesionRemota: Int? = null,

    @ColumnInfo(name = "tipo_carrera")
    val tipoCarrera: String, // "5k", "10k", "21k", "Libre"

    @ColumnInfo(name = "fecha_hora_inicio")
    val fechaHoraInicio: String,

    @ColumnInfo(name = "fecha_hora_fin")
    val fechaHoraFin: String,

    @ColumnInfo(name = "distancia_total_km")
    val distanciaTotalKm: Float,

    @ColumnInfo(name = "duracion_total_segundos")
    val duracionTotalSegundos: Int,

    @ColumnInfo(name = "ritmo_promedio_min_km")
    val ritmoPromedioMinKm: Float,

    @ColumnInfo(name = "calorias_estimadas")
    val caloriasEstimadas: Int,

    @ColumnInfo(name = "ruta_foto_local")
    val rutaFotoLocal: String? = null,

    @ColumnInfo(name = "esta_sincronizado")
    val estaSincronizado: Boolean = false
)
