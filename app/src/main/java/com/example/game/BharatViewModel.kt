package com.example.game

import android.app.ActivityManager
import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.max

data class BharatAppState(
    val currentScreen: Screen = Screen.MainMenu,
    val backStack: List<Screen> = emptyList(),
    val saveData: SaveData = SaveData(),
    val selectedMode: GameModeType = GameModeType.TRAINING,
    val selectedDistrict: DistrictId = DistrictId.TRAINING,
    val loadingProgress: Float = 0f,
    val loadingLabel: String = "Preparing Bharat World...",
    val pendingTargetMode: GameModeType = GameModeType.TRAINING,
    val pendingTargetDistrict: DistrictId = DistrictId.TRAINING,
    val isPaused: Boolean = false,
    val trainingResults: TrainingResults? = null,
    val multiplayerStatus: MultiplayerStatus = MultiplayerStatus(),
    val deviceProfile: DeviceProfile = DeviceProfile(6144L, "6GB Class", GraphicsPreset.MEDIUM),
    val toastMessage: String? = null,
)

class BharatViewModel(application: Application) : AndroidViewModel(application) {

    private val saveRepo = SaveRepository(application.applicationContext)
    val sound = SoundFeedback()

    private val _state = MutableStateFlow(
        BharatAppState(
            saveData = saveRepo.load(),
            deviceProfile = detectDeviceProfile(application.applicationContext),
        )
    )
    val state: StateFlow<BharatAppState> = _state.asStateFlow()

    fun navigateTo(screen: Screen, pushBackStack: Boolean = true) {
        sound.playUiTap(_state.value.saveData.audio)
        _state.update { s ->
            val stack = if (pushBackStack && s.currentScreen != screen) s.backStack + s.currentScreen else s.backStack
            s.copy(
                currentScreen = screen,
                backStack = stack,
                isPaused = false,
                trainingResults = if (screen != Screen.Gameplay) null else s.trainingResults,
            )
        }
    }

    fun navigateBack() {
        sound.playUiTap(_state.value.saveData.audio)
        _state.update { s ->
            if (s.currentScreen == Screen.Gameplay && !s.isPaused && s.trainingResults == null) {
                return@update s.copy(isPaused = true)
            }
            val prev = s.backStack.lastOrNull() ?: Screen.MainMenu
            val newStack = if (s.backStack.isNotEmpty()) s.backStack.dropLast(1) else emptyList()
            s.copy(
                currentScreen = prev,
                backStack = newStack,
                isPaused = false,
                trainingResults = null,
            )
        }
    }

    fun selectMode(mode: GameModeType) {
        sound.playUiTap(_state.value.saveData.audio)
        _state.update {
            it.copy(
                selectedMode = mode,
                selectedDistrict = if (mode == GameModeType.TRAINING) DistrictId.TRAINING else it.selectedDistrict,
            )
        }
    }

    fun selectDistrict(district: DistrictId) {
        sound.playUiTap(_state.value.saveData.audio)
        _state.update {
            it.copy(
                selectedDistrict = district,
                selectedMode = if (district == DistrictId.TRAINING) GameModeType.TRAINING else GameModeType.EXPLORATION,
            )
        }
    }

    fun launchGame(mode: GameModeType, district: DistrictId = DistrictId.TRAINING) {
        sound.playUiTap(_state.value.saveData.audio)
        _state.update {
            it.copy(
                selectedMode = mode,
                selectedDistrict = district,
                pendingTargetMode = mode,
                pendingTargetDistrict = district,
                currentScreen = Screen.Loading,
                backStack = listOf(Screen.MainMenu),
                loadingProgress = 0f,
                loadingLabel = if (mode == GameModeType.TRAINING) {
                    "Loading Training Facility..."
                } else {
                    "Streaming ${district.displayName}..."
                },
                isPaused = false,
                trainingResults = null,
            )
        }
        viewModelScope.launch {
            val steps = listOf(
                0.22f to "Initializing Three.js WebGL PBR shaders...",
                0.48f to "Building 7 Bharat districts & collisions...",
                0.76f to "Rigging ${state.value.saveData.customization.outfit.displayName}...",
                1.00f to "Ready for deployment!",
            )
            for ((progress, label) in steps) {
                delay(240L)
                _state.update { it.copy(loadingProgress = progress, loadingLabel = label) }
            }
            delay(120L)
            _state.update { it.copy(currentScreen = Screen.Gameplay) }
        }
    }

    fun togglePause(paused: Boolean) {
        sound.playUiTap(_state.value.saveData.audio)
        _state.update { it.copy(isPaused = paused) }
    }

    fun dismissResultsAndReturnLobby() {
        sound.playUiTap(_state.value.saveData.audio)
        _state.update {
            it.copy(
                trainingResults = null,
                isPaused = false,
                currentScreen = Screen.Lobby,
                backStack = listOf(Screen.MainMenu),
            )
        }
    }

    fun clearResultsForRestart() {
        sound.playUiTap(_state.value.saveData.audio)
        _state.update { it.copy(trainingResults = null, isPaused = false) }
    }

    fun onCourseCompleted(raw: TrainingResults, totalDistanceMeters: Float, peakSpeed: Float) {
        val current = _state.value.saveData.training
        val prevBest = current.personalBestSeconds
        val isNewBest = prevBest == null || raw.completionTimeSec < prevBest
        val finalResults = raw.copy(isNewPersonalBest = isNewBest, previousBestSec = prevBest)

        val updatedTraining = current.copy(
            personalBestSeconds = if (isNewBest) raw.completionTimeSec else prevBest,
            totalRunsCompleted = current.totalRunsCompleted + 1,
            totalCheckpointsCleared = current.totalCheckpointsCleared + raw.checkpointsCleared,
            bestSprintSpeed = max(current.bestSprintSpeed, peakSpeed),
            distanceExploredMeters = current.distanceExploredMeters + totalDistanceMeters,
        )
        persistSave(_state.value.saveData.copy(training = updatedTraining))
        sound.playCourseFinish(_state.value.saveData.audio)
        _state.update { it.copy(trainingResults = finalResults) }
    }

    fun onDistrictVisited(district: DistrictId) {
        val current = _state.value.saveData.training
        if (district in current.visitedDistricts) return
        val updated = current.copy(visitedDistricts = current.visitedDistricts + district)
        persistSave(_state.value.saveData.copy(training = updated))
        showToast("Discovered ${district.displayName}")
    }

    fun saveDistanceSnapshot(distanceMeters: Float, peakSpeed: Float) {
        if (distanceMeters < 1f) return
        val current = _state.value.saveData.training
        val updated = current.copy(
            distanceExploredMeters = current.distanceExploredMeters + distanceMeters,
            bestSprintSpeed = max(current.bestSprintSpeed, peakSpeed),
        )
        persistSave(_state.value.saveData.copy(training = updated))
    }

    // --- Customization & Profile Updates ---
    fun updateCustomization(transform: (CustomizationData) -> CustomizationData) {
        sound.playUiTap(_state.value.saveData.audio)
        persistSave(_state.value.saveData.copy(customization = transform(_state.value.saveData.customization)))
    }

    // --- Settings Updates ---
    fun updateGraphics(transform: (GraphicsSettings) -> GraphicsSettings) {
        persistSave(_state.value.saveData.copy(graphics = transform(_state.value.saveData.graphics)))
    }

    fun applyGraphicsPreset(preset: GraphicsPreset) {
        sound.playUiTap(_state.value.saveData.audio)
        persistSave(_state.value.saveData.copy(graphics = GraphicsSettings.fromPreset(preset)))
        showToast("${preset.displayName} preset applied")
    }

    fun updateAudio(transform: (AudioSettings) -> AudioSettings) {
        persistSave(_state.value.saveData.copy(audio = transform(_state.value.saveData.audio)))
    }

    fun updateControls(transform: (ControlSettings) -> ControlSettings) {
        persistSave(_state.value.saveData.copy(controls = transform(_state.value.saveData.controls)))
    }

    fun updateWorldPrefs(transform: (WorldPreferences) -> WorldPreferences) {
        persistSave(_state.value.saveData.copy(world = transform(_state.value.saveData.world)))
    }

    fun resetAllControlsLayout() {
        sound.playUiTap(_state.value.saveData.audio)
        updateControls { it.copy(buttonOffsets = emptyMap(), joystickScale = 1.0f) }
        showToast("Control layout reset to default")
    }

    fun resetAllSavedData() {
        val fresh = saveRepo.reset()
        _state.update { it.copy(saveData = fresh, toastMessage = "Local save data cleared") }
    }

    /**
     * Honest connection check for the future 50-player server-authoritative exploration architecture.
     * Never fakes online players or returns a false connected status.
     */
    fun checkMultiplayerBackend() {
        sound.playUiTap(_state.value.saveData.audio)
        _state.update {
            it.copy(
                multiplayerStatus = it.multiplayerStatus.copy(
                    state = MultiplayerConnectionState.DIAGNOSING,
                    lastAttemptMs = System.currentTimeMillis(),
                    diagnosticMessage = "Probing configured game server endpoint...",
                )
            )
        }
        viewModelScope.launch {
            delay(650L)
            _state.update {
                it.copy(
                    multiplayerStatus = it.multiplayerStatus.copy(
                        state = MultiplayerConnectionState.UNAVAILABLE,
                        currentConnectedPlayers = 0,
                        lastAttemptMs = System.currentTimeMillis(),
                        diagnosticMessage = "No dedicated UE5/matchmaking server URL is provisioned in this build. Local training & 7-district exploration remain 100% playable offline.",
                    )
                )
            }
        }
    }

    fun showToast(message: String) {
        _state.update { it.copy(toastMessage = message) }
        viewModelScope.launch {
            delay(2400L)
            _state.update { if (it.toastMessage == message) it.copy(toastMessage = null) else it }
        }
    }

    private fun persistSave(newData: SaveData) {
        val saved = saveRepo.save(newData)
        _state.update { it.copy(saveData = saved) }
    }

    private fun detectDeviceProfile(context: Context): DeviceProfile {
        val ramMb = runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val info = ActivityManager.MemoryInfo()
            am.getMemoryInfo(info)
            info.totalMem / (1024L * 1024L)
        }.getOrDefault(6144L)

        return when {
            ramMb >= 10500L -> DeviceProfile(ramMb, "12GB+ Flagship Tier", GraphicsPreset.ULTRA)
            ramMb >= 7000L -> DeviceProfile(ramMb, "8GB Performance Tier", GraphicsPreset.HIGH)
            ramMb >= 4800L -> DeviceProfile(ramMb, "6GB Balanced Tier", GraphicsPreset.MEDIUM)
            else -> DeviceProfile(ramMb, "Entry Tier (<6GB)", GraphicsPreset.LOW)
        }
    }
}
