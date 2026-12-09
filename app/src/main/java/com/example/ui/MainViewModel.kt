package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GamePreferencesRepository
import com.example.data.GameSaveRepository
import com.example.data.GameSettings
import com.example.data.SaveGameSnapshot
import com.example.data.SaveSummary
import com.example.engine.CombatWorldState
import com.example.engine.WorldRegionRegistry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class GameScreenRoute {
    MAIN_MENU,
    ELDORIA_VIEWPORT
}

data class MainUiState(
    val currentScreen: GameScreenRoute = GameScreenRoute.MAIN_MENU,
    val settings: GameSettings = GameSettings(),
    val saveSummary: SaveSummary = SaveSummary(),
    val loadedSnapshot: SaveGameSnapshot? = null,
    val sessionToken: Int = 0,
    val showSettingsModal: Boolean = false,
    val showChronicleModal: Boolean = false,
    val showNewGameConfirm: Boolean = false,
    val isPaused: Boolean = false
)

private data class ModalState(
    val currentScreen: GameScreenRoute = GameScreenRoute.MAIN_MENU,
    val loadedSnapshot: SaveGameSnapshot? = null,
    val sessionToken: Int = 0,
    val showSettingsModal: Boolean = false,
    val showChronicleModal: Boolean = false,
    val showNewGameConfirm: Boolean = false,
    val isPaused: Boolean = false
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = GamePreferencesRepository(application.applicationContext)
    private val saveRepository = GameSaveRepository(application.applicationContext)
    private val modalState = MutableStateFlow(ModalState())

    init {
        viewModelScope.launch {
            val existing = saveRepository.loadSnapshot()
            if (existing != null) {
                repository.syncSummaryFromSnapshot(existing)
                modalState.update { it.copy(loadedSnapshot = existing) }
            }
        }
    }

    val uiState: StateFlow<MainUiState> = combine(
        modalState,
        repository.settingsFlow,
        repository.saveSummaryFlow
    ) { modals, settings, save ->
        MainUiState(
            currentScreen = modals.currentScreen,
            settings = settings,
            saveSummary = save,
            loadedSnapshot = modals.loadedSnapshot,
            sessionToken = modals.sessionToken,
            showSettingsModal = modals.showSettingsModal,
            showChronicleModal = modals.showChronicleModal,
            showNewGameConfirm = modals.showNewGameConfirm,
            isPaused = modals.isPaused
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = MainUiState()
    )

    fun onContinueClicked() {
        if (!uiState.value.saveSummary.hasSaveData) return
        viewModelScope.launch {
            val snap = saveRepository.loadSnapshot() ?: modalState.value.loadedSnapshot
            modalState.update {
                it.copy(
                    currentScreen = GameScreenRoute.ELDORIA_VIEWPORT,
                    loadedSnapshot = snap,
                    sessionToken = it.sessionToken + 1,
                    isPaused = false
                )
            }
        }
    }

    fun onNewGameClicked() {
        if (uiState.value.saveSummary.hasSaveData) {
            modalState.update { it.copy(showNewGameConfirm = true) }
        } else {
            startFreshGame()
        }
    }

    fun onConfirmNewGame() {
        modalState.update { it.copy(showNewGameConfirm = false) }
        startFreshGame()
    }

    fun onDismissNewGameConfirm() {
        modalState.update { it.copy(showNewGameConfirm = false) }
    }

    private fun startFreshGame() {
        viewModelScope.launch {
            val fresh = SaveGameSnapshot()
            saveRepository.saveSnapshot(fresh)
            repository.createNewSaveSlot()
            modalState.update {
                it.copy(
                    currentScreen = GameScreenRoute.ELDORIA_VIEWPORT,
                    loadedSnapshot = fresh,
                    sessionToken = it.sessionToken + 1,
                    isPaused = false
                )
            }
        }
    }

    fun onOpenViewportLab() {
        modalState.update {
            it.copy(
                currentScreen = GameScreenRoute.ELDORIA_VIEWPORT,
                sessionToken = it.sessionToken + 1,
                isPaused = false
            )
        }
    }

    fun onOpenSettings() {
        modalState.update { it.copy(showSettingsModal = true) }
    }

    fun onCloseSettings() {
        modalState.update { it.copy(showSettingsModal = false) }
    }

    fun onOpenChronicle() {
        modalState.update { it.copy(showChronicleModal = true) }
    }

    fun onCloseChronicle() {
        modalState.update { it.copy(showChronicleModal = false) }
    }

    fun onUpdateSettings(newSettings: GameSettings) {
        viewModelScope.launch {
            repository.updateSettings(newSettings)
        }
    }

    fun onTogglePause() {
        modalState.update { it.copy(isPaused = !it.isPaused) }
    }

    fun onSetPaused(paused: Boolean) {
        modalState.update { it.copy(isPaused = paused) }
    }

    fun onReturnToMenu() {
        modalState.update {
            it.copy(
                currentScreen = GameScreenRoute.MAIN_MENU,
                isPaused = false,
                showSettingsModal = false
            )
        }
    }

    fun onRecordPlaytime(deltaSeconds: Long) {
        viewModelScope.launch {
            repository.addPlaytimeSeconds(deltaSeconds)
        }
    }

    fun onCheckpointActivated(checkpointName: String) {
        viewModelScope.launch {
            repository.updateCheckpoint(checkpointName)
        }
    }

    fun onRpgProgressChanged(level: Int, shards: Int) {
        viewModelScope.launch {
            repository.updateRpgProgress(level, shards)
        }
    }

    fun onSaveWorldState(world: CombatWorldState) {
        viewModelScope.launch {
            val cpTitle = WorldRegionRegistry.findInteractable(world.kael.activeCheckpointId)?.title
                ?: world.currentRegion.displayName
            val snapshot = SaveGameSnapshot.fromWorld(
                world = world,
                checkpointName = cpTitle,
                playtimeSeconds = uiState.value.saveSummary.playtimeSeconds
            )
            saveRepository.saveSnapshot(snapshot)
            repository.syncSummaryFromSnapshot(snapshot)
            modalState.update { it.copy(loadedSnapshot = snapshot) }
        }
    }
}
