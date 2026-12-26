package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.BharatAppState
import com.example.ui.components.LocalArtworkImage
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MistText
import com.example.ui.theme.PeacockTeal
import com.example.ui.theme.SaffronBlaze
import com.example.ui.theme.VoidObsidian

@Composable
fun LoadingScreen(state: BharatAppState) {
    Box(modifier = Modifier.fillMaxSize().background(VoidObsidian)) {
        val bgRes = when {
            state.pendingTargetMode.name == "TRAINING" -> R.drawable.img_district_training
            state.pendingTargetDistrict.name == "METRO" -> R.drawable.img_district_metro
            else -> R.drawable.img_hero_bharat
        }
        LocalArtworkImage(
            resId = bgRes,
            contentDescription = stringResource(R.string.cd_hero_banner),
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x99080E1A), Color(0xCC080E1A), Color(0xF8080E1A))
                    )
                )
        )

        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp),
        ) {
            Text(
                text = state.pendingTargetDistrict.displayName.uppercase(),
                style = MaterialTheme.typography.displayMedium,
                color = IvoryText,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = state.pendingTargetDistrict.tagline,
                style = MaterialTheme.typography.bodyMedium,
                color = MistText,
            )
            Spacer(Modifier.height(22.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(state.loadingLabel, style = MaterialTheme.typography.labelMedium, color = PeacockTeal)
                Text("${(state.loadingProgress * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = IvoryText)
            }
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(BorderSteel)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(state.loadingProgress.coerceIn(0.05f, 1f))
                        .height(8.dp)
                        .background(Brush.horizontalGradient(listOf(SaffronBlaze, PeacockTeal)))
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = "TIP: Sprint into Crouch to Slide under low barriers. Near saffron crates or blue walls, tap VAULT or CLIMB.",
                style = MaterialTheme.typography.bodySmall,
                color = MistText,
            )
        }
    }
}
