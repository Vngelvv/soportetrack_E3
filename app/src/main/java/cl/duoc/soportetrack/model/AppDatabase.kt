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
    version = 1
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
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
