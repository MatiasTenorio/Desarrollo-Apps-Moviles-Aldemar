package com.duoc.aquasample.data.local

import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.room.migration.Migration
import androidx.room.Database
import androidx.room.RoomDatabase
import com.duoc.aquasample.data.local.dao.MuestraDao
import com.duoc.aquasample.data.local.entity.ChoritoEntity
import com.duoc.aquasample.data.local.entity.MuestraEntity

@Database(
    entities = [MuestraEntity::class, ChoritoEntity::class],
    // v2: columna uuid para la sincronización con el backend.
    // v3: la longitud del tramo pasa de metros a centímetros.
    // v4: comentario de revisión del Supervisor.
    // v5: total corregido a mano.
    version = 5,
    exportSchema = false
)
abstract class AquaSampleDatabase : RoomDatabase() {
    abstract fun muestraDao(): MuestraDao

    companion object {
        const val NOMBRE = "aquasample.db"

        /** Convierte los tramos guardados en metros a centímetros, sin borrar las muestras del teléfono. */
        val MIGRACION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("UPDATE muestras SET longitudTramoM = longitudTramoM * 100")
            }
        }

        val MIGRACION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE muestras ADD COLUMN cantidadManual INTEGER")
            }
        }

        val MIGRACION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE muestras ADD COLUMN comentarioRevision TEXT NOT NULL DEFAULT ''")
            }
        }
    }
}
