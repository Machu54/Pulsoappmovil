package com.example.pulsoappmovil.data.room

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [AlertEntity::class], version = 1, exportSchema = false)
abstract class PulsoDatabase : RoomDatabase() {

    abstract fun alertDao(): AlertDao

    companion object {
        @Volatile
        private var INSTANCE: PulsoDatabase? = null

        fun getDatabase(context: Context): PulsoDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    PulsoDatabase::class.java,
                    "pulso_database"
                )
                    .fallbackToDestructiveMigration() // Evita crashes si hay cambios de esquema en Room
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
