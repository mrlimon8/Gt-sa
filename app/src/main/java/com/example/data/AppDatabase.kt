package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ModItemEntity::class,
        SaveBackupEntity::class,
        TouchLayoutEntity::class,
        GraphicsSettingsEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class GtSaDatabase : RoomDatabase() {
    abstract fun gtSaDao(): GtSaDao

    companion object {
        @Volatile
        private var INSTANCE: GtSaDatabase? = null

        fun getDatabase(context: Context): GtSaDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    GtSaDatabase::class.java,
                    "gt_sa_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
