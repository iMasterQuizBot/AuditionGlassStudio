package com.studio.auditionglass

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
                text = if (isRecording) "● RECORDING 48kHz PCM" else "WAVEFORM TIMELINE",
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
                .height(125.dp)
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
            GlassActionChip("Fade", Icons.Default.ShowChart, Modifier.weight(1f), onFade)
            GlassActionChip("Norm", Icons.Default.GraphicEq, Modifier.weight(1f), onNormalize)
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
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(vertical = 7.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = label, tint = GlassPalette.CyanGlow, modifier = Modifier.size(14.dp))
        Spacer(Modifier.height(2.dp))
        Text(label, color = GlassPalette.TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

@Composable
fun PresetsCarousel(
    selectedName: String?,
    onSelect: (StudioPreset) -> Unit,
    onResetClean: () -> Unit
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            val isClean = selectedName == null
            Column(
                modifier = Modifier
                    .width(115.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (isClean) Brush.linearGradient(
                            listOf(GlassPalette.EmeraldMeter.copy(0.25f), GlassPalette.EmeraldMeter.copy(0.10f))
                        ) else GlassPalette.GlassSurface
                    )
                    .border(
                        width = if (isClean) 1.5.dp else 1.dp,
                        color = if (isClean) GlassPalette.EmeraldMeter else Color.White.copy(0.12f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .clickable { onResetClean() }
                    .padding(10.dp)
            ) {
                Text("Clean / Dry", color = if (isClean) GlassPalette.EmeraldMeter else GlassPalette.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("Empty Rack", color = GlassPalette.TextSecondary, fontSize = 10.sp)
            }
        }
        items(StudioPresets.all) { preset ->
            val isSelected = preset.name == selectedName
            Column(
                modifier = Modifier
                    .width(160.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (isSelected) Brush.linearGradient(
                            listOf(GlassPalette.CyanGlow.copy(alpha = 0.25f), GlassPalette.PurpleGlow.copy(alpha = 0.20f))
                        ) else GlassPalette.GlassSurface
                    )
                    .border(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) GlassPalette.CyanGlow else Color.White.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .clickable { onSelect(preset) }
                    .padding(10.dp)
            ) {
                Text(
                    text = preset.name,
                    color = if (isSelected) GlassPalette.CyanGlow else GlassPalette.TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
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
fun AdobeAuditionEffectsRack(
    rackSlots: List<EffectType>,
    selectedSlot: EffectType?,
    state: DspState,
    onAddSlot: (EffectType) -> Unit,
    onRemoveSlot: (EffectType) -> Unit,
    onSelectSlot: (EffectType?) -> Unit,
    onUpdate: (DspState) -> Unit
) {
    var showAddMenu by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("EFFECTS RACK", color = GlassPalette.CyanGlow, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                    Text("${rackSlots.size} / ${EffectType.entries.size} Slots Active", color = GlassPalette.TextSecondary, fontSize = 10.sp)
                }

                Box {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(GlassPalette.CyanGlow.copy(0.22f))
                            .border(1.dp, GlassPalette.CyanGlow, RoundedCornerShape(10.dp))
                            .clickable { showAddMenu = true }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = GlassPalette.CyanGlow, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("ADD EFFECT", color = GlassPalette.CyanGlow, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    DropdownMenu(
                        expanded = showAddMenu,
                        onDismissRequest = { showAddMenu = false },
                        modifier = Modifier.background(Color(0xFF0E1629))
                    ) {
                        EffectType.entries.forEach { effect ->
                            val alreadyAdded = rackSlots.contains(effect)
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(
                                            text = effect.title,
                                            color = if (alreadyAdded) Color.Gray else GlassPalette.TextPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(effect.category, color = GlassPalette.CyanGlow.copy(0.7f), fontSize = 10.sp)
                                    }
                                },
                                enabled = !alreadyAdded,
                                onClick = {
                                    showAddMenu = false
                                    onAddSlot(effect)
                                }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            if (rackSlots.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(0.04f))
                        .border(1.dp, Color.White.copy(0.08f), RoundedCornerShape(12.dp))
                        .padding(vertical = 22.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Rack is Empty — Tap '+ ADD EFFECT' or pick a Preset above",
                        color = GlassPalette.TextSecondary,
                        fontSize = 11.sp
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    rackSlots.forEachIndexed { index, effect ->
                        val isOn = isEffectEnabled(effect, state)
                        val isExpanded = selectedSlot == effect

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isExpanded) GlassPalette.CyanGlow.copy(0.16f)
                                    else Color(0xFF0A1120)
                                )
                                .border(
                                    width = if (isExpanded) 1.2.dp else 1.dp,
                                    color = if (isExpanded) GlassPalette.CyanGlow else Color.White.copy(0.10f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { onSelectSlot(if (isExpanded) null else effect) }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${index + 1}",
                                color = GlassPalette.TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.width(18.dp)
                            )

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(if (isOn) GlassPalette.EmeraldMeter.copy(0.25f) else Color.White.copy(0.06f))
                                    .border(1.dp, if (isOn) GlassPalette.EmeraldMeter else Color.Gray, CircleShape)
                                    .clickable { onUpdate(toggleEffect(effect, state, !isOn)) }
                            ) {
                                Icon(
                                    Icons.Default.PowerSettingsNew,
                                    contentDescription = "Power",
                                    tint = if (isOn) GlassPalette.EmeraldMeter else Color.Gray,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            Spacer(Modifier.width(10.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = effect.title,
                                    color = if (isOn) GlassPalette.TextPrimary else Color.Gray,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                                Text(
                                    text = if (isExpanded) "Editing Controls ▼" else "Tap to Edit",
                                    color = if (isExpanded) GlassPalette.CyanGlow else GlassPalette.TextSecondary,
                                    fontSize = 10.sp
                                )
                            }

                            IconButton(
                                onClick = { onRemoveSlot(effect) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Remove", tint = GlassPalette.CrimsonPeak, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        if (selectedSlot != null && rackSlots.contains(selectedSlot)) {
            EffectDetailEditor(selectedSlot, state, onUpdate)
        }
    }
}

private fun isEffectEnabled(type: EffectType, s: DspState): Boolean = when (type) {
    EffectType.NOISE_CLEANER -> s.noiseGateEnabled
    EffectType.PARAMETRIC_EQ -> s.eqEnabled
    EffectType.DE_ESSER -> s.deEsserEnabled
    EffectType.COMPRESSOR -> s.compEnabled
    EffectType.AIR_WARMTH -> s.exciterEnabled
    EffectType.DEEP_VOICE -> s.deepVoiceEnabled
    EffectType.CRISP_AIR -> s.crispAirEnabled
    EffectType.TAPE_STEREO -> s.tapeEnabled
    EffectType.REVERB_DELAY -> s.reverbEnabled
    EffectType.LIMITER -> s.limiterEnabled
}

fun toggleEffect(type: EffectType, s: DspState, enable: Boolean): DspState = when (type) {
    EffectType.NOISE_CLEANER -> s.copy(noiseGateEnabled = enable)
    EffectType.PARAMETRIC_EQ -> s.copy(eqEnabled = enable)
    EffectType.DE_ESSER -> s.copy(deEsserEnabled = enable)
    EffectType.COMPRESSOR -> s.copy(compEnabled = enable)
    EffectType.AIR_WARMTH -> s.copy(exciterEnabled = enable)
    EffectType.DEEP_VOICE -> s.copy(deepVoiceEnabled = enable)
    EffectType.CRISP_AIR -> s.copy(crispAirEnabled = enable)
    EffectType.TAPE_STEREO -> s.copy(tapeEnabled = enable)
    EffectType.REVERB_DELAY -> s.copy(reverbEnabled = enable)
    EffectType.LIMITER -> s.copy(limiterEnabled = enable)
}

@Composable
fun EffectDetailEditor(
    type: EffectType,
    state: DspState,
    onUpdate: (DspState) -> Unit
) {
    when (type) {
        EffectType.CRISP_AIR -> LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("BIGG BOSS CRISP AIR & PRESENCE (0%–200%)", color = GlassPalette.CyanGlow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            StudioEffectSlider("Vocal Bite / Presence (4.2kHz)", state.crispPresence * 100f, 0f..200f, "%", GlassPalette.CyanGlow, state.crispAirEnabled) {
                onUpdate(state.copy(crispPresence = it / 100f))
            }
            StudioEffectSlider("Ultra-Crisp Studio Air (12kHz+)", state.crispAir * 100f, 0f..200f, "%", GlassPalette.EmeraldMeter, state.crispAirEnabled) {
                onUpdate(state.copy(crispAir = it / 100f))
            }
        }
        EffectType.DEEP_VOICE -> LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("DEEP VOICE & SUB-BASS RESONATOR", color = GlassPalette.PurpleGlow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            StudioEffectSlider("Sub-Harmonic Deep Bass", state.deepSubAmount * 100f, 0f..200f, "%", GlassPalette.PurpleGlow, state.deepVoiceEnabled) {
                onUpdate(state.copy(deepSubAmount = it / 100f))
            }
            StudioEffectSlider("Chest Resonance Boom (95Hz)", state.deepChestDb, 0f..18f, " dB", GlassPalette.AmberWarm, state.deepVoiceEnabled) {
                onUpdate(state.copy(deepChestDb = it))
            }
        }
        EffectType.TAPE_STEREO -> LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("ANALOG TAPE & STEREO BODY", color = GlassPalette.AmberWarm, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            StudioEffectSlider("Film Tape Saturation Drive", state.tapeDrive * 100f, 0f..200f, "%", GlassPalette.AmberWarm, state.tapeEnabled) {
                onUpdate(state.copy(tapeDrive = it / 100f))
            }
            StudioEffectSlider("Stereo Widener (Big Voice)", state.stereoWidth * 100f, 0f..100f, "%", GlassPalette.CyanGlow, state.tapeEnabled) {
                onUpdate(state.copy(stereoWidth = it / 100f))
            }
        }
        EffectType.PARAMETRIC_EQ -> ParametricEqPanel(state, onUpdate)
        EffectType.NOISE_CLEANER -> LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("CLARITY SPECTRAL NOISE CLEANER (HIGH RANGE)", color = GlassPalette.CyanGlow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            StudioEffectSlider("Low-Cut Rumble Filter", state.hpfFreqHz, 20f..500f, " Hz", GlassPalette.CyanGlow, state.noiseGateEnabled) {
                onUpdate(state.copy(hpfFreqHz = it))
            }
            StudioEffectSlider("Noise Threshold", state.noiseThresholdDb, -70f..-5f, " dB", GlassPalette.CyanGlow, state.noiseGateEnabled) {
                onUpdate(state.copy(noiseThresholdDb = it))
            }
            StudioEffectSlider("Reduction Strength", state.noiseReductionAmt * 100f, 0f..100f, "%", GlassPalette.EmeraldMeter, state.noiseGateEnabled) {
                onUpdate(state.copy(noiseReductionAmt = it / 100f))
            }
        }
        EffectType.DE_ESSER -> LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("SIBILANCE DE-ESSER (HIGH RANGE)", color = GlassPalette.AmberWarm, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            StudioEffectSlider("Target Frequency", state.deEsserFreqHz, 2000f..12000f, " Hz", GlassPalette.AmberWarm, state.deEsserEnabled) {
                onUpdate(state.copy(deEsserFreqHz = it))
            }
            StudioEffectSlider("De-Esser Strength", state.deEsserAmount * 100f, 0f..100f, "%", GlassPalette.AmberWarm, state.deEsserEnabled) {
                onUpdate(state.copy(deEsserAmount = it / 100f))
            }
        }
        EffectType.COMPRESSOR -> LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("CLA-76 / RVOX COMPRESSOR (HIGH RANGE)", color = GlassPalette.AmberWarm, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            StudioEffectSlider("Threshold", state.compThresholdDb, -60f..0f, " dB", GlassPalette.AmberWarm, state.compEnabled) {
                onUpdate(state.copy(compThresholdDb = it))
            }
            StudioEffectSlider("Compression Ratio", state.compRatio, 1f..20f, ":1", GlassPalette.AmberWarm, state.compEnabled) {
                onUpdate(state.copy(compRatio = it))
            }
            StudioEffectSlider("Makeup Punch Gain", state.compMakeupDb, 0f..30f, " dB", GlassPalette.EmeraldMeter, state.compEnabled) {
                onUpdate(state.copy(compMakeupDb = it))
            }
        }
        EffectType.AIR_WARMTH -> LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("APHEX FRESH AIR & TUBE WARMTH (0%–200%)", color = GlassPalette.CyanGlow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            StudioEffectSlider("Fresh Air Sparkle", state.airAmount * 100f, 0f..200f, "%", GlassPalette.CyanGlow, state.exciterEnabled) {
                onUpdate(state.copy(airAmount = it / 100f))
            }
            StudioEffectSlider("Analog Tube Warmth", state.tubeWarmth * 100f, 0f..200f, "%", GlassPalette.AmberWarm, state.exciterEnabled) {
                onUpdate(state.copy(tubeWarmth = it / 100f))
            }
        }
        EffectType.REVERB_DELAY -> LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("H-REVERB & STEREO DELAY (HIGH RANGE)", color = GlassPalette.PurpleGlow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            StudioEffectSlider("Reverb Mix", state.reverbMix * 100f, 0f..100f, "%", GlassPalette.PurpleGlow, state.reverbEnabled) {
                onUpdate(state.copy(reverbMix = it / 100f))
            }
            StudioEffectSlider("Room Decay / Size", state.reverbDecay * 100f, 5f..99f, "%", GlassPalette.PurpleGlow, state.reverbEnabled) {
                onUpdate(state.copy(reverbDecay = it / 100f))
            }
            StudioEffectSlider("Echo / Delay Mix", state.delayMix * 100f, 0f..100f, "%", GlassPalette.CyanGlow, state.reverbEnabled) {
                onUpdate(state.copy(delayMix = it / 100f))
            }
            StudioEffectSlider("Delay Time", state.delayTimeMs, 30f..950f, " ms", GlassPalette.CyanGlow, state.reverbEnabled) {
                onUpdate(state.copy(delayTimeMs = it))
            }
        }
        EffectType.LIMITER -> LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("L2 BROADCAST LIMITER (±24 dB RANGE)", color = GlassPalette.EmeraldMeter, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            StudioEffectSlider("Master Output Gain", state.masterGainDb, -24f..24f, " dB", GlassPalette.EmeraldMeter, true) {
                onUpdate(state.copy(masterGainDb = it))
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
            Text("Q10 / F6 PARAMETRIC EQ (±24 dB)", color = GlassPalette.CyanGlow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text(
                "Reset Flat",
                color = GlassPalette.AmberWarm,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable {
                    onUpdate(state.copy(eqGains = listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)))
                }
            )
        }

        Spacer(Modifier.height(8.dp))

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
                val y = midY - (gain / 24f) * (midY * 0.88f)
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
                    value = gain.coerceIn(-24f, 24f),
                    onValueChange = { newVal ->
                        val updated = state.eqGains.toMutableList()
                        updated[index] = newVal
                        onUpdate(state.copy(eqGains = updated))
                    },
                    valueRange = -24f..24f,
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
                    modifier = Modifier.width(42.dp)
                )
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
        StudioEffectSlider("Vocal Level", state.vocalVolume * 100f, 0f..200f, "%", GlassPalette.CyanGlow) {
            onUpdate(state.copy(vocalVolume = it / 100f))
        }
        StudioEffectSlider("BGM Music Level", state.bgmVolume * 100f, 0f..150f, "%", GlassPalette.PurpleGlow) {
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

        StudioEffectSlider("Ducking Depth", state.duckAmount * 100f, 0f..98f, "%", GlassPalette.AmberWarm, state.autoDuckEnabled) {
            onUpdate(state.copy(duckAmount = it / 100f))
        }
    }
}
