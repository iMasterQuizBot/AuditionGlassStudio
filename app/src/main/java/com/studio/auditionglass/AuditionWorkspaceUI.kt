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

// 1. Adobe Audition Style Interactive Waveform View (with Selection, Cut, Trim, Silence & Undo)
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
                    text = if (pcmData.isEmpty()) "No Audio" else "${String.format("%.1f", pcmData.size / 48000f)}s",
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
                    // Selection Highlight Region
                    val sx = size.width * selStart.coerceIn(0f, 1f)
                    val ex = size.width * selEnd.coerceIn(0f, 1f)
                    drawRect(
                        color = GlassPalette.PurpleGlow.copy(alpha = 0.22f),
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

                    // Selection Borders & Playhead
                    drawLine(GlassPalette.PurpleGlow, Offset(sx, 0f), Offset(sx, size.height), 2.5f)
                    drawLine(GlassPalette.PurpleGlow, Offset(ex, 0f), Offset(ex, size.height), 2.5f)
                    val playX = size.width * progress.coerceIn(0f, 1f)
                    drawLine(GlassPalette.AmberWarm, Offset(playX, 0f), Offset(playX, size.height), 3f)
                }
            }
        }

        // Precision Start & End Selection Slider
        if (pcmData.isNotEmpty()) {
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

        // Pro Edit Toolbar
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

// 2. One-Tap Studio Presets Carousel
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

// 3. Interactive 8-Band Waves Q10/F6 Parametric EQ Panel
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

        // Live EQ Curve Visualization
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

        // 8 Band Sliders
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

// 4. Complete Waves Vocal Plugin Rack (Clarity, CLA-76, De-Esser, Fresh Air, H-Reverb, L2)
@Composable
fun WavesPluginRackPanel(
    state: DspState,
    onUpdate: (DspState) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Module 1: Clarity Spectral Noise Cleaner & De-Esser
        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("CLARITY SPECTRAL NOISE & DE-ESSER", color = GlassPalette.CyanGlow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Switch(
                    checked = state.noiseGateEnabled,
                    onCheckedChange = { onUpdate(state.copy(noiseGateEnabled = it)) }
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                StudioRotaryKnob("Low-Cut", state.hpfFreqHz, 20f..180f, "Hz", GlassPalette.CyanGlow) {
                    onUpdate(state.copy(hpfFreqHz = it))
                }
                StudioRotaryKnob("Gate Thr", state.noiseThresholdDb, -65f..-20f, "dB", GlassPalette.CyanGlow) {
                    onUpdate(state.copy(noiseThresholdDb = it))
                }
                StudioRotaryKnob("Clean Amt", state.noiseReductionAmt * 100f, 0f..100f, "%", GlassPalette.EmeraldMeter) {
                    onUpdate(state.copy(noiseReductionAmt = it / 100f))
                }
                StudioRotaryKnob("De-Esser", state.deEsserAmount * 100f, 0f..100f, "%", GlassPalette.AmberWarm) {
                    onUpdate(state.copy(deEsserAmount = it / 100f))
                }
            }
        }

        // Module 2: CLA-76 / RVox Vocal Compressor
        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("CLA-76 / RVOX COMPRESSOR", color = GlassPalette.AmberWarm, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Switch(
                    checked = state.compEnabled,
                    onCheckedChange = { onUpdate(state.copy(compEnabled = it)) }
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                StudioRotaryKnob("Threshold", state.compThresholdDb, -36f..-2f, "dB", GlassPalette.AmberWarm) {
                    onUpdate(state.copy(compThresholdDb = it))
                }
                StudioRotaryKnob("Ratio", state.compRatio, 1f..10f, ":1", GlassPalette.AmberWarm) {
                    onUpdate(state.copy(compRatio = it))
                }
                StudioRotaryKnob("Makeup", state.compMakeupDb, 0f..14f, "dB", GlassPalette.EmeraldMeter) {
                    onUpdate(state.copy(compMakeupDb = it))
                }
            }
        }

        // Module 3: Aphex Fresh Air, Tube Warmth & H-Reverb
        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("FRESH AIR, WARMTH & H-REVERB", color = GlassPalette.PurpleGlow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Switch(
                    checked = state.exciterEnabled,
                    onCheckedChange = { onUpdate(state.copy(exciterEnabled = it)) }
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                StudioRotaryKnob("Fresh Air", state.airAmount * 100f, 0f..100f, "%", GlassPalette.CyanGlow) {
                    onUpdate(state.copy(airAmount = it / 100f))
                }
                StudioRotaryKnob("Warmth", state.tubeWarmth * 100f, 0f..100f, "%", GlassPalette.AmberWarm) {
                    onUpdate(state.copy(tubeWarmth = it / 100f))
                }
                StudioRotaryKnob("Reverb", state.reverbMix * 100f, 0f..50f, "%", GlassPalette.PurpleGlow) {
                    onUpdate(state.copy(reverbMix = it / 100f))
                }
                StudioRotaryKnob("Delay", state.delayMix * 100f, 0f..40f, "%", GlassPalette.PurpleGlow) {
                    onUpdate(state.copy(delayMix = it / 100f))
                }
            }
        }

        // Module 4: L2 Broadcast Master Limiter
        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("L2 BROADCAST LIMITER (-0.3 dBFS)", color = GlassPalette.EmeraldMeter, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Switch(
                    checked = state.limiterEnabled,
                    onCheckedChange = { onUpdate(state.copy(limiterEnabled = it)) }
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Master Gain", color = GlassPalette.TextSecondary, fontSize = 12.sp, modifier = Modifier.width(84.dp))
                Slider(
                    value = state.masterGainDb,
                    onValueChange = { onUpdate(state.copy(masterGainDb = it)) },
                    valueRange = -12f..12f,
                    modifier = Modifier.weight(1f)
                )
                Text("${String.format("%.1f", state.masterGainDb)} dB", color = GlassPalette.TextPrimary, fontSize = 12.sp)
            }
        }
    }
}

// 5. Multi-Track BGM & Auto-Ducking Mixer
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
        Text("Vocal Level: ${(state.vocalVolume * 100).toInt()}%", color = GlassPalette.TextPrimary, fontSize = 12.sp)
        Slider(
            value = state.vocalVolume,
            onValueChange = { onUpdate(state.copy(vocalVolume = it)) },
            valueRange = 0f..1.5f
        )

        Text("BGM Music Level: ${(state.bgmVolume * 100).toInt()}%", color = GlassPalette.TextPrimary, fontSize = 12.sp)
        Slider(
            value = state.bgmVolume,
            onValueChange = { onUpdate(state.copy(bgmVolume = it)) },
            valueRange = 0f..1.0f
        )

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
    }
}
