package com.example.data

import kotlinx.coroutines.flow.Flow

class GtSaRepository(private val dao: GtSaDao) {
    val allMods: Flow<List<ModItemEntity>> = dao.getAllMods()
    val allSaveBackups: Flow<List<SaveBackupEntity>> = dao.getAllSaveBackups()
    val allTouchLayouts: Flow<List<TouchLayoutEntity>> = dao.getAllTouchLayouts()
    val graphicsSettings: Flow<GraphicsSettingsEntity?> = dao.getGraphicsSettings()

    suspend fun insertMod(mod: ModItemEntity) = dao.insertMod(mod)
    suspend fun updateMod(mod: ModItemEntity) = dao.updateMod(mod)
    suspend fun deleteMod(id: Long) = dao.deleteMod(id)

    suspend fun insertSaveBackup(backup: SaveBackupEntity) = dao.insertSaveBackup(backup)
    suspend fun deleteSaveBackup(id: Long) = dao.deleteSaveBackup(id)

    suspend fun insertTouchLayout(layout: TouchLayoutEntity) = dao.updateTouchLayout(layout)
    suspend fun saveGraphicsSettings(settings: GraphicsSettingsEntity) = dao.insertGraphicsSettings(settings)
}
