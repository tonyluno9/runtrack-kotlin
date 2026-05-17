package com.example.runtrack.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(
    tableName = "puntos_gps",
    foreignKeys = [
        ForeignKey(
            entity = SesionEntrenamiento::class,
            parentColumns = ["id_sesion_local"],
            childColumns = ["id_sesion_local"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class PuntoGPS(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id_punto_local")
    val idPuntoLocal: Int = 0,

    @ColumnInfo(name = "id_sesion_local")
    val idSesionLocal: Int,

    @ColumnInfo(name = "latitud")
    val latitud: Double,

    @ColumnInfo(name = "longitud")
    val longitud: Double,

    @ColumnInfo(name = "altitud")
    val altitud: Double,

    @ColumnInfo(name = "timestamp")
    val timestamp: String
)
