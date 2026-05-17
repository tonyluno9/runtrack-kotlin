package com.example.runtrack.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.runtrack.data.dao.PuntoGpsDao
import com.example.runtrack.data.dao.SesionDao
import com.example.runtrack.data.entity.PuntoGPS
import com.example.runtrack.data.entity.SesionEntrenamiento
import com.example.runtrack.data.entity.Usuario
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import com.example.runtrack.data.dao.UsuarioDao



@Database(
    entities = [Usuario::class, SesionEntrenamiento::class, PuntoGPS::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun sesionDao(): SesionDao
    abstract fun puntoGpsDao(): PuntoGpsDao
    abstract fun usuarioDao(): UsuarioDao  // Añadir esta línea

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "runtrack_db"
                )
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            seedUser(db)
                        }

                        override fun onOpen(db: SupportSQLiteDatabase) {
                            super.onOpen(db)

                        }

                        private fun seedUser(db: SupportSQLiteDatabase) {
                            val now = LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
                            db.execSQL("INSERT OR IGNORE INTO usuarios (id, nombre, email, password_hash, fecha_registro) VALUES (1, 'Usuario Default', 'default@runtrack.com', '', '$now')")
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
