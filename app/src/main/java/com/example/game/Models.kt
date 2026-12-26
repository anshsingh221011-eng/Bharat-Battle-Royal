package com.example.game

import androidx.compose.ui.graphics.Color

enum class Screen {
    MainMenu,
    Lobby,
    Character,
    Profile,
    Friends,
    Settings,
    ControlEditor,
    Loading,
    Gameplay,
}

enum class GameModeType(val title: String, val subtitle: String) {
    TRAINING("Parkour Training", "6-checkpoint sprint, jump, slide, vault & climb course"),
    EXPLORATION("Bharat Open World", "Explore 7 original Indian-inspired districts freely"),
}

enum class DistrictId(
    val displayName: String,
    val shortName: String,
    val tagline: String,
    val accentHex: Long,
    val spawnX: Float,
    val spawnY: Float,
    val spawnZ: Float,
    val spawnYawDeg: Float,
    val centerX: Float,
    val centerZ: Float,
    val radius: Float,
) {
    TRAINING(
        displayName = "Training Arena",
        shortName = "Training",
        tagline = "Sprint, vault, climb, slide & parkour course",
        accentHex = 0xFFFF7A18,
        spawnX = 0f,
        spawnY = 0f,
        spawnZ = 18f,
        spawnYawDeg = 0f,
        centerX = 0f,
        centerZ = 0f,
        radius = 30f,
    ),
    BANARAS(
        displayName = "Banaras Riverfront",
        shortName = "Banaras",
        tagline = "Stepped ghats, temple shikharas & swimmable river",
        accentHex = 0xFFFFB74D,
        spawnX = -66f,
        spawnY = 0f,
        spawnZ = 34f,
        spawnYawDeg = -70f,
        centerX = -65f,
        centerZ = 20f,
        radius = 32f,
    ),
    METRO(
        displayName = "Modern Tech City",
        shortName = "Metro",
        tagline = "Glass towers, skybridge & elevated plaza",
        accentHex = 0xFF00D1B2,
        spawnX = 48f,
        spawnY = 0f,
        spawnZ = 10f,
        spawnYawDeg = -90f,
        centerX = 68f,
        centerZ = 8f,
        radius = 32f,
    ),
    VILLAGE(
        displayName = "Traditional Gaon",
        shortName = "Village",
        tagline = "Terracotta cottages, courtyard well & banyan shade",
        accentHex = 0xFFD98245,
        spawnX = -52f,
        spawnY = 0f,
        spawnZ = -48f,
        spawnYawDeg = 45f,
        centerX = -62f,
        centerZ = -60f,
        radius = 28f,
    ),
    RAILWAY(
        displayName = "Junction Railway",
        shortName = "Railway",
        tagline = "Red-brick canopy, twin tracks & vaultable coaches",
        accentHex = 0xFFFF5C5C,
        spawnX = 48f,
        spawnY = 0f,
        spawnZ = -46f,
        spawnYawDeg = -90f,
        centerX = 62f,
        centerZ = -60f,
        radius = 30f,
    ),
    INDUSTRIAL(
        displayName = "Industrial Depot",
        shortName = "Depot",
        tagline = "Warehouses, water silos & container parkour",
        accentHex = 0xFF6EA8FE,
        spawnX = 0f,
        spawnY = 0f,
        spawnZ = -58f,
        spawnYawDeg = 180f,
        centerX = 0f,
        centerZ = -78f,
        radius = 28f,
    ),
    FOREST(
        displayName = "Aravalli Hills",
        shortName = "Forest",
        tagline = "Terraced green ridges, watchtower & dirt trails",
        accentHex = 0xFF2ED573,
        spawnX = -6f,
        spawnY = 0f,
        spawnZ = 56f,
        spawnYawDeg = 0f,
        centerX = 0f,
        centerZ = 78f,
        radius = 30f,
    ),
    MARKET(
        displayName = "Heritage Bazaar",
        shortName = "Bazaar",
        tagline = "Striped market stalls, balconies & rooftop tanks",
        accentHex = 0xFFFF66B2,
        spawnX = 28f,
        spawnY = 0f,
        spawnZ = 42f,
        spawnYawDeg = 135f,
        centerX = 40f,
        centerZ = 58f,
        radius = 24f,
    ),
}

enum class MovementState(val label: String) {
    IDLE("IDLE"),
    WALK("WALK"),
    RUN("RUN"),
    SPRINT("SPRINT"),
    JUMP("JUMP"),
    FALL("FALL"),
    LAND("LAND"),
    CROUCH("CROUCH"),
    SLIDE("SLIDE"),
    VAULT("VAULT"),
    CLIMB("CLIMB"),
    SWIM("SWIM"),
    EMOTE("EMOTE"),
}

enum class EmoteType(val displayName: String, val durationSec: Float) {
    NAMASTE("Namaste", 2.2f),
    WAVE("Wave", 2.0f),
    VICTORY("Victory", 2.1f),
    FLEX("Power Flex", 2.0f),
    MEDITATE("Focus Sit", 3.0f),
}

enum class OutfitId(
    val displayName: String,
    val subtitle: String,
    val torsoColor: Int,
    val pantsColor: Int,
    val trimColor: Int,
) {
    BANARAS_STRIDER("Banaras Strider", "Saffron tactical kurta", 0xFFFF7A18.toInt(), 0xFF1F2B3E.toInt(), 0xFFFFC247.toInt()),
    METRO_RUNNER("Metro Cyber", "Teal & carbon urban rig", 0xFF00B89E.toInt(), 0xFF121826.toInt(), 0xFF8CF5E5.toInt()),
    DESERT_SCOUT("Thar Scout", "Sandstone expedition weave", 0xFFD99A52.toInt(), 0xFF3E352B.toInt(), 0xFFF5E6C8.toInt()),
    MONSOON_RANGER("Monsoon Ranger", "Emerald hill jacket", 0xFF28A96B.toInt(), 0xFF1B2B29.toInt(), 0xFF88F5B5.toInt()),
    ROYAL_HERITAGE("Jaipur Royal", "Deep crimson & gold trim", 0xFFB82948.toInt(), 0xFF1E1C2A.toInt(), 0xFFFFC857.toInt()),
}

enum class AccentColorId(val displayName: String, val argb: Int) {
    SAFFRON("Saffron", 0xFFFF7A18.toInt()),
    PEACOCK("Peacock", 0xFF00D1B2.toInt()),
    MARIGOLD("Marigold", 0xFFFFC247.toInt()),
    LOTUS("Lotus", 0xFFFF5E9A.toInt()),
    SKY("Indigo Sky", 0xFF5DA9FF.toInt()),
}

enum class HeadgearId(val displayName: String) {
    NONE("Classic"),
    VISOR("Tactical Visor"),
    TURBAN("Heritage Pagri"),
    CAP("Metro Cap"),
    BANDANA("Parkour Bandana"),
}

enum class WeatherMode(val displayName: String) {
    CLEAR("Golden Clear"),
    DUSK("Evening Dusk"),
    MIST("Morning Mist"),
    MONSOON("Monsoon Rain"),
}

enum class GraphicsPreset(
    val displayName: String,
    val resolutionScale: Float,
    val fpsLimit: Int,
    val shadowQuality: Int,
    val textureQuality: Int,
    val effectsQuality: Int,
    val viewDistance: Float,
    val dynamicResolution: Boolean,
    val ramAdvice: String,
) {
    LOW("Low", 0.70f, 30, 0, 0, 0, 90f, true, "Optimized for 6GB RAM / battery saver"),
    MEDIUM("Medium", 0.85f, 60, 1, 1, 1, 130f, true, "Balanced for 6GB–8GB RAM Android devices"),
    HIGH("High", 1.0f, 60, 2, 2, 2, 175f, false, "Crisp visuals for 8GB–12GB RAM phones"),
    ULTRA("Ultra", 1.0f, 120, 3, 3, 3, 230f, false, "Max range for 12GB flagship & PC (up to 120 FPS)"),
}

enum class LayoutPreset(val displayName: String) {
    PHONE("Phone Compact"),
    TABLET("Tablet Wide"),
}

enum class ControlButtonId(val label: String) {
    JUMP("Jump"),
    CROUCH("Slide / Crouch"),
    SPRINT("Sprint"),
    VAULT("Vault / Climb"),
    EMOTE("Emote"),
}

data class ControlOffset(
    val offsetXDp: Float = 0f,
    val offsetYDp: Float = 0f,
    val scale: Float = 1.0f,
)

data class GraphicsSettings(
    val preset: GraphicsPreset = GraphicsPreset.MEDIUM,
    val resolutionScale: Float = 0.85f,
    val fpsLimit: Int = 60,
    val shadowQuality: Int = 1, // 0..3
    val textureQuality: Int = 1, // 0..3
    val effectsQuality: Int = 1, // 0..3
    val viewDistance: Float = 130f,
    val dynamicResolution: Boolean = true,
) {
    companion object {
        fun fromPreset(preset: GraphicsPreset) = GraphicsSettings(
            preset = preset,
            resolutionScale = preset.resolutionScale,
            fpsLimit = preset.fpsLimit,
            shadowQuality = preset.shadowQuality,
            textureQuality = preset.textureQuality,
            effectsQuality = preset.effectsQuality,
            viewDistance = preset.viewDistance,
            dynamicResolution = preset.dynamicResolution,
        )
    }
}

data class AudioSettings(
    val masterVolume: Float = 0.8f,
    val sfxVolume: Float = 0.85f,
    val ambientVolume: Float = 0.55f,
    val muted: Boolean = false,
)

data class ControlSettings(
    val layoutPreset: LayoutPreset = LayoutPreset.PHONE,
    val cameraSensitivity: Float = 1.0f,
    val invertY: Boolean = false,
    val joystickScale: Float = 1.0f,
    val buttonOffsets: Map<ControlButtonId, ControlOffset> = emptyMap(),
)

data class CustomizationData(
    val callsign: String = "YATRI-01",
    val outfit: OutfitId = OutfitId.BANARAS_STRIDER,
    val accentColor: AccentColorId = AccentColorId.SAFFRON,
    val headgear: HeadgearId = HeadgearId.VISOR,
    val favoriteEmote: EmoteType = EmoteType.NAMASTE,
)

data class TrainingProgress(
    val personalBestSeconds: Float? = null,
    val totalRunsCompleted: Int = 0,
    val totalCheckpointsCleared: Int = 0,
    val bestSprintSpeed: Float = 0f,
    val distanceExploredMeters: Float = 0f,
    val visitedDistricts: Set<DistrictId> = setOf(DistrictId.TRAINING),
)

data class WorldPreferences(
    val timeOfDayHours: Float = 16.8f, // golden hour
    val weatherMode: WeatherMode = WeatherMode.CLEAR,
    val showTutorialTips: Boolean = true,
    val showFpsCounter: Boolean = true,
    val crowdDensity: Int = 2, // 0=Off, 1=Low, 2=Med, 3=High
)

enum class TrainingMedal(val displayName: String, val badgeHex: Long) {
    GOLD("Gold Medal", 0xFFFFC247),
    SILVER("Silver Medal", 0xFFD0D9E8),
    BRONZE("Bronze Medal", 0xFFD98245),
    FINISHER("Course Finisher", 0xFF00D1B2),
}

fun medalForTrainingTime(seconds: Float?): TrainingMedal? {
    if (seconds == null || seconds <= 0f) return null
    return when {
        seconds <= 22f -> TrainingMedal.GOLD
        seconds <= 35f -> TrainingMedal.SILVER
        seconds <= 55f -> TrainingMedal.BRONZE
        else -> TrainingMedal.FINISHER
    }
}

data class SaveData(
    val graphics: GraphicsSettings = GraphicsSettings(),
    val audio: AudioSettings = AudioSettings(),
    val controls: ControlSettings = ControlSettings(),
    val customization: CustomizationData = CustomizationData(),
    val training: TrainingProgress = TrainingProgress(),
    val world: WorldPreferences = WorldPreferences(),
    val lastSavedTimestampMs: Long = 0L,
)

enum class MultiplayerConnectionState(val label: String) {
    OFFLINE("Offline (Local Mode)"),
    DIAGNOSING("Checking Endpoint..."),
    UNAVAILABLE("Server Not Configured"),
    RETRY_WAIT("Retry Scheduled"),
}

data class MultiplayerStatus(
    val state: MultiplayerConnectionState = MultiplayerConnectionState.OFFLINE,
    val maxPlayersTarget: Int = 50,
    val currentConnectedPlayers: Int = 0,
    val partyCode: String = "BHR-LOCAL-01",
    val lastAttemptMs: Long? = null,
    val diagnosticMessage: String = "Dedicated 50-player authoritative server endpoint is not configured in this build. Local training and exploration remain fully playable.",
)

data class DeviceProfile(
    val totalRamMb: Long,
    val tierLabel: String,
    val recommendedPreset: GraphicsPreset,
)

data class TrainingResults(
    val completionTimeSec: Float,
    val checkpointsCleared: Int,
    val totalCheckpoints: Int,
    val isNewPersonalBest: Boolean,
    val previousBestSec: Float?,
    val averageSpeed: Float,
)

data class GameplayHudSnapshot(
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 18f,
    val yawDeg: Float = 0f,
    val speed: Float = 0f,
    val stamina: Float = 1f,
    val movementState: MovementState = MovementState.IDLE,
    val activeEmote: EmoteType? = null,
    val currentDistrict: DistrictId = DistrictId.TRAINING,
    val activeCheckpointIndex: Int = 0,
    val totalCheckpoints: Int = 6,
    val courseTimerSec: Float = 0f,
    val courseStarted: Boolean = false,
    val courseCompleted: Boolean = false,
    val contextualAction: String? = null,
    val tutorialPrompt: String = "Drag left joystick to move • Swipe right side to orbit camera",
    val fps: Int = 0,
    val inWater: Boolean = false,
    val grounded: Boolean = true,
    val nearbyNpcRole: String? = null,
)

fun Int.toComposeColor(): Color = Color(this)
fun Long.toComposeColor(): Color = Color(this)
