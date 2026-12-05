package com.studio.auditionglass

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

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

// Waves-Style GPU Rotary Studio Knob (Drag Up/Down to adjust smoothly)
@Composable
fun StudioRotaryKnob(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    unit: String = "",
    accentColor: Color = GlassPalette.CyanGlow,
    onValueChange: (Float) -> Unit
) {
    val normalized = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start)).coerceIn(0f, 1f)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(74.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(56.dp)
                .pointerInput(valueRange) {
                    detectVerticalDragGestures { _, dragAmount ->
                        val delta = (-dragAmount / 180f) * (valueRange.endInclusive - valueRange.start)
                        onValueChange((value + delta).coerceIn(valueRange.start, valueRange.endInclusive))
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeW = 5.dp.toPx()
                val pad = strokeW / 2f + 2f
                val arcSize = Size(size.width - pad * 2, size.height - pad * 2)

                // Background Track
                drawArc(
                    color = Color.White.copy(alpha = 0.12f),
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = Offset(pad, pad),
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
                // Glowing Value Arc
                drawArc(
                    color = accentColor,
                    startAngle = 135f,
                    sweepAngle = 270f * normalized,
                    useCenter = false,
                    topLeft = Offset(pad, pad),
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
                // Frosted Inner Dial
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF1F2B44), Color(0xFF0C1220))
                    ),
                    radius = size.minDimension * 0.34f
                )
                // Indicator Needle
                val angleRad = (135.0 + 270.0 * normalized) * PI / 180.0
                val r = size.minDimension * 0.28f
                val cx = size.width / 2f
                val cy = size.height / 2f
                drawLine(
                    color = Color.White,
                    start = Offset(cx, cy),
                    end = Offset(cx + (cos(angleRad) * r).toFloat(), cy + (sin(angleRad) * r).toFloat()),
                    strokeWidth = 2.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            color = GlassPalette.TextSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
        Text(
            text = "${String.format("%.1f", value)}$unit",
            color = GlassPalette.TextPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

// Broadcast Live Peak & Gain Reduction Meter
@Composable
fun StudioLevelMeter(
    label: String,
    level: Float, // 0.0 to 1.0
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
