package com.studio.auditionglass

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs

@Composable
fun AuditionWaveformPanel(
    pcmData: FloatArray,
    progress: Float,
    selStart: Float,
    selEnd: Float,
    canUndo: Boolean,
    isRecording: Boolean,
    recordingLevel: Float,
    onSelectionChange: (Float, Float) -> Unit,
    onSeek: (Float) -> Unit,
    onTrim: () -> Unit,
    onCut: () -> Unit,
    onSilence: () -> Unit,
    onFade: () -> Unit,
    onNormalize: () -> Unit,
    onUndo: () -> Unit
) {
    val totalSec = pcmData.size / 48000f

    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isRecording) "● RECORDING 48kHz STUDIO PCM" else "AUDITION WAVEFORM",
                color = if (isRecording) GlassPalette.CrimsonPeak else GlassPalette.CyanGlow,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (canUndo) {
                    Text(
                        text = "↺ UNDO",
                        color = GlassPalette.AmberWarm,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { onUndo() }
                    )
                }
                Text(
                    text = if (pcmData.isEmpty()) "No Audio" else "${String.format("%.1f", totalSec)}s",
                    color = GlassPalette.TextSecondary,
                    fontSize = 11.sp
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF04070F))
                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                .pointerInput(pcmData.size) {
                    detectTapGestures { offset ->
                        if (pcmData.isNotEmpty() && size.width > 0) {
                            onSeek((offset.x / size.width).coerceIn(0f, 1f))
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(vertical = 8.dp)) {
                val midY = size.height / 2f
                drawLine(Color.White.copy(alpha = 0.12f), Offset(0f, midY), Offset(size.width, midY), 1f)

                if (isRecording) {
                    val barH = (recordingLevel * size.height * 0.85f).coerceAtLeast(6f)
                    drawLine(
                        color = GlassPalette.CrimsonPeak,
                        start = Offset(size.width * 0.5f, midY - barH / 2f),
                        end = Offset(size.width * 0.5f, midY + barH / 2f),
                        strokeWidth = 10f,
                        cap = StrokeCap.Round
                    )
                } else if (pcmData.isNotEmpty()) {
                    val sx = size.width * selStart.coerceIn(0f, 1f)
                    val ex = size.width * selEnd.coerceIn(0f, 1f)
                    drawRect(
                        color = GlassPalette.PurpleGlow.copy(alpha = 0.24f),
                        topLeft = Offset(sx, 0f),
                        size = Size((ex - sx).coerceAtLeast(2f), size.height)
                    )

                    val barCount = 140
                    val step = (pcmData.size / barCount).coerceAtLeast(1)
                    val barWidth = size.width / barCount
                    for (i in 0 until barCount) {
                        var peak = 0f
                        val startIdx = i * step
                        val endIdx = (startIdx + step).coerceAtMost(pcmData.size)
                        for (j in startIdx until endIdx step 4) {
                            val a = abs(pcmData[j])
                            if (a > peak) peak = a
                        }
                        val x = i * barWidth + barWidth / 2f
                        val halfH = (peak * midY * 0.92f).coerceAtLeast(2f)
                        val ratio = i.toFloat() / barCount
                        drawLine(
                            color = if (ratio <= progress) GlassPalette.CyanGlow else Color(0xFF2B6F8A),
                            start = Offset(x, midY - halfH),
                            end = Offset(x, midY + halfH),
                            strokeWidth = (barWidth * 0.62f).coerceAtLeast(1.5f),
                            cap = StrokeCap.Round
                        )
                    }

                    drawLine(GlassPalette.PurpleGlow, Offset(sx, 0f), Offset(sx, size.height), 2.5f)
                    drawLine(GlassPalette.PurpleGlow, Offset(ex, 0f), Offset(ex, size.height), 2.5f)
                    val playX = size.width * progress.coerceIn(0f, 1f)
                    drawLine(GlassPalette.AmberWarm, Offset(playX, 0f), Offset(playX, size.height), 3f)
                }
            }
        }

        if (pcmData.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    "Selection: ${String.format("%.1f", selStart * totalSec)}s – ${String.format("%.1f", selEnd * totalSec)}s",
                    color = GlassPalette.PurpleGlow,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text("Drag handles to Trim / Cut", color = GlassPalette.TextSecondary, fontSize = 10.sp)
            }
            RangeSlider(
                value = selStart..selEnd,
                onValueChange = { range -> onSelectionChange(range.start, range.endInclusive) },
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = GlassPalette.PurpleGlow,
                    activeTrackColor = GlassPalette.PurpleGlow
                )
            )
        } else {
            Spacer(Modifier.height(10.dp))
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GlassActionChip("Trim", Icons.Default.Crop, Modifier.weight(1f), onTrim)
            GlassActionChip("Cut", Icons.Default.ContentCut, Modifier.weight(1f), onCut)
            GlassActionChip("Silence", Icons.Default.VolumeOff, Modifier.weight(1f), onSilence)
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GlassActionChip("Fade I/O", Icons.Default.ShowChart, Modifier.weight(1f), onFade)
            GlassActionChip("Normalize", Icons.Default.GraphicEq, Modifier.weight(1f), onNormalize)
        }
    }
}

@Composable
fun GlassActionChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = GlassPalette.CyanGlow, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, color = GlassPalette.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun PresetsCarousel(
    selectedName: String,
    onSelect: (StudioPreset) -> Unit
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(StudioPresets.all) { preset ->
            val isSelected = preset.name == selectedName
            Column(
                modifier = Modifier
                    .width(168.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (isSelected) Brush.linearGradient(
                            listOf(GlassPalette.CyanGlow.copy(alpha = 0.25f), GlassPalette.PurpleGlow.copy(alpha = 0.20f))
                        ) else GlassPalette.GlassSurface
                    )
                    .border(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) GlassPalette.CyanGlow else Color.White.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(16.dp)
                    )
                    .clickable { onSelect(preset) }
                    .padding(12.dp)
            ) {
                Text(
                    text = preset.name,
                    color = if (isSelected) GlassPalette.CyanGlow else GlassPalette.TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = preset.subtitle,
                    color = GlassPalette.TextSecondary,
                    fontSize = 10.sp,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun ParametricEqPanel(
    state: DspState,
    onUpdate: (DspState) -> Unit
) {
    val freqLabels = listOf("60", "120", "280", "600", "1.5k", "3.5k", "7k", "12k")

    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Q10 / F6 PARAMETRIC EQ", color = GlassPalette.CyanGlow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Switch(
                checked = state.eqEnabled,
                onCheckedChange = { onUpdate(state.copy(eqEnabled = it)) },
                colors = SwitchDefaults.colors(checkedThumbColor = GlassPalette.CyanGlow)
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(95.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF04070F))
                .padding(8.dp)
        ) {
            val midY = size.height / 2f
            drawLine(Color.White.copy(alpha = 0.15f), Offset(0f, midY), Offset(size.width, midY), 1f)

            val path = Path()
            val stepX = size.width / 7f
            state.eqGains.forEachIndexed { idx, gain ->
                val x = idx * stepX
                val y = midY - (gain / 12f) * (midY * 0.85f)
                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                drawCircle(GlassPalette.CyanGlow, radius = 5f, center = Offset(x, y))
            }
            drawPath(
                path = path,
                color = if (state.eqEnabled) GlassPalette.CyanGlow else Color.Gray,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        Spacer(Modifier.height(10.dp))

        state.eqGains.forEachIndexed { index, gain ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "${freqLabels[index]}Hz",
                    color = GlassPalette.TextSecondary,
                    fontSize = 11.sp,
                    modifier = Modifier.width(46.dp)
                )
                Slider(
                    value = gain,
                    onValueChange = { newVal ->
                        val updated = state.eqGains.toMutableList()
                        updated[index] = newVal
                        onUpdate(state.copy(eqGains = updated))
                    },
                    valueRange = -12f..12f,
                    enabled = state.eqEnabled,
                    modifier = Modifier.weight(1f),
                    colors = SliderDefaults.colors(
                        thumbColor = GlassPalette.CyanGlow,
                        activeTrackColor = GlassPalette.CyanGlow
                    )
                )
                Text(
                    text = "${if (gain >= 0) "+" else ""}${String.format("%.1f", gain)}",
                    color = GlassPalette.TextPrimary,
                    fontSize = 11.sp,
                    modifier = Modifier.width(38.dp)
                )
            }
        }
    }
}

@Composable
fun WavesPluginRackPanel(
    state: DspState,
    onUpdate: (DspState) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Clarity Spectral Noise Cleaner
        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("1. CLARITY SPECTRAL NOISE CLEANER", color = GlassPalette.CyanGlow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Switch(
                    checked = state.noiseGateEnabled,
                    onCheckedChange = { onUpdate(state.copy(noiseGateEnabled = it)) }
                )
            }
            StudioEffectSlider("Low-Cut Rumble Filter", state.hpfFreqHz, 20f..200f, " Hz", GlassPalette.CyanGlow, state.noiseGateEnabled) {
                onUpdate(state.copy(hpfFreqHz = it))
            }
            StudioEffectSlider("Noise Threshold", state.noiseThresholdDb, -60f..-12f, " dB", GlassPalette.CyanGlow, state.noiseGateEnabled) {
                onUpdate(state.copy(noiseThresholdDb = it))
            }
            StudioEffectSlider("Noise Reduction Strength", state.noiseReductionAmt * 100f, 0f..100f, "%", GlassPalette.EmeraldMeter, state.noiseGateEnabled) {
                onUpdate(state.copy(noiseReductionAmt = it / 100f))
            }
        }

        // 2. Sibilance Split-Band De-Esser
        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("2. SIBILANCE DE-ESSER ('S'/'SH' CONTROL)", color = GlassPalette.AmberWarm, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Switch(
                    checked = state.deEsserEnabled,
                    onCheckedChange = { onUpdate(state.copy(deEsserEnabled = it)) }
                )
            }
            StudioEffectSlider("Target Frequency", state.deEsserFreqHz, 4000f..9500f, " Hz", GlassPalette.AmberWarm, state.deEsserEnabled) {
                onUpdate(state.copy(deEsserFreqHz = it))
            }
            StudioEffectSlider("De-Esser Amount", state.deEsserAmount * 100f, 0f..100f, "%", GlassPalette.AmberWarm, state.deEsserEnabled) {
                onUpdate(state.copy(deEsserAmount = it / 100f))
            }
        }

        // 3. CLA-76 / RVox Vocal Compressor
        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("3. CLA-76 / RVOX COMPRESSOR", color = GlassPalette.AmberWarm, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Switch(
                    checked = state.compEnabled,
                    onCheckedChange = { onUpdate(state.copy(compEnabled = it)) }
                )
            }
            StudioEffectSlider("Threshold", state.compThresholdDb, -40f..-2f, " dB", GlassPalette.AmberWarm, state.compEnabled) {
                onUpdate(state.copy(compThresholdDb = it))
            }
            StudioEffectSlider("Compression Ratio", state.compRatio, 1f..12f, ":1", GlassPalette.AmberWarm, state.compEnabled) {
                onUpdate(state.copy(compRatio = it))
            }
            StudioEffectSlider("Makeup Punch Gain", state.compMakeupDb, 0f..18f, " dB", GlassPalette.EmeraldMeter, state.compEnabled) {
                onUpdate(state.copy(compMakeupDb = it))
            }
        }

        // 4. Aphex Fresh Air & Analog Tube Warmth
        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("4. APHEX FRESH AIR & TUBE WARMTH", color = GlassPalette.CyanGlow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Switch(
                    checked = state.exciterEnabled,
                    onCheckedChange = { onUpdate(state.copy(exciterEnabled = it)) }
                )
            }
            StudioEffectSlider("Fresh Air Sparkle (8kHz+)", state.airAmount * 100f, 0f..100f, "%", GlassPalette.CyanGlow, state.exciterEnabled) {
                onUpdate(state.copy(airAmount = it / 100f))
            }
            StudioEffectSlider("Analog Tube Warmth", state.tubeWarmth * 100f, 0f..100f, "%", GlassPalette.AmberWarm, state.exciterEnabled) {
                onUpdate(state.copy(tubeWarmth = it / 100f))
            }
        }

        // 5. H-Reverb & Stereo Delay (Dedicated Switch & Full Controls)
        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("5. H-REVERB & STEREO DELAY", color = GlassPalette.PurpleGlow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Switch(
                    checked = state.reverbEnabled,
                    onCheckedChange = { onUpdate(state.copy(reverbEnabled = it)) }
                )
            }
            StudioEffectSlider("Reverb Mix", state.reverbMix * 100f, 0f..60f, "%", GlassPalette.PurpleGlow, state.reverbEnabled) {
                onUpdate(state.copy(reverbMix = it / 100f))
            }
            StudioEffectSlider("Room Decay / Size", state.reverbDecay * 100f, 10f..95f, "%", GlassPalette.PurpleGlow, state.reverbEnabled) {
                onUpdate(state.copy(reverbDecay = it / 100f))
            }
            StudioEffectSlider("Echo / Delay Mix", state.delayMix * 100f, 0f..50f, "%", GlassPalette.CyanGlow, state.reverbEnabled) {
                onUpdate(state.copy(delayMix = it / 100f))
            }
            StudioEffectSlider("Delay Time", state.delayTimeMs, 80f..550f, " ms", GlassPalette.CyanGlow, state.reverbEnabled) {
                onUpdate(state.copy(delayTimeMs = it))
            }
        }

        // 6. L2 Broadcast Master Limiter
        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("6. L2 BROADCAST LIMITER (-0.3 dBFS)", color = GlassPalette.EmeraldMeter, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Switch(
                    checked = state.limiterEnabled,
                    onCheckedChange = { onUpdate(state.copy(limiterEnabled = it)) }
                )
            }
            StudioEffectSlider("Master Output Gain", state.masterGainDb, -12f..15f, " dB", GlassPalette.EmeraldMeter, true) {
                onUpdate(state.copy(masterGainDb = it))
            }
        }
    }
}

@Composable
fun MultiTrackMixerPanel(
    state: DspState,
    hasBgm: Boolean,
    onImportBgm: () -> Unit,
    onClearBgm: () -> Unit,
    onUpdate: (DspState) -> Unit
) {
    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
        Text("MULTI-TRACK MIXER (VOCAL + 48kHz BGM)", color = GlassPalette.CyanGlow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onImportBgm,
                colors = ButtonDefaults.buttonColors(containerColor = GlassPalette.PurpleGlow.copy(alpha = 0.35f)),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.LibraryMusic, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (hasBgm) "Change BGM" else "Import BGM Track", fontSize = 12.sp)
            }
            if (hasBgm) {
                OutlinedButton(onClick = onClearBgm) {
                    Text("Remove", color = GlassPalette.CrimsonPeak, fontSize = 12.sp)
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        StudioEffectSlider("Vocal Level", state.vocalVolume * 100f, 0f..150f, "%", GlassPalette.CyanGlow) {
            onUpdate(state.copy(vocalVolume = it / 100f))
        }
        StudioEffectSlider("BGM Music Level", state.bgmVolume * 100f, 0f..100f, "%", GlassPalette.PurpleGlow) {
            onUpdate(state.copy(bgmVolume = it / 100f))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Broadcast Auto-Ducking", color = GlassPalette.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text("Automatically lowers BGM when you speak", color = GlassPalette.TextSecondary, fontSize = 11.sp)
            }
            Switch(
                checked = state.autoDuckEnabled,
                onCheckedChange = { onUpdate(state.copy(autoDuckEnabled = it)) }
            )
        }

        StudioEffectSlider("Ducking Depth", state.duckAmount * 100f, 0f..95f, "%", GlassPalette.AmberWarm, state.autoDuckEnabled) {
            onUpdate(state.copy(duckAmount = it / 100f))
        }
    }
}
