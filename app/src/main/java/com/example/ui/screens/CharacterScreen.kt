package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.game.AccentColorId
import com.example.game.BharatAppState
import com.example.game.CustomizationData
import com.example.game.EmoteType
import com.example.game.HeadgearId
import com.example.game.OutfitId
import com.example.game.engine.BharatThreeController
import com.example.game.engine.BharatThreeWebView
import com.example.game.toComposeColor
import com.example.ui.components.BharatTopBar
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.DeepIndigo
import com.example.ui.theme.HudGlass
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MistText
import com.example.ui.theme.PeacockTeal
import com.example.ui.theme.SaffronBlaze
import com.example.ui.theme.VoidObsidian
import kotlinx.coroutines.delay

@Composable
fun CharacterScreen(
    state: BharatAppState,
    onBack: () -> Unit,
    onUpdateCustomization: ((CustomizationData) -> CustomizationData) -> Unit,
) {
    BackHandler(onBack = onBack)

    val custom = state.saveData.customization
    val threeController = remember { BharatThreeController() }
    var activeEmote by remember { mutableStateOf<EmoteType?>(null) }

    LaunchedEffect(threeController, state.saveData) {
        threeController.applyState(
            customization = custom,
            graphics = state.saveData.graphics,
            world = state.saveData.world,
            controls = state.saveData.controls,
        )
    }
    LaunchedEffect(activeEmote) {
        val em = activeEmote ?: return@LaunchedEffect
        threeController.playEmote(em)
        delay((em.durationSec * 1000L).toLong())
        activeEmote = null
    }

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
                title = "Character & Locker",
                subtitle = "Drag 3D preview to rotate • Temporary procedural preview rig",
                onBack = onBack,
            )

            // Live 3D Three.js WebGL Turntable Preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(258.dp)
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(1.5.dp, BorderSteel, RoundedCornerShape(18.dp))
                    .testTag("character_3d_preview"),
            ) {
                BharatThreeWebView(
                    controller = threeController,
                    mode = "preview",
                    onReady = {
                        threeController.applyState(
                            customization = state.saveData.customization,
                            graphics = state.saveData.graphics,
                            world = state.saveData.world,
                            controls = state.saveData.controls,
                        )
                    },
                    modifier = Modifier.fillMaxSize(),
                )
                StatusPill(
                    text = custom.outfit.displayName,
                    dotColor = custom.accentColor.argb.toComposeColor(),
                    modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
                )
                StatusPill(
                    text = "Procedural Rig",
                    dotColor = MistText,
                    modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
                )
                if (activeEmote != null) {
                    StatusPill(
                        text = "Emote: ${activeEmote!!.displayName}",
                        dotColor = PeacockTeal,
                        modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp),
                    )
                }
                Row(
                    modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(color = HudGlass, shape = CircleShape, border = BorderStroke(1.dp, BorderSteel)) {
                        IconButton(
                            onClick = { threeController.zoomPreview(-0.45f) },
                            modifier = Modifier.testTag("preview_zoom_in_button"),
                        ) {
                            Icon(Icons.Filled.ZoomIn, contentDescription = "Zoom in preview", tint = IvoryText)
                        }
                    }
                    Surface(color = HudGlass, shape = CircleShape, border = BorderStroke(1.dp, BorderSteel)) {
                        IconButton(
                            onClick = { threeController.zoomPreview(0.45f) },
                            modifier = Modifier.testTag("preview_zoom_out_button"),
                        ) {
                            Icon(Icons.Filled.ZoomOut, contentDescription = "Zoom out preview", tint = IvoryText)
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
            ) {
                // Outfits
                Text("OUTFITS (${OutfitId.entries.size} UNLOCKED)", style = MaterialTheme.typography.labelLarge, color = MistText)
                Spacer(Modifier.height(8.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(end = 8.dp),
                ) {
                    items(OutfitId.entries) { outfit ->
                        val selected = custom.outfit == outfit
                        GlassCard(
                            onClick = { onUpdateCustomization { it.copy(outfit = outfit) } },
                            borderColor = if (selected) SaffronBlaze else BorderSteel,
                            modifier = Modifier.width(148.dp).testTag("outfit_${outfit.name.lowercase()}"),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Box(Modifier.size(16.dp).background(outfit.torsoColor.toComposeColor(), CircleShape))
                                        Box(Modifier.size(16.dp).background(outfit.trimColor.toComposeColor(), CircleShape))
                                    }
                                    if (selected) {
                                        Icon(Icons.Filled.Check, contentDescription = null, tint = SaffronBlaze, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(outfit.displayName, style = MaterialTheme.typography.titleSmall, color = IvoryText)
                                Text(outfit.subtitle, style = MaterialTheme.typography.bodySmall, color = MistText, maxLines = 1)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))

                // Accent Color Swatches
                Text("ACCENT COLOR", style = MaterialTheme.typography.labelLarge, color = MistText)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AccentColorId.entries.forEach { accent ->
                        val selected = custom.accentColor == accent
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(accent.argb.toComposeColor(), CircleShape)
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) IvoryText else BorderSteel,
                                    shape = CircleShape,
                                )
                                .clickable { onUpdateCustomization { it.copy(accentColor = accent) } }
                                .testTag("accent_${accent.name.lowercase()}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Icon(Icons.Filled.Check, contentDescription = accent.displayName, tint = VoidObsidian, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))

                // Headgear
                Text("HEADGEAR", style = MaterialTheme.typography.labelLarge, color = MistText)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(HeadgearId.entries) { gear ->
                        val selected = custom.headgear == gear
                        FilterChip(
                            selected = selected,
                            onClick = { onUpdateCustomization { it.copy(headgear = gear) } },
                            label = { Text(gear.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SaffronBlaze.copy(alpha = 0.25f),
                                selectedLabelColor = IvoryText,
                                labelColor = MistText,
                            ),
                            modifier = Modifier.testTag("headgear_${gear.name.lowercase()}"),
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                // Non-Combat Emotes
                Text("EMOTES (TAP TO PREVIEW & SET FAVORITE)", style = MaterialTheme.typography.labelLarge, color = MistText)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(EmoteType.entries) { emote ->
                        val selected = custom.favoriteEmote == emote
                        FilterChip(
                            selected = selected,
                            onClick = {
                                activeEmote = emote
                                onUpdateCustomization { it.copy(favoriteEmote = emote) }
                            },
                            label = { Text(emote.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PeacockTeal.copy(alpha = 0.25f),
                                selectedLabelColor = IvoryText,
                                labelColor = MistText,
                            ),
                            modifier = Modifier.testTag("emote_${emote.name.lowercase()}"),
                        )
                    }
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
