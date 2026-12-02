package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.ui.components.EmulatorControlTheme
import com.example.ui.components.TouchHudConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.io.File

private const val TAG = "MainViewModel"

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Streaming(val text: String) : AiUiState
    data class Success(val text: String) : AiUiState
    data class Error(val message: String) : AiUiState
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val database = GtSaDatabase.getDatabase(application)
    private val repository = GtSaRepository(database.gtSaDao())
    private val storageManager = GameStorageManager(application)
    private val aiRepository: AiRepository = PlaceholderAiRepository()

    val isAiPlaceholderMode: Boolean = aiRepository.isUsingPlaceholder

    // Storage & Folder Mapper State (Android 12-17 compatible)
    private val _storageState = MutableStateFlow(StorageState())
    val storageState: StateFlow<StorageState> = _storageState.asStateFlow()

    private val _modImportMessage = MutableStateFlow("")
    val modImportMessage: StateFlow<String> = _modImportMessage.asStateFlow()

    private val _touchHudConfig = MutableStateFlow(
        storageManager.loadTouchHudPrefs().let { prefs ->
            TouchHudConfig(
                opacity = prefs.opacity,
                scale = prefs.scale,
                hapticFeedback = prefs.hapticFeedback,
                showDPadCross = prefs.showDPadCross,
                isGameHubLayout = prefs.isGameHubLayout,
                theme = runCatching { EmulatorControlTheme.valueOf(prefs.themeName) }
                    .getOrDefault(EmulatorControlTheme.GAMEHUB_DARK)
            )
        }
    )
    val touchHudConfig: StateFlow<TouchHudConfig> = _touchHudConfig.asStateFlow()

    val isGameLinked: StateFlow<Boolean> = _storageState
        .map { it.isReadyToLaunch }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val gameDirectoryPath: StateFlow<String> = _storageState
        .map { state ->
            when (state.mode) {
                StorageMode.APP_DATA -> state.appDataRootPath
                StorageMode.ROOT_SAF -> state.safRootDisplay
                StorageMode.PER_FOLDER -> state.verifiedSummary
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    // Simulation / Gameplay Runtime State
    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentFps = MutableStateFlow(60)
    val currentFps: StateFlow<Int> = _currentFps.asStateFlow()

    // Bluetooth Gamepad State
    private val _isGamepadConnected = MutableStateFlow(false)
    val isGamepadConnected: StateFlow<Boolean> = _isGamepadConnected.asStateFlow()

    private val _connectedGamepadName = MutableStateFlow("No controller detected")
    val connectedGamepadName: StateFlow<String> = _connectedGamepadName.asStateFlow()

    // Room flows
    val modsList: StateFlow<List<ModItemEntity>> = repository.allMods
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val saveBackups: StateFlow<List<SaveBackupEntity>> = repository.allSaveBackups
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val touchLayouts: StateFlow<List<TouchLayoutEntity>> = repository.allTouchLayouts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val graphicsSettings: StateFlow<GraphicsSettingsEntity?> = repository.graphicsSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // AI Assistant state
    private val _aiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiState: StateFlow<AiUiState> = _aiState.asStateFlow()

    init {
        // Initialize Android/data folder structure on startup so Android/data/com.aistudio.gtsaport.kxzmqw exists immediately
        storageManager.initializeAppDataStructure()
        rescanStorage()

        // Seed initial mods if empty
        viewModelScope.launch {
            repository.allMods.collect { mods ->
                if (mods.isEmpty()) {
                    repository.insertMod(
                        ModItemEntity(
                            title = "CLEO 4 Android Runtime",
                            category = "CLEO Script",
                            description = "Enables loading custom CLEO .cs scripts and plugins in San Andreas.",
                            author = "Seemann / CLEO Team",
                            version = "4.4.0",
                            isInstalled = true,
                            isEnabled = true
                        )
                    )
                    repository.insertMod(
                        ModItemEntity(
                            title = "HD Vehicle Textures Pack",
                            category = "Texture Pack",
                            description = "Replaces standard vehicle textures with high-definition 2K models.",
                            author = "VCN Team",
                            version = "2.1",
                            isInstalled = false,
                            isEnabled = false
                        )
                    )
                    repository.insertMod(
                        ModItemEntity(
                            title = "SA-MP Multiplayer Client Port",
                            category = "Multiplayer",
                            description = "Connect to San Andreas Multiplayer servers on mobile with custom touch UI.",
                            author = "SA-MP Devs",
                            version = "0.3.7",
                            isInstalled = true,
                            isEnabled = true
                        )
                    )
                    repository.insertMod(
                        ModItemEntity(
                            title = "Graphics ENB Realism Shader",
                            category = "ENB Shader",
                            description = "Adds advanced reflections, bloom lighting, and color grading.",
                            author = "Boris Vortex",
                            version = "1.2",
                            isInstalled = false,
                            isEnabled = false
                        )
                    )
                }
            }
        }

        // Seed default graphics settings if null
        viewModelScope.launch {
            repository.graphicsSettings.collect { settings ->
                if (settings == null) {
                    repository.saveGraphicsSettings(GraphicsSettingsEntity())
                }
            }
        }
    }

    fun rescanStorage() {
        viewModelScope.launch {
            val processedZips = storageManager.processPendingZipMods()
            registerProcessedZipMods(processedZips)
            val scanned = storageManager.scanStorageState()
            val msg = if (processedZips.isNotEmpty()) {
                "Se instalaron ${processedZips.size} mod(s) .zip desde Mods/ automáticamente"
            } else {
                scanned.syncProgressMessage
            }
            _storageState.value = scanned.copy(syncProgressMessage = msg)
        }
    }

    fun selectStorageMode(mode: StorageMode) {
        storageManager.setStorageMode(mode)
        rescanStorage()
    }

    fun initAppDataDirectory() {
        viewModelScope.launch {
            storageManager.initializeAppDataStructure()
            val processedZips = storageManager.processPendingZipMods()
            registerProcessedZipMods(processedZips)
            val scanned = storageManager.scanStorageState()
            _storageState.value = scanned.copy(
                syncProgressMessage = "Carpetas creadas en Android/data (incluye Mods/ para .zip)"
            )
        }
    }

    fun linkSafRootDirectory(uri: Uri) {
        viewModelScope.launch {
            storageManager.persistSafRootUri(uri)
            rescanStorage()
        }
    }

    fun linkSlotFolder(slot: GameAssetSlot, uri: Uri) {
        viewModelScope.launch {
            storageManager.persistSlotUri(slot, uri)
            rescanStorage()
        }
    }

    fun clearSlotFolder(slot: GameAssetSlot) {
        viewModelScope.launch {
            storageManager.clearSlotUri(slot)
            rescanStorage()
        }
    }

    fun syncMappedFilesToAppData() {
        viewModelScope.launch {
            _storageState.value = _storageState.value.copy(
                isSyncing = true,
                syncProgressMessage = "Preparando importación a Android/data..."
            )
            val result = storageManager.syncMappedFoldersToAppData { message ->
                _storageState.value = _storageState.value.copy(syncProgressMessage = message)
            }
            val processedZips = storageManager.processPendingZipMods()
            registerProcessedZipMods(processedZips)
            val scanned = storageManager.scanStorageState()
            val finalMsg = result.fold(
                onSuccess = { count ->
                    val zipSuffix = if (processedZips.isNotEmpty()) " y ${processedZips.size} mod(s) .zip instalados" else ""
                    "Importación lista: $count archivos en Android/data$zipSuffix"
                },
                onFailure = { err -> "Error al importar: ${err.localizedMessage ?: "desconocido"}" }
            )
            _storageState.value = scanned.copy(
                isSyncing = false,
                syncProgressMessage = finalMsg
            )
        }
    }

    fun importZipMod(uri: Uri) {
        viewModelScope.launch {
            _modImportMessage.value = "Descomprimiendo e instalando mod .zip..."
            val result = storageManager.importZipModFromUri(uri)
            result.fold(
                onSuccess = { mod ->
                    registerProcessedZipMods(listOf(mod))
                    val scanned = storageManager.scanStorageState()
                    _storageState.value = scanned.copy(
                        syncProgressMessage = "Mod '${mod.title}' instalado desde .zip (${mod.extractedFilesCount} archivos)"
                    )
                    _modImportMessage.value = "Mod '${mod.title}' listo y activado (${mod.category})"
                },
                onFailure = { err ->
                    _modImportMessage.value = "Error al instalar .zip: ${err.localizedMessage ?: "archivo inválido"}"
                }
            )
        }
    }

    private suspend fun registerProcessedZipMods(processedZips: List<ProcessedZipMod>) {
        if (processedZips.isEmpty()) return
        val existingMods = repository.allMods.first()
        for (zipMod in processedZips) {
            val existing = existingMods.firstOrNull { it.title.equals(zipMod.title, ignoreCase = true) }
            if (existing != null) {
                repository.updateMod(
                    existing.copy(
                        category = zipMod.category,
                        description = zipMod.description,
                        isInstalled = true,
                        isEnabled = true
                    )
                )
            } else {
                repository.insertMod(
                    ModItemEntity(
                        title = zipMod.title,
                        category = zipMod.category,
                        description = zipMod.description,
                        author = "ZIP Auto-Installer",
                        version = "1.0",
                        isInstalled = true,
                        isEnabled = true
                    )
                )
            }
        }
        _modImportMessage.value = "${processedZips.size} mod(s) .zip detectados e instalados automáticamente"
    }

    fun toggleGamePlay() {
        _isPlaying.value = !_isPlaying.value
    }

    fun toggleGamepadConnection() {
        val next = !_isGamepadConnected.value
        _isGamepadConnected.value = next
        _connectedGamepadName.value = if (next) "Xbox Wireless Controller (Bluetooth)" else "No controller detected"
    }

    fun installMod(mod: ModItemEntity) {
        viewModelScope.launch {
            repository.updateMod(mod.copy(isInstalled = true, isEnabled = true))
        }
    }

    fun toggleModStatus(mod: ModItemEntity) {
        viewModelScope.launch {
            repository.updateMod(mod.copy(isEnabled = !mod.isEnabled))
        }
    }

    fun createSaveBackup(saveName: String, summary: String) {
        viewModelScope.launch {
            val backupDir = File(storageManager.getAppDataRootDir(), "saves_backups").apply { mkdirs() }
            val targetPath = File(backupDir, saveName).absolutePath
            repository.insertSaveBackup(
                SaveBackupEntity(
                    saveName = saveName,
                    filePath = targetPath,
                    fileSize = "64 KB",
                    missionSummary = summary
                )
            )
        }
    }

    fun deleteSaveBackup(id: Long) {
        viewModelScope.launch {
            repository.deleteSaveBackup(id)
        }
    }

    fun updateGraphics(settings: GraphicsSettingsEntity) {
        viewModelScope.launch {
            repository.saveGraphicsSettings(settings)
        }
    }

    fun updateTouchHudConfig(config: TouchHudConfig) {
        _touchHudConfig.value = config
        storageManager.saveTouchHudPrefs(
            opacity = config.opacity,
            scale = config.scale,
            haptic = config.hapticFeedback,
            showDPadCross = config.showDPadCross,
            isGameHubLayout = config.isGameHubLayout,
            themeName = config.theme.name
        )
    }

    fun askAiAssistant(prompt: String) {
        viewModelScope.launch {
            _aiState.value = AiUiState.Loading
            var latestText = ""
            try {
                withTimeout(60_000L) {
                    aiRepository.generateAssistantResponseStream(prompt).collect { accumulated ->
                        latestText = accumulated
                        _aiState.value = AiUiState.Streaming(accumulated)
                    }
                }
                if (latestText.isNotBlank()) {
                    _aiState.value = AiUiState.Success(latestText)
                } else {
                    _aiState.value = AiUiState.Error("Assistant returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI request timed out", e)
                _aiState.value = AiUiState.Error("AI request timed out after 60 seconds.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI generation failed", e)
                _aiState.value = AiUiState.Error(e.localizedMessage ?: "AI request failed.")
            }
        }
    }
}
