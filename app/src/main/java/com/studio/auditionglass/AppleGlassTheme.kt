package com.studio.auditionglass

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object GlassPalette {
    val DeepSpaceBg = Brush.verticalGradient(
        colors = listOf(Color(0xFF060913), Color(0xFF0B1224), Color(0xFF05070E))
    )
    val GlassSurface = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.13f),
            Color.White.copy(alpha = 0.04f)
        )
    )
    val GlassBorder = Brush.linearGradient(
        colors = listOf(
            Color(0xFF7CE8FF).copy(alpha = 0.45f),
            Color.White.copy(alpha = 0.10f),
            Color(0xFF9E7BFF).copy(alpha = 0.35f)
        )
    )
    val CyanGlow = Color(0xFF38E8FF)
    val PurpleGlow = Color(0xFFA678FF)
    val AmberWarm = Color(0xFFFFB84D)
    val EmeraldMeter = Color(0xFF2EFF9B)
    val CrimsonPeak = Color(0xFFFF4560)
    val TextPrimary = Color(0xFFF3F7FF)
    val TextSecondary = Color(0xFF9AA8C7)
}

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    contentPadding: Dp = 14.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Column(
        modifier = modifier
            .clip(shape)
            .background(GlassPalette.GlassSurface)
            .border(width = 1.dp, brush = GlassPalette.GlassBorder, shape = shape)
            .padding(contentPadding),
        content = content
    )
}

// 100% Responsive Precision Studio Slider (Zero Scroll Conflict, Instant Real-Time Control)
@Composable
fun StudioEffectSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    unit: String = "",
    accentColor: Color = GlassPalette.CyanGlow,
    enabled: Boolean = true,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = if (enabled) GlassPalette.TextSecondary else Color.Gray,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "${String.format("%.1f", value)}$unit",
                color = if (enabled) accentColor else Color.Gray,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth().height(30.dp),
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor,
                inactiveTrackColor = Color.White.copy(alpha = 0.14f)
            )
        )
    }
}

// Broadcast Live Peak & Gain Reduction Meter
@Composable
fun StudioLevelMeter(
    label: String,
    level: Float,
    isGainReduction: Boolean = false,
    modifier: Modifier = Modifier
) {
    val clamped = level.coerceIn(0f, 1f)
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, color = GlassPalette.TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
            Text(
                text = if (isGainReduction) "-${String.format("%.1f", clamped * 18f)} dB" else "${(clamped * 100).toInt()}%",
                color = if (isGainReduction) GlassPalette.AmberWarm else GlassPalette.CyanGlow,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(4.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
        ) {
            drawRoundRect(
                color = Color.White.copy(alpha = 0.10f),
                cornerRadius = CornerRadius(4.dp.toPx())
            )
            val barBrush = if (isGainReduction) {
                Brush.horizontalGradient(listOf(GlassPalette.AmberWarm, GlassPalette.CrimsonPeak))
            } else {
                Brush.horizontalGradient(listOf(GlassPalette.EmeraldMeter, GlassPalette.CyanGlow, GlassPalette.CrimsonPeak))
            }
            drawRoundRect(
                brush = barBrush,
                size = Size(size.width * clamped, size.height),
                cornerRadius = CornerRadius(4.dp.toPx())
            )
        }
    }
}
