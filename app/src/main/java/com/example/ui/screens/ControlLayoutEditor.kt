package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.game.BharatAppState
import com.example.game.ControlButtonId
import com.example.game.ControlOffset
import com.example.game.ControlSettings
import com.example.game.LayoutPreset
import com.example.ui.components.BharatTopBar
import com.example.ui.components.GlassCard
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.DeepIndigo
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MistText
import com.example.ui.theme.PeacockTeal
import com.example.ui.theme.SaffronBlaze
import com.example.ui.theme.VoidObsidian
import kotlin.math.roundToInt

@Composable
fun ControlLayoutEditor(
    state: BharatAppState,
    onBack: () -> Unit,
    onUpdateControls: ((ControlSettings) -> ControlSettings) -> Unit,
    onResetLayout: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val controls = state.saveData.controls
    var selectedBtn by remember { mutableStateOf(ControlButtonId.JUMP) }
    val density = LocalDensity.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidObsidian)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        BharatTopBar(
            title = "Touch HUD Editor",
            subtitle = "Drag action buttons freely • Saved automatically",
            onBack = onBack,
            trailing = {
                OutlinedButton(
                    onClick = onResetLayout,
                    modifier = Modifier.testTag("hud_editor_reset_button"),
                ) {
                    Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Reset")
                }
            },
        )

        // Interactive Preview Canvas
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .background(DeepIndigo)
                .border(1.dp, BorderSteel),
        ) {
            Text(
                text = "${controls.layoutPreset.displayName.uppercase()} PREVIEW — DRAG ANY BUTTON",
                style = MaterialTheme.typography.labelSmall,
                color = MistText,
                modifier = Modifier.align(Alignment.TopCenter).padding(12.dp),
            )

            // Joystick anchor indicator
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 24.dp, bottom = 28.dp)
                    .size((118 * controls.joystickScale).dp)
                    .background(Color(0x33FFFFFF), CircleShape)
                    .border(1.dp, PeacockTeal, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text("MOVE", style = MaterialTheme.typography.labelSmall, color = PeacockTeal)
            }

            // Draggable Action Buttons
            val defaultPositions = mapOf(
                ControlButtonId.JUMP to (Alignment.BottomEnd to (-22f to -40f)),
                ControlButtonId.CROUCH to (Alignment.BottomEnd to (-102f to -30f)),
                ControlButtonId.VAULT to (Alignment.BottomEnd to (-94f to -108f)),
                ControlButtonId.SPRINT to (Alignment.BottomEnd to (-24f to -122f)),
                ControlButtonId.EMOTE to (Alignment.TopEnd to (-20f to 52f)),
            )

            ControlButtonId.entries.forEach { id ->
                val (align, base) = defaultPositions[id]!!
                val saved = controls.buttonOffsets[id] ?: ControlOffset()
                val isSelected = selectedBtn == id
                val offXPx = with(density) { (base.first + saved.offsetXDp).dp.toPx() }
                val offYPx = with(density) { (base.second + saved.offsetYDp).dp.toPx() }

                Box(
                    modifier = Modifier
                        .align(align)
                        .offset { IntOffset(offXPx.roundToInt(), offYPx.roundToInt()) }
                        .size((56 * saved.scale).dp)
                        .background(
                            if (isSelected) SaffronBlaze.copy(alpha = 0.85f) else Color(0xAA1C2E4A),
                            CircleShape,
                        )
                        .border(2.dp, if (isSelected) IvoryText else PeacockTeal, CircleShape)
                        .pointerInput(id, controls.buttonOffsets) {
                            detectDragGestures(
                                onDragStart = { selectedBtn = id },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val dxDp = dragAmount.x / density.density
                                    val dyDp = dragAmount.y / density.density
                                    onUpdateControls { cur ->
                                        val prev = cur.buttonOffsets[id] ?: ControlOffset()
                                        val updated = prev.copy(
                                            offsetXDp = (prev.offsetXDp + dxDp).coerceIn(-120f, 120f),
                                            offsetYDp = (prev.offsetYDp + dyDp).coerceIn(-120f, 120f),
                                        )
                                        cur.copy(buttonOffsets = cur.buttonOffsets + (id to updated))
                                    }
                                },
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        id.label.take(5).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) VoidObsidian else IvoryText,
                    )
                }
            }
        }

        // Bottom Controls Inspector
        GlassCard(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LayoutPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = controls.layoutPreset == preset,
                            onClick = { onUpdateControls { it.copy(layoutPreset = preset) } },
                            label = { Text(preset.displayName) },
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Button(onClick = onBack, modifier = Modifier.testTag("hud_editor_done_button")) {
                        Text("Done")
                    }
                }
                Spacer(Modifier.height(6.dp))
                val curScale = (controls.buttonOffsets[selectedBtn] ?: ControlOffset()).scale
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Selected: ${selectedBtn.label} Size", style = MaterialTheme.typography.titleSmall, color = IvoryText)
                    Text("${(curScale * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = PeacockTeal)
                }
                Slider(
                    value = curScale,
                    onValueChange = { s ->
                        onUpdateControls { cur ->
                            val prev = cur.buttonOffsets[selectedBtn] ?: ControlOffset()
                            cur.copy(buttonOffsets = cur.buttonOffsets + (selectedBtn to prev.copy(scale = s)))
                        }
                    },
                    valueRange = 0.75f..1.45f,
                )
            }
        }
    }
}
