package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.game.BharatWorldData
import com.example.game.DistrictId
import com.example.game.toComposeColor
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.HudGlass
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MistText
import com.example.ui.theme.PeacockTeal
import com.example.ui.theme.SaffronBlaze
import com.example.ui.theme.SaffronBright
import com.example.ui.theme.SaffronDeep
import com.example.ui.theme.VoidObsidian
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun LocalArtworkImage(
    @DrawableRes resId: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(resId) else null
    AsyncImage(
        model = resId,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = contentScale,
        modifier = modifier,
    )
}

@Composable
fun BharatTopBar(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            color = HudGlass,
            shape = CircleShape,
            border = BorderStroke(1.dp, BorderSteel),
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("top_bar_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = IvoryText,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.headlineMedium,
                color = IvoryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MistText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun PrimarySaffronButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = VoidObsidian,
        ),
        contentPadding = PaddingValues(0.dp),
        modifier = modifier.height(52.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.horizontalGradient(
                        if (enabled) listOf(SaffronBright, SaffronBlaze, SaffronDeep)
                        else listOf(ElevatedSlate, ElevatedSlate),
                    ),
                    shape = RoundedCornerShape(14.dp),
                )
                .border(1.dp, Color(0x55FFFFFF), RoundedCornerShape(14.dp))
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                if (icon != null) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = VoidObsidian)
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = text.uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (enabled) VoidObsidian else MistText,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = BorderSteel,
    backgroundColor: Color = HudGlass,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    val mod = if (onClick != null) {
        modifier
            .clip(shape)
            .background(backgroundColor, shape)
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onClick)
    } else {
        modifier
            .background(backgroundColor, shape)
            .border(1.dp, borderColor, shape)
    }
    Box(modifier = mod) {
        content()
    }
}

@Composable
fun StatusPill(
    text: String,
    dotColor: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .background(Color(0xAA0C1526), RoundedCornerShape(50))
            .border(1.dp, dotColor.copy(alpha = 0.55f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .background(dotColor, CircleShape)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = IvoryText,
            maxLines = 1,
        )
    }
}

/**
 * Responsive touch virtual joystick for smooth 360-degree movement.
 */
@Composable
fun VirtualJoystick(
    size: Dp = 128.dp,
    onMove: (x: Float, y: Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val maxRadiusPx = with(density) { (size.toPx() * 0.36f) }
    var knobOffset by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(0x550C1526))
            .border(1.5.dp, Color(0x66FFFFFF), CircleShape)
            .pointerInput(maxRadiusPx) {
                detectDragGestures(
                    onDragStart = {},
                    onDragEnd = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDragCancel = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val raw = knobOffset + dragAmount
                        val len = hypot(raw.x, raw.y)
                        val clamped = if (len > maxRadiusPx) {
                            Offset(raw.x / len * maxRadiusPx, raw.y / len * maxRadiusPx)
                        } else raw
                        knobOffset = clamped
                        // Forward on joystick is negative screen Y -> positive moveY
                        onMove(clamped.x / maxRadiusPx, -clamped.y / maxRadiusPx)
                    },
                )
            }
            .testTag("virtual_joystick"),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            drawCircle(
                color = Color(0x3300D1B2),
                radius = maxRadiusPx * 0.72f,
                center = center,
            )
            // Cardinal tick lines
            val tick = maxRadiusPx * 0.16f
            drawLine(Color(0x55FFFFFF), Offset(center.x, 8f), Offset(center.x, 8f + tick), 2f)
            drawLine(Color(0x55FFFFFF), Offset(center.x, this.size.height - 8f), Offset(center.x, this.size.height - 8f - tick), 2f)
            drawLine(Color(0x55FFFFFF), Offset(8f, center.y), Offset(8f + tick, center.y), 2f)
            drawLine(Color(0x55FFFFFF), Offset(this.size.width - 8f, center.y), Offset(this.size.width - 8f - tick, center.y), 2f)

            // Thumb puck
            val puckCenter = center + knobOffset
            drawCircle(color = Color(0xBBFF7A18), radius = maxRadiusPx * 0.48f, center = puckCenter)
            drawCircle(color = Color(0xFFEFFFFD), radius = maxRadiusPx * 0.24f, center = puckCenter)
        }
    }
}

/**
 * Live radar mini-map showing real player coordinates, heading cone, Banaras river,
 * all 7 Bharat districts, and active training checkpoint.
 */
@Composable
fun BharatMiniMap(
    playerX: Float,
    playerZ: Float,
    playerYawDeg: Float,
    activeCheckpointIndex: Int,
    showCheckpoints: Boolean,
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xD00B1322))
            .border(1.5.dp, BorderSteel, RoundedCornerShape(14.dp))
    ) {
        val w = size.width
        val h = size.height
        val extent = BharatWorldData.WORLD_HALF_EXTENT

        fun mapX(wx: Float): Float = ((wx + extent) / (2f * extent)) * w
        fun mapZ(wz: Float): Float = ((wz + extent) / (2f * extent)) * h

        // Subtle grid
        for (i in 1..3) {
            val f = i / 4f
            drawLine(Color(0x22FFFFFF), Offset(w * f, 0f), Offset(w * f, h), 1f)
            drawLine(Color(0x22FFFFFF), Offset(0f, h * f), Offset(w, h * f), 1f)
        }

        // Banaras river strip
        for (water in BharatWorldData.waterVolumes) {
            drawRect(
                color = Color(0x990D8B99),
                topLeft = Offset(mapX(water.minX), mapZ(water.minZ)),
                size = Size(mapX(water.maxX) - mapX(water.minX), mapZ(water.maxZ) - mapZ(water.minZ)),
            )
        }

        // District markers
        for (d in DistrictId.entries) {
            val dx = mapX(d.centerX)
            val dz = mapZ(d.centerZ)
            drawCircle(
                color = d.accentHex.toComposeColor().copy(alpha = 0.25f),
                radius = w * 0.08f,
                center = Offset(dx, dz),
            )
            drawCircle(
                color = d.accentHex.toComposeColor().copy(alpha = 0.9f),
                radius = 3.5f,
                center = Offset(dx, dz),
            )
        }

        // Training checkpoint target
        if (showCheckpoints) {
            val cp = BharatWorldData.checkpoints.getOrNull(activeCheckpointIndex)
            if (cp != null) {
                drawCircle(
                    color = PeacockTeal,
                    radius = 6f,
                    center = Offset(mapX(cp.x), mapZ(cp.z)),
                )
            }
        }

        // Player arrow + heading cone
        val px = mapX(playerX)
        val pz = mapZ(playerZ)
        val rad = Math.toRadians(playerYawDeg.toDouble())
        val fx = -sin(rad).toFloat()
        val fz = -cos(rad).toFloat()
        val rx = cos(rad).toFloat()
        val rz = -sin(rad).toFloat()

        val arrow = Path().apply {
            moveTo(px + fx * 10f, pz + fz * 10f)
            lineTo(px - fx * 6f - rx * 6f, pz - fz * 6f - rz * 6f)
            lineTo(px - fx * 6f + rx * 6f, pz - fz * 6f + rz * 6f)
            close()
        }
        drawPath(arrow, color = SaffronBright)
        drawCircle(color = IvoryText, radius = 2.6f, center = Offset(px, pz))
    }
}

fun formatTimeSeconds(sec: Float): String {
    val totalHundredths = (sec * 100f).toInt().coerceAtLeast(0)
    val mins = totalHundredths / 6000
    val remSec = (totalHundredths % 6000) / 100
    val hundredths = totalHundredths % 100
    return "%02d:%02d.%02d".format(mins, remSec, hundredths)
}
