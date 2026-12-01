package com.example.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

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
    private val aiRepository: AiRepository = PlaceholderAiRepository()

    val isAiPlaceholderMode: Boolean = aiRepository.isUsingPlaceholder

    // Game Files Setup State
    private val _isGameLinked = MutableStateFlow(false)
    val isGameLinked: StateFlow<Boolean> = _isGameLinked.asStateFlow()

    private val _gameDirectoryPath = MutableStateFlow("Not selected (Select PC GTA:SA folder)")
    val gameDirectoryPath: StateFlow<String> = _gameDirectoryPath.asStateFlow()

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

    fun linkGameDirectory(path: String) {
        _gameDirectoryPath.value = path
        _isGameLinked.value = true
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
            repository.insertSaveBackup(
                SaveBackupEntity(
                    saveName = saveName,
                    filePath = "/sdcard/Android/data/com.aistudio.gtsaport.kxzmqw/files/$saveName",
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
