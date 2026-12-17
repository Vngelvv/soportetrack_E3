package cl.duoc.soportetrack.model

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

// Punto de entrada a Room: conecta las Entity con su DAO
@Database(
    entities = [
        SolicitudEntity::class,
        HistorialEntity::class,
        EvidenciaEntity::class,
        AvisoEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun solicitudDao(): SolicitudDao

    // Reutiliza una sola instancia de la base de datos
    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "solicitudes_database"
                )
                    // Versión 2 cambió las tablas: se recrea la base local (los datos oficiales
                    // están en el microservicio y se vuelven a descargar al sincronizar)
                    .fallbackToDestructiveMigration(true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
