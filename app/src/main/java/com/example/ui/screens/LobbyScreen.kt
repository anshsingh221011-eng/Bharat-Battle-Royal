package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.BharatAppState
import com.example.game.DistrictId
import com.example.game.GameModeType
import com.example.game.MultiplayerConnectionState
import com.example.game.toComposeColor
import com.example.ui.components.BharatTopBar
import com.example.ui.components.GlassCard
import com.example.ui.components.LocalArtworkImage
import com.example.ui.components.PrimarySaffronButton
import com.example.ui.components.StatusPill
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.DeepIndigo
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MarigoldGold
import com.example.ui.theme.MistText
import com.example.ui.theme.PeacockTeal
import com.example.ui.theme.SaffronBlaze
import com.example.ui.theme.SindoorRed
import com.example.ui.theme.VoidObsidian

@Composable
fun LobbyScreen(
    state: BharatAppState,
    onBack: () -> Unit,
    onSelectMode: (GameModeType) -> Unit,
    onSelectDistrict: (DistrictId) -> Unit,
    onDeploy: (GameModeType, DistrictId) -> Unit,
    onCheckBackend: () -> Unit,
) {
    BackHandler(onBack = onBack)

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
                title = "Modes & Lobby",
                subtitle = "Select training course, district spawn, or review network status",
                onBack = onBack,
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
            ) {
                Text("PLAYABLE MODES", style = MaterialTheme.typography.labelLarge, color = MistText)
                Spacer(Modifier.height(10.dp))

                // Mode Selection Cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ModeCard(
                        title = "Parkour Training",
                        subtitle = "6 checkpoints, sprint/slide/vault/climb",
                        resId = R.drawable.img_district_training,
                        selected = state.selectedMode == GameModeType.TRAINING,
                        accent = PeacockTeal,
                        icon = Icons.Filled.DirectionsRun,
                        onClick = { onSelectMode(GameModeType.TRAINING) },
                        modifier = Modifier.weight(1f).testTag("mode_training_card"),
                    )
                    ModeCard(
                        title = "Bharat World",
                        subtitle = "7 districts, river swim, open exploration",
                        resId = R.drawable.img_district_banaras,
                        selected = state.selectedMode == GameModeType.EXPLORATION,
                        accent = SaffronBlaze,
                        icon = Icons.Filled.Explore,
                        onClick = { onSelectMode(GameModeType.EXPLORATION) },
                        modifier = Modifier.weight(1f).testTag("mode_explore_card"),
                    )
                }

                Spacer(Modifier.height(20.dp))
                Text(
                    text = "DISTRICT SPAWN POINT (${state.saveData.training.visitedDistricts.size}/${DistrictId.entries.size} DISCOVERED)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MistText,
                )
                Spacer(Modifier.height(10.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(end = 8.dp),
                ) {
                    items(DistrictId.entries) { district ->
                        val selected = state.selectedDistrict == district
                        val visited = district in state.saveData.training.visitedDistricts
                        val accent = district.accentHex.toComposeColor()
                        GlassCard(
                            onClick = { onSelectDistrict(district) },
                            borderColor = if (selected) accent else BorderSteel,
                            modifier = Modifier.width(156.dp).height(108.dp).testTag("district_${district.name.lowercase()}"),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(12.dp),
                                verticalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = district.shortName.uppercase(),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = if (selected) accent else IvoryText,
                                    )
                                    if (visited) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .background(PeacockTeal, RoundedCornerShape(4.dp))
                                        )
                                    }
                                }
                                Text(
                                    text = district.tagline,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MistText,
                                    maxLines = 2,
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(22.dp))
                Text("50-PLAYER ONLINE FOUNDATION", style = MaterialTheme.typography.labelLarge, color = MistText)
                Spacer(Modifier.height(10.dp))

                val mp = state.multiplayerStatus
                val statusColor = when (mp.state) {
                    MultiplayerConnectionState.OFFLINE -> MarigoldGold
                    MultiplayerConnectionState.DIAGNOSING -> PeacockTeal
                    MultiplayerConnectionState.UNAVAILABLE, MultiplayerConnectionState.RETRY_WAIT -> SindoorRed
                }

                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = statusColor.copy(alpha = 0.55f),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.CloudOff, contentDescription = null, tint = statusColor, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("SERVER ARCHITECTURE", style = MaterialTheme.typography.titleLarge, color = IvoryText)
                            }
                            StatusPill(text = mp.state.label, dotColor = statusColor)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = mp.diagnosticMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MistText,
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Connected: ${mp.currentConnectedPlayers}/${mp.maxPlayersTarget} • Party: ${mp.partyCode}",
                                style = MaterialTheme.typography.labelSmall,
                                color = IvoryText,
                            )
                            OutlinedButton(
                                onClick = onCheckBackend,
                                enabled = mp.state != MultiplayerConnectionState.DIAGNOSING,
                                modifier = Modifier.testTag("probe_server_button"),
                            ) {
                                if (mp.state == MultiplayerConnectionState.DIAGNOSING) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = PeacockTeal)
                                } else {
                                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                Spacer(Modifier.width(6.dp))
                                Text("Probe")
                            }
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))
            }

            // Bottom Deploy Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xDD080E1A))
                    .padding(16.dp),
            ) {
                PrimarySaffronButton(
                    text = if (state.selectedMode == GameModeType.TRAINING) {
                        "Launch Training Arena"
                    } else {
                        "Deploy to ${state.selectedDistrict.shortName}"
                    },
                    icon = Icons.Filled.PlayArrow,
                    onClick = { onDeploy(state.selectedMode, state.selectedDistrict) },
                    modifier = Modifier.fillMaxWidth().testTag("lobby_deploy_button"),
                )
            }
        }
    }
}

@Composable
private fun ModeCard(
    title: String,
    subtitle: String,
    resId: Int,
    selected: Boolean,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassCard(
        onClick = onClick,
        borderColor = if (selected) accent else BorderSteel,
        modifier = modifier.height(152.dp),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            LocalArtworkImage(
                resId = resId,
                contentDescription = title,
                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp)),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0x33080E1A), Color(0xE8080E1A))
                        )
                    )
            )
            Column(
                modifier = Modifier.fillMaxSize().padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                    if (selected) {
                        StatusPill(text = "ACTIVE", dotColor = accent)
                    }
                }
                Column {
                    Text(title.uppercase(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = IvoryText)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MistText, maxLines = 2)
                }
            }
        }
    }
}
