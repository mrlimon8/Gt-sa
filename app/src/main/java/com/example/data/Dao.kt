package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface GtSaDao {
    @Query("SELECT * FROM mods")
    fun getAllMods(): Flow<List<ModItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMod(mod: ModItemEntity)

    @Update
    suspend fun updateMod(mod: ModItemEntity)

    @Query("DELETE FROM mods WHERE id = :modId")
    suspend fun deleteMod(modId: Long)

    @Query("SELECT * FROM save_backups ORDER BY timestamp DESC")
    fun getAllSaveBackups(): Flow<List<SaveBackupEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSaveBackup(backup: SaveBackupEntity)

    @Query("DELETE FROM save_backups WHERE id = :backupId")
    suspend fun deleteSaveBackup(backupId: Long)

    @Query("SELECT * FROM touch_layouts")
    fun getAllTouchLayouts(): Flow<List<TouchLayoutEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTouchLayout(layout: TouchLayoutEntity)

    @Update
    suspend fun updateTouchLayout(layout: TouchLayoutEntity)

    @Query("SELECT * FROM graphics_settings WHERE id = 1")
    fun getGraphicsSettings(): Flow<GraphicsSettingsEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGraphicsSettings(settings: GraphicsSettingsEntity)
}
