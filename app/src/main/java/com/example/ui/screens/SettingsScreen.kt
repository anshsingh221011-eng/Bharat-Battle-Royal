package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.game.AudioSettings
import com.example.game.BharatAppState
import com.example.game.ControlSettings
import com.example.game.GraphicsPreset
import com.example.game.GraphicsSettings
import com.example.game.LayoutPreset
import com.example.game.WeatherMode
import com.example.game.WorldPreferences
import com.example.ui.components.BharatTopBar
import com.example.ui.components.GlassCard
import com.example.ui.theme.DeepIndigo
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MistText
import com.example.ui.theme.PeacockTeal
import com.example.ui.theme.SaffronBlaze
import com.example.ui.theme.SindoorRed
import com.example.ui.theme.VoidObsidian

@Composable
fun SettingsScreen(
    state: BharatAppState,
    onBack: () -> Unit,
    onApplyPreset: (GraphicsPreset) -> Unit,
    onUpdateGraphics: ((GraphicsSettings) -> GraphicsSettings) -> Unit,
    onUpdateAudio: ((AudioSettings) -> AudioSettings) -> Unit,
    onUpdateControls: ((ControlSettings) -> ControlSettings) -> Unit,
    onUpdateWorldPrefs: ((WorldPreferences) -> WorldPreferences) -> Unit,
    onOpenControlEditor: () -> Unit,
    onResetData: () -> Unit,
) {
    BackHandler(onBack = onBack)

    var selectedTab by remember { mutableIntStateOf(0) }
    var showResetConfirm by remember { mutableStateOf(false) }
    val tabs = listOf("Graphics", "Controls", "Audio", "System")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(DeepIndigo, VoidObsidian)))
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(modifier = Modifier.widthIn(max = 680.dp).fillMaxSize()) {
            BharatTopBar(
                title = "Settings",
                subtitle = "All preferences persist locally across restarts",
                onBack = onBack,
            )

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = VoidObsidian.copy(alpha = 0.6f),
                contentColor = SaffronBlaze,
            ) {
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(title, style = MaterialTheme.typography.labelLarge) },
                        modifier = Modifier.testTag("settings_tab_${title.lowercase()}"),
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (selectedTab) {
                    0 -> GraphicsSettingsTab(state, onApplyPreset, onUpdateGraphics, onUpdateWorldPrefs)
                    1 -> ControlsSettingsTab(state, onUpdateControls, onOpenControlEditor)
                    2 -> AudioSettingsTab(state, onUpdateAudio)
                    3 -> SystemSettingsTab(state) { showResetConfirm = true }
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset Local Save Data?") },
            text = { Text("This clears graphics settings, custom HUD layout, outfit customization, and training personal best records.") },
            confirmButton = {
                TextButton(onClick = {
                    showResetConfirm = false
                    onResetData()
                }) { Text("Reset", color = SindoorRed) }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun GraphicsSettingsTab(
    state: BharatAppState,
    onApplyPreset: (GraphicsPreset) -> Unit,
    onUpdateGraphics: ((GraphicsSettings) -> GraphicsSettings) -> Unit,
    onUpdateWorldPrefs: ((WorldPreferences) -> WorldPreferences) -> Unit,
) {
    val g = state.saveData.graphics
    val w = state.saveData.world

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("DEVICE OPTIMIZATION PROFILE", style = MaterialTheme.typography.labelLarge, color = PeacockTeal)
            Spacer(Modifier.height(4.dp))
            Text(
                "${state.deviceProfile.tierLabel} (${state.deviceProfile.totalRamMb} MB detected) • Recommended: ${state.deviceProfile.recommendedPreset.displayName}",
                style = MaterialTheme.typography.bodySmall,
                color = MistText,
            )
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GraphicsPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = g.preset == preset,
                        onClick = { onApplyPreset(preset) },
                        label = { Text(preset.displayName) },
                        modifier = Modifier.weight(1f).testTag("preset_${preset.name.lowercase()}"),
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(g.preset.ramAdvice, style = MaterialTheme.typography.bodySmall, color = MistText)
        }
    }

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            SettingSlider(
                label = "Resolution Scale",
                valueText = "${(g.resolutionScale * 100).toInt()}%",
                value = g.resolutionScale,
                range = 0.6f..1.0f,
                onValueChange = { v -> onUpdateGraphics { it.copy(resolutionScale = v) } },
            )
            Text("Target FPS Cap (hardware-dependent)", style = MaterialTheme.typography.titleSmall, color = IvoryText)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(30, 60, 90, 120).forEach { fps ->
                    FilterChip(
                        selected = g.fpsLimit == fps,
                        onClick = { onUpdateGraphics { it.copy(fpsLimit = fps) } },
                        label = { Text("$fps") },
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            SettingSlider(
                label = "View Distance",
                valueText = "${g.viewDistance.toInt()} m",
                value = g.viewDistance,
                range = 80f..240f,
                onValueChange = { v -> onUpdateGraphics { it.copy(viewDistance = v) } },
            )
            SettingSlider(
                label = "Shadow Quality",
                valueText = qualityLabel(g.shadowQuality),
                value = g.shadowQuality.toFloat(),
                range = 0f..3f,
                steps = 2,
                onValueChange = { v -> onUpdateGraphics { it.copy(shadowQuality = v.toInt()) } },
            )
            SettingSlider(
                label = "Effects & Rain Density",
                valueText = qualityLabel(g.effectsQuality),
                value = g.effectsQuality.toFloat(),
                range = 0f..3f,
                steps = 2,
                onValueChange = { v -> onUpdateGraphics { it.copy(effectsQuality = v.toInt()) } },
            )
            SettingSwitch("Dynamic Resolution Scaling", "Adjusts scale under heavy GPU load", g.dynamicResolution) {
                onUpdateGraphics { gs -> gs.copy(dynamicResolution = it) }
            }
            SettingSwitch("Show FPS Telemetry HUD", "Displays live frame rate inside gameplay", w.showFpsCounter) {
                onUpdateWorldPrefs { wp -> wp.copy(showFpsCounter = it) }
            }
        }
    }

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("ENVIRONMENT & WEATHER", style = MaterialTheme.typography.labelLarge, color = MistText)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WeatherMode.entries.forEach { mode ->
                    FilterChip(
                        selected = w.weatherMode == mode,
                        onClick = { onUpdateWorldPrefs { it.copy(weatherMode = mode) } },
                        label = { Text(mode.displayName.split(" ").last()) },
                    )
                }
            }
            SettingSlider(
                label = "Time of Day",
                valueText = "%02d:00".format(w.timeOfDayHours.toInt()),
                value = w.timeOfDayHours,
                range = 0f..23.9f,
                onValueChange = { v -> onUpdateWorldPrefs { it.copy(timeOfDayHours = v) } },
            )
            Spacer(Modifier.height(6.dp))
            Text("Ambient NPC Crowd Density", style = MaterialTheme.typography.titleSmall, color = IvoryText)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0 to "Off", 1 to "Low", 2 to "Med", 3 to "High").forEach { (level, label) ->
                    FilterChip(
                        selected = w.crowdDensity == level,
                        onClick = { onUpdateWorldPrefs { it.copy(crowdDensity = level) } },
                        label = { Text(label) },
                        modifier = Modifier.weight(1f).testTag("crowd_${label.lowercase()}"),
                    )
                }
            }
        }
    }
}

@Composable
private fun ControlsSettingsTab(
    state: BharatAppState,
    onUpdateControls: ((ControlSettings) -> ControlSettings) -> Unit,
    onOpenControlEditor: () -> Unit,
) {
    val c = state.saveData.controls
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("DEVICE LAYOUT PRESET", style = MaterialTheme.typography.labelLarge, color = MistText)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LayoutPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = c.layoutPreset == preset,
                        onClick = { onUpdateControls { it.copy(layoutPreset = preset) } },
                        label = { Text(preset.displayName) },
                        modifier = Modifier.testTag("layout_${preset.name.lowercase()}"),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            SettingSlider(
                label = "Camera Sensitivity",
                valueText = "%.2fx".format(c.cameraSensitivity),
                value = c.cameraSensitivity,
                range = 0.4f..2.2f,
                onValueChange = { v -> onUpdateControls { it.copy(cameraSensitivity = v) } },
            )
            SettingSlider(
                label = "Joystick Scale",
                valueText = "${(c.joystickScale * 100).toInt()}%",
                value = c.joystickScale,
                range = 0.8f..1.35f,
                onValueChange = { v -> onUpdateControls { it.copy(joystickScale = v) } },
            )
            SettingSwitch("Invert Camera Y-Axis", "Reverses vertical look drag direction", c.invertY) {
                onUpdateControls { cs -> cs.copy(invertY = it) }
            }
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onOpenControlEditor,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("open_hud_editor_button"),
            ) {
                Icon(Icons.Filled.Tune, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Customize Touch Button Positions")
            }
        }
    }
}

@Composable
private fun AudioSettingsTab(
    state: BharatAppState,
    onUpdateAudio: ((AudioSettings) -> AudioSettings) -> Unit,
) {
    val a = state.saveData.audio
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            SettingSwitch("Mute All Audio", "Silence procedural SFX and UI chimes", a.muted) {
                onUpdateAudio { au -> au.copy(muted = it) }
            }
            Spacer(Modifier.height(8.dp))
            SettingSlider(
                label = "Master Volume",
                valueText = "${(a.masterVolume * 100).toInt()}%",
                value = a.masterVolume,
                range = 0f..1f,
                onValueChange = { v -> onUpdateAudio { it.copy(masterVolume = v) } },
            )
            SettingSlider(
                label = "SFX Volume",
                valueText = "${(a.sfxVolume * 100).toInt()}%",
                value = a.sfxVolume,
                range = 0f..1f,
                onValueChange = { v -> onUpdateAudio { it.copy(sfxVolume = v) } },
            )
            SettingSlider(
                label = "Ambient Volume",
                valueText = "${(a.ambientVolume * 100).toInt()}%",
                value = a.ambientVolume,
                range = 0f..1f,
                onValueChange = { v -> onUpdateAudio { it.copy(ambientVolume = v) } },
            )
        }
    }
}

@Composable
private fun SystemSettingsTab(state: BharatAppState, onResetRequest: () -> Unit) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("BUILD & ARCHITECTURE", style = MaterialTheme.typography.labelLarge, color = PeacockTeal)
            Text("App: Bharat Battle Royale (Three.js WebGL 3D Preview + Standalone HTML)", style = MaterialTheme.typography.bodyMedium, color = IvoryText)
            Text(
                "Unreal Engine 5.9 Status: UE5 editor/toolchain is not installed in this Linux build container. Complete native UE5.9 C++ source & automation project remains preserved untouched in /unreal_project/.",
                style = MaterialTheme.typography.bodySmall,
                color = MistText,
            )
            Text(
                "Storage: Atomic local SharedPreferences + JSON backup (bharat_save_v1.json).",
                style = MaterialTheme.typography.bodySmall,
                color = MistText,
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onResetRequest,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = SindoorRed),
                modifier = Modifier.fillMaxWidth().testTag("reset_save_button"),
            ) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Reset All Saved Data")
            }
        }
    }
}

@Composable
private fun SettingSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    onValueChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.titleSmall, color = IvoryText)
            Text(valueText, style = MaterialTheme.typography.labelSmall, color = PeacockTeal)
        }
        Slider(value = value, onValueChange = onValueChange, valueRange = range, steps = steps)
    }
}

@Composable
private fun SettingSwitch(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = IvoryText)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MistText)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private fun qualityLabel(q: Int): String = when (q) {
    0 -> "Low"
    1 -> "Medium"
    2 -> "High"
    else -> "Ultra"
}
