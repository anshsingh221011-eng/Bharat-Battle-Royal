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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.game.BharatAppState
import com.example.game.CustomizationData
import com.example.game.DistrictId
import com.example.game.medalForTrainingTime
import com.example.game.toComposeColor
import com.example.ui.components.BharatTopBar
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.components.formatTimeSeconds
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.DeepIndigo
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MarigoldGold
import com.example.ui.theme.MistText
import com.example.ui.theme.PeacockTeal
import com.example.ui.theme.SaffronBlaze
import com.example.ui.theme.VoidObsidian

@Composable
fun ProfileScreen(
    state: BharatAppState,
    onBack: () -> Unit,
    onUpdateCustomization: ((CustomizationData) -> CustomizationData) -> Unit,
) {
    BackHandler(onBack = onBack)

    val custom = state.saveData.customization
    val stats = state.saveData.training
    var callsignInput by remember(custom.callsign) { mutableStateOf(custom.callsign) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(DeepIndigo, VoidObsidian)))
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(modifier = Modifier.widthIn(max = 640.dp).fillMaxSize()) {
            BharatTopBar(
                title = "Player Profile",
                subtitle = "Local stats, records, and identity",
                onBack = onBack,
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
            ) {
                // Player Banner Card
                GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = custom.accentColor.argb.toComposeColor().copy(alpha = 0.65f)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .background(custom.outfit.torsoColor.toComposeColor(), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = custom.callsign.take(2).uppercase(),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = VoidObsidian,
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(custom.callsign, style = MaterialTheme.typography.headlineMedium, color = IvoryText)
                                Text(
                                    "${custom.outfit.displayName} • ${custom.headgear.displayName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MistText,
                                )
                            }
                            StatusPill(text = "LOCAL ID", dotColor = PeacockTeal)
                        }
                        medalForTrainingTime(stats.personalBestSeconds)?.let { medal ->
                            Spacer(Modifier.height(10.dp))
                            StatusPill(
                                text = "Training Rank: ${medal.displayName}",
                                dotColor = medal.badgeHex.toComposeColor(),
                            )
                        }

                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = callsignInput,
                                onValueChange = { if (it.length <= 16) callsignInput = it.uppercase() },
                                label = { Text("Callsign") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("profile_callsign_input"),
                            )
                            Button(
                                onClick = {
                                    val cleaned = callsignInput.trim().ifBlank { "YATRI-01" }
                                    onUpdateCustomization { it.copy(callsign = cleaned) }
                                },
                                modifier = Modifier.height(52.dp).testTag("profile_save_callsign_button"),
                            ) {
                                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Save")
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Real Training & Exploration Telemetry Grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    StatTile(
                        icon = Icons.Filled.EmojiEvents,
                        label = "Personal Best",
                        value = stats.personalBestSeconds?.let { formatTimeSeconds(it) } ?: "--:--.--",
                        tint = MarigoldGold,
                        modifier = Modifier.weight(1f),
                    )
                    StatTile(
                        icon = Icons.Filled.DirectionsRun,
                        label = "Runs Cleared",
                        value = "${stats.totalRunsCompleted}",
                        tint = PeacockTeal,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    StatTile(
                        icon = Icons.Filled.Speed,
                        label = "Peak Speed",
                        value = "%.1f m/s".format(stats.bestSprintSpeed),
                        tint = SaffronBlaze,
                        modifier = Modifier.weight(1f),
                    )
                    StatTile(
                        icon = Icons.Filled.Explore,
                        label = "Distance",
                        value = "%.0f m".format(stats.distanceExploredMeters),
                        tint = PeacockTeal,
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(Modifier.height(18.dp))

                // District Discovery Progress
                val discovered = stats.visitedDistricts.size
                val totalDistricts = DistrictId.entries.size
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("DISTRICT EXPLORATION", style = MaterialTheme.typography.titleLarge, color = IvoryText)
                            Text("$discovered / $totalDistricts", style = MaterialTheme.typography.labelSmall, color = PeacockTeal)
                        }
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { discovered.toFloat() / totalDistricts },
                            color = PeacockTeal,
                            trackColor = BorderSteel,
                            modifier = Modifier.fillMaxWidth().height(8.dp),
                        )
                        Spacer(Modifier.height(12.dp))
                        DistrictId.entries.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                pair.forEach { d ->
                                    val found = d in stats.visitedDistricts
                                    StatusPill(
                                        text = d.shortName,
                                        dotColor = if (found) d.accentHex.toComposeColor() else BorderSteel,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun StatTile(
    icon: ImageVector,
    label: String,
    value: String,
    tint: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    GlassCard(modifier = modifier) {
        Column(modifier = Modifier.padding(14.dp)) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(8.dp))
            Text(value, style = MaterialTheme.typography.headlineMedium, color = IvoryText)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MistText)
        }
    }
}
