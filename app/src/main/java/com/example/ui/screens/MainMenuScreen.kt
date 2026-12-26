package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.BharatAppState
import com.example.game.DistrictId
import com.example.game.GameModeType
import com.example.game.Screen
import com.example.ui.components.GlassCard
import com.example.ui.components.LocalArtworkImage
import com.example.ui.components.PrimarySaffronButton
import com.example.ui.components.StatusPill
import com.example.ui.components.formatTimeSeconds
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.HudGlass
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MarigoldGold
import com.example.ui.theme.MistText
import com.example.ui.theme.PeacockTeal
import com.example.ui.theme.SaffronBlaze
import com.example.ui.theme.VoidObsidian

@Composable
fun MainMenuScreen(
    state: BharatAppState,
    onNavigate: (Screen) -> Unit,
    onQuickPlay: (GameModeType, DistrictId) -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize().background(VoidObsidian)) {
        // Lightweight golden-hour backdrop so startup stays instant and reserves
        // full WebView/WebGL renderer memory exclusively for Character Preview & Gameplay.
        LocalArtworkImage(
            resId = R.drawable.img_hero_bharat,
            contentDescription = stringResource(R.string.cd_hero_banner),
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0xBB080E1A),
                        0.32f to Color(0x44080E1A),
                        0.62f to Color(0xCC080E1A),
                        1.0f to Color(0xFA080E1A),
                    )
                )
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
            ) {
                // Top Player Status Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    StatusPill(
                        text = state.saveData.customization.callsign,
                        dotColor = PeacockTeal,
                        modifier = Modifier.testTag("menu_callsign_pill"),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            color = HudGlass,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, BorderSteel),
                        ) {
                            IconButton(
                                onClick = { onNavigate(Screen.Friends) },
                                modifier = Modifier.testTag("menu_friends_button"),
                            ) {
                                Icon(Icons.Filled.Group, stringResource(R.string.cd_friends), tint = IvoryText)
                            }
                        }
                        Surface(
                            color = HudGlass,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, BorderSteel),
                        ) {
                            IconButton(
                                onClick = { onNavigate(Screen.Settings) },
                                modifier = Modifier.testTag("menu_settings_button"),
                            ) {
                                Icon(Icons.Filled.Settings, stringResource(R.string.cd_settings), tint = IvoryText)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(64.dp))

                // Title Emblem Block
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(52.dp)
                            .background(
                                Brush.verticalGradient(listOf(SaffronBlaze, MarigoldGold, PeacockTeal)),
                                RoundedCornerShape(2.dp),
                            )
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "BHARAT",
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = 54.sp,
                                lineHeight = 48.sp,
                                letterSpacing = 4.sp,
                            ),
                            color = IvoryText,
                        )
                        Text(
                            text = "BATTLE ROYALE",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                letterSpacing = 6.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = SaffronBlaze,
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "7 Original Indian Districts • Parkour Training • Offline Playable Build",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MistText,
                )

                Spacer(Modifier.height(22.dp))

                // Honest Runtime Environment Note
                StatusPill(
                    text = "BHARAT WEB3D PREVIEW v4.0 • UE5.9 Source Ready",
                    dotColor = MarigoldGold,
                )

                Spacer(Modifier.height(20.dp))

                // Primary Action CTAs
                PrimarySaffronButton(
                    text = "Play Bharat Open World",
                    icon = Icons.Filled.PlayArrow,
                    onClick = { onQuickPlay(GameModeType.EXPLORATION, DistrictId.BANARAS) },
                    modifier = Modifier.fillMaxWidth().testTag("play_explore_button"),
                )
                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    GlassCard(
                        onClick = { onQuickPlay(GameModeType.TRAINING, DistrictId.TRAINING) },
                        borderColor = PeacockTeal.copy(alpha = 0.7f),
                        modifier = Modifier.weight(1f).testTag("play_training_button"),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Icon(Icons.Filled.DirectionsRun, contentDescription = null, tint = PeacockTeal, modifier = Modifier.size(24.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("TRAINING", style = MaterialTheme.typography.titleLarge, color = IvoryText)
                            val pb = state.saveData.training.personalBestSeconds
                            Text(
                                text = if (pb != null) "PB ${formatTimeSeconds(pb)}" else "6-CP Parkour",
                                style = MaterialTheme.typography.labelSmall,
                                color = PeacockTeal,
                            )
                        }
                    }

                    GlassCard(
                        onClick = { onNavigate(Screen.Lobby) },
                        borderColor = SaffronBlaze.copy(alpha = 0.55f),
                        modifier = Modifier.weight(1f).testTag("open_lobby_button"),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Icon(Icons.Filled.Explore, contentDescription = null, tint = SaffronBlaze, modifier = Modifier.size(24.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("MODES & LOBBY", style = MaterialTheme.typography.titleLarge, color = IvoryText)
                            Text(
                                text = "${state.saveData.training.visitedDistricts.size}/8 Districts",
                                style = MaterialTheme.typography.labelSmall,
                                color = MistText,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Featured District Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    DistrictMiniTile(
                        title = "Banaras",
                        resId = R.drawable.img_district_banaras,
                        onClick = { onQuickPlay(GameModeType.EXPLORATION, DistrictId.BANARAS) },
                        modifier = Modifier.weight(1f),
                    )
                    DistrictMiniTile(
                        title = "Metro",
                        resId = R.drawable.img_district_metro,
                        onClick = { onQuickPlay(GameModeType.EXPLORATION, DistrictId.METRO) },
                        modifier = Modifier.weight(1f),
                    )
                    DistrictMiniTile(
                        title = "Arena",
                        resId = R.drawable.img_district_training,
                        onClick = { onQuickPlay(GameModeType.TRAINING, DistrictId.TRAINING) },
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(Modifier.height(18.dp))

                // Secondary Navigation Deck
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    NavDeckButton(
                        icon = Icons.Filled.Style,
                        label = "Character",
                        onClick = { onNavigate(Screen.Character) },
                        modifier = Modifier.weight(1f).testTag("menu_character_button"),
                    )
                    NavDeckButton(
                        icon = Icons.Filled.Person,
                        label = "Profile",
                        onClick = { onNavigate(Screen.Profile) },
                        modifier = Modifier.weight(1f).testTag("menu_profile_button"),
                    )
                    NavDeckButton(
                        icon = Icons.Filled.Group,
                        label = "Party",
                        onClick = { onNavigate(Screen.Friends) },
                        modifier = Modifier.weight(1f).testTag("menu_party_button"),
                    )
                    NavDeckButton(
                        icon = Icons.Filled.Settings,
                        label = "Settings",
                        onClick = { onNavigate(Screen.Settings) },
                        modifier = Modifier.weight(1f).testTag("menu_settings_deck_button"),
                    )
                }

                Spacer(Modifier.height(16.dp))

                // Compact Device & Architecture Info Card
                GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = BorderSteel.copy(alpha = 0.7f)) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.Info, contentDescription = null, tint = MarigoldGold, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "${state.deviceProfile.tierLabel} • ${state.saveData.graphics.preset.displayName} Graphics • Offline Local Build",
                            style = MaterialTheme.typography.bodySmall,
                            color = MistText,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DistrictMiniTile(
    title: String,
    resId: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassCard(onClick = onClick, modifier = modifier.height(82.dp)) {
        Box(modifier = Modifier.fillMaxSize()) {
            LocalArtworkImage(
                resId = resId,
                contentDescription = title,
                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp)),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC080E1A))))
            )
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelLarge,
                color = IvoryText,
                modifier = Modifier.align(Alignment.BottomStart).padding(8.dp),
            )
        }
    }
}

@Composable
private fun NavDeckButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassCard(onClick = onClick, modifier = modifier.height(68.dp)) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(icon, contentDescription = label, tint = IvoryText, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(4.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = MistText, maxLines = 1)
        }
    }
}
