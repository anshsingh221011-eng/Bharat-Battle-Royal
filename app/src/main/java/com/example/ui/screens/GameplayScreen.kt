package com.example.ui.screens

import android.view.KeyEvent as AndroidKeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VerticalAlignTop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.BharatAppState
import com.example.game.CharacterController
import com.example.game.ControlButtonId
import com.example.game.ControlOffset
import com.example.game.DistrictId
import com.example.game.EmoteType
import com.example.game.GameModeType
import com.example.game.GameplayHudSnapshot
import com.example.game.LayoutPreset
import com.example.game.MovementState
import com.example.game.SoundFeedback
import com.example.game.TrainingResults
import com.example.game.WeatherMode
import com.example.game.WorldPreferences
import com.example.game.medalForTrainingTime
import com.example.game.toComposeColor
import androidx.compose.runtime.mutableFloatStateOf
import kotlinx.coroutines.delay
import com.example.game.engine.BharatThreeController
import com.example.game.engine.BharatThreeWebView
import com.example.ui.components.BharatMiniMap
import com.example.ui.components.GlassCard
import com.example.ui.components.PrimarySaffronButton
import com.example.ui.components.StatusPill
import com.example.ui.components.VirtualJoystick
import com.example.ui.components.formatTimeSeconds
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.HudGlass
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MarigoldGold
import com.example.ui.theme.MistText
import com.example.ui.theme.PeacockTeal
import com.example.ui.theme.SaffronBlaze
import com.example.ui.theme.VoidObsidian
import kotlin.math.roundToInt

@Composable
fun GameplayScreen(
    state: BharatAppState,
    sound: SoundFeedback,
    onPauseToggle: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onExitToLobby: () -> Unit,
    onDistrictVisited: (DistrictId) -> Unit,
    onCourseCompleted: (TrainingResults, Float, Float) -> Unit,
    onSaveDistance: (Float, Float) -> Unit,
    onClearResults: () -> Unit,
    onUpdateWorldPrefs: ((WorldPreferences) -> WorldPreferences) -> Unit,
) {
    BackHandler {
        if (state.isPaused) onPauseToggle(false) else onPauseToggle(true)
    }

    val mode = state.pendingTargetMode
    val startDistrict = state.pendingTargetDistrict
    val threeController = remember(mode, startDistrict) { BharatThreeController() }
    var hud by remember {
        mutableStateOf(
            GameplayHudSnapshot(
                x = startDistrict.spawnX,
                y = startDistrict.spawnY,
                z = startDistrict.spawnZ,
                yawDeg = startDistrict.spawnYawDeg,
                currentDistrict = startDistrict,
            )
        )
    }
    var trackedDistance by remember { mutableFloatStateOf(0f) }
    var trackedPeakSpeed by remember { mutableFloatStateOf(0f) }
    var moveX by remember { mutableFloatStateOf(0f) }
    var moveY by remember { mutableFloatStateOf(0f) }
    var sprintToggled by remember { mutableStateOf(false) }
    var crouchToggled by remember { mutableStateOf(false) }
    var showEmoteWheel by remember { mutableStateOf(false) }
    var showDistrictBar by remember { mutableStateOf(false) }
    var webError by remember { mutableStateOf<String?>(null) }
    var npcGreetingBanner by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(npcGreetingBanner) {
        if (npcGreetingBanner != null) {
            delay(3200L)
            npcGreetingBanner = null
        }
    }

    // Sync live settings & pause state into Three.js engine
    LaunchedEffect(threeController, state.saveData, state.isPaused, state.trainingResults) {
        threeController.applyState(
            customization = state.saveData.customization,
            graphics = state.saveData.graphics,
            world = state.saveData.world,
            controls = state.saveData.controls,
        )
        threeController.setPaused(state.isPaused || state.trainingResults != null)
    }
    LaunchedEffect(threeController, moveX, moveY, sprintToggled, crouchToggled) {
        threeController.setInput(moveX, moveY, sprintToggled, crouchToggled)
    }

    DisposableEffect(threeController) {
        onDispose {
            onSaveDistance(trackedDistance, trackedPeakSpeed)
        }
    }

    val controls = state.saveData.controls
    val isTablet = controls.layoutPreset == LayoutPreset.TABLET
    val joySize = (if (isTablet) 144f else 122f) * controls.joystickScale

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidObsidian)
            .onPreviewKeyEvent { keyEvent ->
                val native = keyEvent.nativeKeyEvent
                val down = native.action == AndroidKeyEvent.ACTION_DOWN
                val up = native.action == AndroidKeyEvent.ACTION_UP
                if (!down && !up) return@onPreviewKeyEvent false
                when (native.keyCode) {
                    AndroidKeyEvent.KEYCODE_W, AndroidKeyEvent.KEYCODE_DPAD_UP -> {
                        moveY = if (down) 1f else 0f; true
                    }
                    AndroidKeyEvent.KEYCODE_S, AndroidKeyEvent.KEYCODE_DPAD_DOWN -> {
                        moveY = if (down) -1f else 0f; true
                    }
                    AndroidKeyEvent.KEYCODE_A, AndroidKeyEvent.KEYCODE_DPAD_LEFT -> {
                        moveX = if (down) -1f else 0f; true
                    }
                    AndroidKeyEvent.KEYCODE_D, AndroidKeyEvent.KEYCODE_DPAD_RIGHT -> {
                        moveX = if (down) 1f else 0f; true
                    }
                    AndroidKeyEvent.KEYCODE_SHIFT_LEFT, AndroidKeyEvent.KEYCODE_SHIFT_RIGHT -> {
                        sprintToggled = down; true
                    }
                    AndroidKeyEvent.KEYCODE_SPACE -> {
                        if (down) threeController.jump(); true
                    }
                    AndroidKeyEvent.KEYCODE_C -> {
                        if (down) crouchToggled = !crouchToggled; true
                    }
                    AndroidKeyEvent.KEYCODE_E -> {
                        if (down) threeController.vault(); true
                    }
                    AndroidKeyEvent.KEYCODE_B -> {
                        if (down) threeController.playEmote(state.saveData.customization.favoriteEmote); true
                    }
                    AndroidKeyEvent.KEYCODE_ESCAPE -> {
                        if (down) onPauseToggle(!state.isPaused); true
                    }
                    else -> false
                }
            },
    ) {
        // Full-Screen Live Three.js WebGL 3D Viewport
        BharatThreeWebView(
            controller = threeController,
            mode = "play",
            gameMode = mode,
            startDistrict = startDistrict,
            onReady = {
                threeController.applyState(
                    customization = state.saveData.customization,
                    graphics = state.saveData.graphics,
                    world = state.saveData.world,
                    controls = state.saveData.controls,
                )
                threeController.setPaused(state.isPaused || state.trainingResults != null)
            },
            onTelemetry = { snap, dist, peak ->
                hud = snap
                trackedDistance = dist
                trackedPeakSpeed = peak
            },
            onCheckpoint = { sound.playCheckpoint(state.saveData.audio) },
            onCourseComplete = { res, dist, peak ->
                trackedDistance = dist
                trackedPeakSpeed = peak
                onCourseCompleted(res, dist, peak)
            },
            onDistrictEnter = { d -> onDistrictVisited(d) },
            onAction = { act ->
                when (act) {
                    MovementState.JUMP -> sound.playJump(state.saveData.audio)
                    MovementState.LAND -> sound.playLand(state.saveData.audio)
                    MovementState.VAULT, MovementState.CLIMB -> sound.playVault(state.saveData.audio)
                    MovementState.SLIDE -> sound.playSlide(state.saveData.audio)
                    else -> {}
                }
            },
            onFootstep = { surface -> sound.playFootstep(surface, state.saveData.audio) },
            onNpcGreet = { msg -> npcGreetingBanner = msg },
            onError = { err -> webError = err },
            modifier = Modifier.fillMaxSize(),
        )

        if (webError != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .background(Color(0xDD080E1A), RoundedCornerShape(14.dp))
                    .padding(16.dp),
            ) {
                Text(text = webError ?: "", style = MaterialTheme.typography.bodySmall, color = MarigoldGold)
            }
        }

        // ------------------------------------------------------------------
        // TOP HUD BAR: District + Minimap + Course Timer + FPS + Actions
        // ------------------------------------------------------------------
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                // Left: Mini-map & District badge
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    BharatMiniMap(
                        playerX = hud.x,
                        playerZ = hud.z,
                        playerYawDeg = hud.yawDeg,
                        activeCheckpointIndex = hud.activeCheckpointIndex,
                        showCheckpoints = mode == GameModeType.TRAINING,
                        modifier = Modifier.size(if (isTablet) 118.dp else 94.dp).clickable {
                            showDistrictBar = !showDistrictBar
                        },
                    )
                    StatusPill(
                        text = hud.currentDistrict.shortName.uppercase(),
                        dotColor = PeacockTeal,
                    )
                }

                // Center: Training Checkpoint Timer
                if (mode == GameModeType.TRAINING) {
                    GlassCard(borderColor = PeacockTeal.copy(alpha = 0.65f)) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = formatTimeSeconds(hud.courseTimerSec),
                                style = MaterialTheme.typography.headlineMedium,
                                color = IvoryText,
                            )
                            Text(
                                text = "CP ${hud.activeCheckpointIndex.coerceAtMost(hud.totalCheckpoints)} / ${hud.totalCheckpoints}",
                                style = MaterialTheme.typography.labelSmall,
                                color = PeacockTeal,
                            )
                        }
                    }
                }

                // Right: FPS telemetry, weather cycle, restart, pause
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(color = HudGlass, shape = CircleShape, border = BorderStroke(1.dp, BorderSteel)) {
                            IconButton(
                                onClick = {
                                    val next = WeatherMode.entries[(state.saveData.world.weatherMode.ordinal + 1) % WeatherMode.entries.size]
                                    onUpdateWorldPrefs { it.copy(weatherMode = next) }
                                },
                                modifier = Modifier.testTag("hud_weather_button"),
                            ) {
                                Icon(Icons.Filled.WbSunny, contentDescription = "Cycle weather", tint = MarigoldGold)
                            }
                        }
                        if (mode == GameModeType.TRAINING) {
                            Surface(color = HudGlass, shape = CircleShape, border = BorderStroke(1.dp, BorderSteel)) {
                                IconButton(
                                    onClick = {
                                        threeController.restartCourse()
                                        onClearResults()
                                    },
                                    modifier = Modifier.testTag("hud_restart_button"),
                                ) {
                                    Icon(Icons.Filled.RestartAlt, contentDescription = stringResource(R.string.cd_restart), tint = IvoryText)
                                }
                            }
                        }
                        Surface(color = HudGlass, shape = CircleShape, border = BorderStroke(1.dp, BorderSteel)) {
                            IconButton(
                                onClick = { onPauseToggle(true) },
                                modifier = Modifier.testTag("hud_pause_button"),
                            ) {
                                Icon(Icons.Filled.Pause, contentDescription = stringResource(R.string.cd_pause), tint = IvoryText)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (state.saveData.world.showFpsCounter) {
                            StatusPill(
                                text = "${hud.fps} FPS",
                                dotColor = if (hud.fps >= 45) PeacockTeal else MarigoldGold,
                                modifier = Modifier
                                    .clickable { threeController.toggleDiagnostics() }
                                    .testTag("hud_diag_toggle"),
                            )
                        }
                        StatusPill(text = hud.movementState.label, dotColor = SaffronBlaze)
                    }
                }
            }

            // Fast-travel District Bar (toggled by tapping mini-map!)
            AnimatedVisibility(visible = showDistrictBar) {
                LazyRow(
                    modifier = Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(DistrictId.entries) { d ->
                        Surface(
                            color = if (hud.currentDistrict == d) SaffronBlaze else HudGlass,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, BorderSteel),
                            modifier = Modifier.clickable {
                                threeController.teleport(d)
                                showDistrictBar = false
                            },
                        ) {
                            Text(
                                text = d.shortName,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (hud.currentDistrict == d) VoidObsidian else IvoryText,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }

            // Tutorial / contextual prompt strip or active NPC greeting
            val bannerText = npcGreetingBanner ?: hud.tutorialPrompt
            if (npcGreetingBanner != null || state.saveData.world.showTutorialTips) {
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .background(if (npcGreetingBanner != null) Color(0xCC0D2B2C) else Color(0x99080E1A), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = bannerText,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (npcGreetingBanner != null) PeacockTeal else IvoryText,
                        maxLines = 1,
                    )
                }
            }
        }

        // ------------------------------------------------------------------
        // BOTTOM TOUCH CONTROLS: Joystick + Stamina + Customizable Action Buttons
        // ------------------------------------------------------------------
        Box(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(bottom = 18.dp, start = 18.dp, end = 18.dp),
        ) {
            // Left: Virtual Joystick + Stamina Bar
            Column(
                modifier = Modifier.align(Alignment.BottomStart),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                LinearProgressIndicator(
                    progress = { hud.stamina },
                    color = if (hud.stamina > 0.25f) PeacockTeal else SaffronBlaze,
                    trackColor = Color(0x66000000),
                    modifier = Modifier.width(88.dp).height(5.dp).clip(RoundedCornerShape(3.dp)),
                )
                Spacer(Modifier.height(8.dp))
                VirtualJoystick(
                    size = joySize.dp,
                    onMove = { mx, my ->
                        moveX = mx
                        moveY = my
                    },
                )
            }

            // Right: Customizable Action Buttons respecting saved HUD offsets & scales
            ActionCircleButton(
                id = ControlButtonId.JUMP,
                savedOffset = controls.buttonOffsets[ControlButtonId.JUMP],
                baseOffsetX = -10f, baseOffsetY = -14f,
                icon = Icons.Filled.ArrowUpward,
                label = "JUMP",
                tint = SaffronBlaze,
                active = !hud.grounded,
                onClick = { threeController.jump() },
                modifier = Modifier.align(Alignment.BottomEnd).testTag("hud_jump_button"),
            )
            ActionCircleButton(
                id = ControlButtonId.CROUCH,
                savedOffset = controls.buttonOffsets[ControlButtonId.CROUCH],
                baseOffsetX = -88f, baseOffsetY = -6f,
                icon = Icons.Filled.KeyboardArrowDown,
                label = if (hud.speed > 5.8f) "SLIDE" else "CROUCH",
                tint = PeacockTeal,
                active = crouchToggled || hud.movementState == MovementState.SLIDE,
                onClick = { crouchToggled = !crouchToggled },
                modifier = Modifier.align(Alignment.BottomEnd).testTag("hud_crouch_button"),
            )
            ActionCircleButton(
                id = ControlButtonId.VAULT,
                savedOffset = controls.buttonOffsets[ControlButtonId.VAULT],
                baseOffsetX = -76f, baseOffsetY = -82f,
                icon = Icons.Filled.VerticalAlignTop,
                label = hud.contextualAction ?: "VAULT",
                tint = if (hud.contextualAction != null) MarigoldGold else MistText,
                active = hud.contextualAction != null,
                onClick = { threeController.vault() },
                modifier = Modifier.align(Alignment.BottomEnd).testTag("hud_vault_button"),
            )
            ActionCircleButton(
                id = ControlButtonId.SPRINT,
                savedOffset = controls.buttonOffsets[ControlButtonId.SPRINT],
                baseOffsetX = -12f, baseOffsetY = -94f,
                icon = Icons.Filled.Bolt,
                label = "SPRINT",
                tint = SaffronBlaze,
                active = sprintToggled,
                onClick = { sprintToggled = !sprintToggled },
                modifier = Modifier.align(Alignment.BottomEnd).testTag("hud_sprint_button"),
            )
            ActionCircleButton(
                id = ControlButtonId.EMOTE,
                savedOffset = controls.buttonOffsets[ControlButtonId.EMOTE],
                baseOffsetX = -146f, baseOffsetY = -6f,
                icon = Icons.Filled.EmojiEmotions,
                label = "EMOTE",
                tint = MarigoldGold,
                active = showEmoteWheel,
                onClick = { showEmoteWheel = !showEmoteWheel },
                modifier = Modifier.align(Alignment.BottomEnd).testTag("hud_emote_button"),
            )

            // Emote Picker Strip
            AnimatedVisibility(
                visible = showEmoteWheel,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 110.dp),
            ) {
                GlassCard(borderColor = MarigoldGold.copy(alpha = 0.7f)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        EmoteType.entries.forEach { emote ->
                            Surface(
                                color = Color(0x33FFFFFF),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.clickable {
                                    threeController.playEmote(emote)
                                    showEmoteWheel = false
                                },
                            ) {
                                Text(
                                    emote.displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = IvoryText,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // ------------------------------------------------------------------
        // PAUSE OVERLAY
        // ------------------------------------------------------------------
        if (state.isPaused) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color(0xBB080E1A)),
                contentAlignment = Alignment.Center,
            ) {
                GlassCard(
                    borderColor = SaffronBlaze.copy(alpha = 0.65f),
                    modifier = Modifier.width(300.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("PAUSED", style = MaterialTheme.typography.displayMedium, color = IvoryText)
                        Text(hud.currentDistrict.displayName, style = MaterialTheme.typography.bodySmall, color = MistText)
                        Spacer(Modifier.height(4.dp))
                        PrimarySaffronButton(
                            text = "Resume",
                            icon = Icons.Filled.PlayArrow,
                            onClick = { onPauseToggle(false) },
                            modifier = Modifier.fillMaxWidth().testTag("pause_resume_button"),
                        )
                        OutlinedButton(
                            onClick = {
                                threeController.restartCourse()
                                onPauseToggle(false)
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Icon(Icons.Filled.RestartAlt, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Restart Course")
                        }
                        OutlinedButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Icon(Icons.Filled.Settings, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Settings")
                        }
                        OutlinedButton(
                            onClick = onExitToLobby,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_exit_button"),
                        ) {
                            Icon(Icons.Filled.Explore, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Return to Lobby")
                        }
                    }
                }
            }
        }

        // ------------------------------------------------------------------
        // TRAINING RESULTS OVERLAY
        // ------------------------------------------------------------------
        val results = state.trainingResults
        if (results != null) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color(0xCC080E1A)),
                contentAlignment = Alignment.Center,
            ) {
                GlassCard(
                    borderColor = PeacockTeal,
                    modifier = Modifier.width(320.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = MarigoldGold, modifier = Modifier.size(44.dp))
                        Text("COURSE COMPLETE", style = MaterialTheme.typography.headlineLarge, color = IvoryText)
                        medalForTrainingTime(results.completionTimeSec)?.let { medal ->
                            StatusPill(text = medal.displayName.uppercase(), dotColor = medal.badgeHex.toComposeColor())
                        }
                        if (results.isNewPersonalBest) {
                            StatusPill(text = "NEW PERSONAL BEST!", dotColor = MarigoldGold)
                        }
                        Text(
                            text = formatTimeSeconds(results.completionTimeSec),
                            style = MaterialTheme.typography.displayMedium,
                            color = PeacockTeal,
                        )
                        Text(
                            text = "Checkpoints ${results.checkpointsCleared}/${results.totalCheckpoints} • Avg %.1f m/s".format(results.averageSpeed),
                            style = MaterialTheme.typography.bodySmall,
                            color = MistText,
                        )
                        Spacer(Modifier.height(6.dp))
                        PrimarySaffronButton(
                            text = "Run Again",
                            icon = Icons.Filled.RestartAlt,
                            onClick = {
                                threeController.restartCourse()
                                onClearResults()
                            },
                            modifier = Modifier.fillMaxWidth().testTag("results_retry_button"),
                        )
                        Button(
                            onClick = onExitToLobby,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("results_lobby_button"),
                        ) {
                            Text("Back to Lobby")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionCircleButton(
    id: ControlButtonId,
    savedOffset: ControlOffset?,
    baseOffsetX: Float,
    baseOffsetY: Float,
    icon: ImageVector,
    label: String,
    tint: Color,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val offX = baseOffsetX + (savedOffset?.offsetXDp ?: 0f)
    val offY = baseOffsetY + (savedOffset?.offsetYDp ?: 0f)
    val scale = (savedOffset?.scale ?: 1.0f).coerceIn(0.75f, 1.45f)
    val diameter = (60f * scale).dp

    Surface(
        color = if (active) tint.copy(alpha = 0.85f) else HudGlass,
        shape = CircleShape,
        border = BorderStroke(1.5.dp, if (active) IvoryText else tint.copy(alpha = 0.7f)),
        modifier = modifier
            .offset(x = offX.dp, y = offY.dp)
            .size(diameter.coerceAtLeast(48.dp))
            .clip(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = id.label,
                tint = if (active) VoidObsidian else IvoryText,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) VoidObsidian else MistText,
                maxLines = 1,
            )
        }
    }
}
