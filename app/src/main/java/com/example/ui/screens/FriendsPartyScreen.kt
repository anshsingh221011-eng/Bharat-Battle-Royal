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
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.game.BharatAppState
import com.example.game.toComposeColor
import com.example.ui.components.BharatTopBar
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.DeepIndigo
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MarigoldGold
import com.example.ui.theme.MistText
import com.example.ui.theme.PeacockTeal
import com.example.ui.theme.VoidObsidian

@Composable
fun FriendsPartyScreen(
    state: BharatAppState,
    onBack: () -> Unit,
    onCheckBackend: () -> Unit,
    onCopyPartyCode: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    val clipboard = LocalClipboardManager.current
    val custom = state.saveData.customization
    val mp = state.multiplayerStatus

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
                title = "Friends & Party",
                subtitle = "Local squad slot • Server-authoritative multiplayer foundation",
                onBack = onBack,
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
            ) {
                // Party Slots (1/4 solo — zero fake online players!)
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("SQUAD LOBBY (1 / 4)", style = MaterialTheme.typography.titleLarge, color = IvoryText)
                            StatusPill(text = mp.state.label, dotColor = MarigoldGold)
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            // Slot 1: Local Player
                            GlassCard(
                                borderColor = PeacockTeal.copy(alpha = 0.7f),
                                modifier = Modifier.weight(1f).height(96.dp),
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize().padding(8.dp),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Box(
                                        modifier = Modifier.size(34.dp).background(custom.outfit.torsoColor.toComposeColor(), CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Filled.Person, contentDescription = null, tint = VoidObsidian, modifier = Modifier.size(20.dp))
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(custom.callsign, style = MaterialTheme.typography.labelMedium, color = IvoryText, maxLines = 1)
                                    Text("Leader", style = MaterialTheme.typography.labelSmall, color = PeacockTeal)
                                }
                            }
                            // Empty Slots 2..4
                            repeat(3) { idx ->
                                GlassCard(
                                    borderColor = BorderSteel,
                                    modifier = Modifier.weight(1f).height(96.dp),
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxSize().padding(8.dp),
                                        verticalArrangement = Arrangement.Center,
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Icon(Icons.Filled.GroupAdd, contentDescription = null, tint = MistText, modifier = Modifier.size(22.dp))
                                        Spacer(Modifier.height(4.dp))
                                        Text("Slot ${idx + 2}", style = MaterialTheme.typography.labelMedium, color = MistText)
                                        Text("Empty", style = MaterialTheme.typography.labelSmall, color = BorderSteel)
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text("Local Party Code", style = MaterialTheme.typography.bodySmall, color = MistText)
                                Text(mp.partyCode, style = MaterialTheme.typography.titleLarge, color = IvoryText)
                            }
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(mp.partyCode))
                                    onCopyPartyCode(mp.partyCode)
                                },
                                modifier = Modifier.testTag("copy_party_code_button"),
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Copy")
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Honest Friends List Empty State (no simulated bots claiming to be friends)
                GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = MarigoldGold.copy(alpha = 0.45f)) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(Icons.Filled.CloudOff, contentDescription = null, tint = MarigoldGold, modifier = Modifier.size(38.dp))
                        Spacer(Modifier.height(10.dp))
                        Text("No Online Friends Connected", style = MaterialTheme.typography.titleLarge, color = IvoryText)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "This local build intentionally avoids fake online players or simulated lobby peers. Once a dedicated backend / UE5 server is provisioned, live friend invites and 50-player sessions connect here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MistText,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(14.dp))
                        OutlinedButton(
                            onClick = onCheckBackend,
                            modifier = Modifier.testTag("friends_probe_server_button"),
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Check Server Status")
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
