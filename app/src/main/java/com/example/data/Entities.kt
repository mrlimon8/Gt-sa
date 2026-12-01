package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "mods")
data class ModItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String, // e.g. "CLEO Script", "Texture Pack", "Skin", "ENB Shader"
    val description: String,
    val author: String,
    val version: String,
    val isEnabled: Boolean = false,
    val downloadUrl: String = "",
    val isInstalled: Boolean = false
)

@Entity(tableName = "save_backups")
data class SaveBackupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val saveName: String, // e.g. "GTASAsf1.b (End of the Line)"
    val filePath: String,
    val timestamp: Long = System.currentTimeMillis(),
    val fileSize: String,
    val missionSummary: String
)

@Entity(tableName = "touch_layouts")
data class TouchLayoutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileName: String,
    val opacity: Float = 0.8f,
    val scale: Float = 1.0f,
    val hapticFeedback: Boolean = true,
    val isSelected: Boolean = false
)

@Entity(tableName = "graphics_settings")
data class GraphicsSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val resolutionScale: Int = 100, // 50% to 200%
    val fpsLimit: Int = 60, // 30, 60, 120
    val drawDistance: Float = 1.0f, // 0.5 to 2.0
    val shadowsQuality: String = "Medium", // Low, Medium, High, Ultra
    val antiAliasing: String = "MSAA 2x", // None, MSAA 2x, MSAA 4x
    val postProcessing: Boolean = true,
    val audioQuality: String = "High"
)
