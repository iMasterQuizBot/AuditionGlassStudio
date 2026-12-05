package com.studio.auditionglass

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (canUndo) {
                    Text("↺ UNDO", color = GlassPalette.AmberWarm, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { onUndo() })
                }
                Text(if (pcmData.isEmpty()) "No Audio" else "${String.format("%.1f", totalSec)}s", color = GlassPalette.TextSecondary, fontSize = 11.sp)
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
                        if (pcmData.isNotEmpty() && size.width > 0) onSeek((offset.x / size.width).coerceIn(0f, 1f))
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(vertical = 8.dp)) {
                val midY = size.height / 2f
                drawLine(Color.White.copy(alpha = 0.12f), Offset(0f, midY), Offset(size.width, midY), 1f)

                if (isRecording) {
                    val barH = (recordingLevel * size.height * 0.85f).coerceAtLeast(6f)
                    drawLine(GlassPalette.CrimsonPeak, Offset(size.width * 0.5f, midY - barH / 2f), Offset(size.width * 0.5f, midY + barH / 2f), 10f, StrokeCap.Round)
                } else if (pcmData.isNotEmpty()) {
                    val sx = size.width * selStart.coerceIn(0f, 1f)
                    val ex = size.width * selEnd.coerceIn(0f, 1f)
                    drawRect(GlassPalette.PurpleGlow.copy(alpha = 0.24f), Offset(sx, 0f), Size((ex - sx).coerceAtLeast(2f), size.height))

                    val barCount = 140
                    val step = (pcmData.size / barCount).coerceAtLeast(1)
                    val barWidth = size.width / barCount
                    for (i in 0 until barCount) {
                        var peak = 0f
                        val startIdx = i * step
                        val endIdx = (startIdx + step).coerceAtMost(pcmData.size)
                        for (j in startIdx until endIdx step 4) {
                            val a = abs(pcmData[j]); if (a > peak) peak = a
                        }
                        val x = i * barWidth + barWidth / 2f
                        val halfH = (peak * midY * 0.92f).coerceAtLeast(2f)
                        drawLine(
                            color = if ((i.toFloat() / barCount) <= progress) GlassPalette.CyanGlow else Color(0xFF2B6F8A),
                            start = Offset(x, midY - halfH), end = Offset(x, midY + halfH),
                            strokeWidth = (barWidth * 0.62f).coerceAtLeast(1.5f), cap = StrokeCap.Round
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
                Text("Selection: ${String.format("%.1f", selStart * totalSec)}s – ${String.format("%.1f", selEnd * totalSec)}s", color = GlassPalette.PurpleGlow, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                Text("Drag handles to Trim / Cut", color = GlassPalette.TextSecondary, fontSize = 10.sp)
            }
            RangeSlider(
                value = selStart..selEnd,
                onValueChange = { range -> onSelectionChange(range.start, range.endInclusive) },
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(thumbColor = GlassPalette.PurpleGlow, activeTrackColor = GlassPalette.PurpleGlow)
            )
        } else Spacer(Modifier.height(10.dp))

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
fun GlassActionChip(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(vertical = 7.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, tint = GlassPalette.CyanGlow, modifier = Modifier.size(14.dp))
        Spacer(Modifier.height(2.dp))
        Text(label, color = GlassPalette.TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

@Composable
fun AdobeAuditionEffectsRack(
    rackSlots: List<EffectType>,
    selectedSlot: EffectType?,
    activePresetName: String?,
    state: DspState,
    onOpenPresets: () -> Unit,
    onSavePresetClick: () -> Unit,
    onAddSlot: (EffectType) -> Unit,
    onRemoveSlot: (EffectType) -> Unit,
    onSelectSlot: (EffectType?) -> Unit,
    onUpdate: (DspState) -> Unit
) {
    var showAddEffectDialog by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            // Top Row: Preset Picker + Save Preset
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF0A1120))
                        .border(1.dp, GlassPalette.PurpleGlow.copy(0.6f), RoundedCornerShape(10.dp))
                        .clickable { onOpenPresets() }
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Tune, contentDescription = null, tint = GlassPalette.PurpleGlow, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(activePresetName ?: "Presets: Clean / Empty", color = GlassPalette.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                    Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = GlassPalette.PurpleGlow)
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(GlassPalette.AmberWarm.copy(0.20f))
                        .border(1.dp, GlassPalette.AmberWarm, RoundedCornerShape(10.dp))
                        .clickable { onSavePresetClick() }
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Save, contentDescription = "Save Preset", tint = GlassPalette.AmberWarm, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("SAVE", color = GlassPalette.AmberWarm, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(Modifier.height(12.dp))

            // Rack Header + Add Effect Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("EFFECTS RACK", color = GlassPalette.CyanGlow, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                    Text("${rackSlots.size} Active • ${EffectType.entries.size} Pro Plugins", color = GlassPalette.TextSecondary, fontSize = 10.sp)
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(GlassPalette.CyanGlow.copy(0.22f))
                        .border(1.dp, GlassPalette.CyanGlow, RoundedCornerShape(10.dp))
                        .clickable { showAddEffectDialog = true }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = GlassPalette.CyanGlow, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("ADD EFFECT", color = GlassPalette.CyanGlow, fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
                    Text("Rack is Empty — Tap '+ ADD EFFECT' or select a Preset", color = GlassPalette.TextSecondary, fontSize = 11.sp)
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
                                .background(if (isExpanded) GlassPalette.CyanGlow.copy(0.16f) else Color(0xFF0A1120))
                                .border(if (isExpanded) 1.2.dp else 1.dp, if (isExpanded) GlassPalette.CyanGlow else Color.White.copy(0.10f), RoundedCornerShape(12.dp))
                                .clickable { onSelectSlot(if (isExpanded) null else effect) }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${index + 1}", color = GlassPalette.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(18.dp))

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(if (isOn) GlassPalette.EmeraldMeter.copy(0.25f) else Color.White.copy(0.06f))
                                    .border(1.dp, if (isOn) GlassPalette.EmeraldMeter else Color.Gray, CircleShape)
                                    .clickable { onUpdate(toggleEffect(effect, state, !isOn)) }
                            ) {
                                Icon(Icons.Default.PowerSettingsNew, contentDescription = "Power", tint = if (isOn) GlassPalette.EmeraldMeter else Color.Gray, modifier = Modifier.size(16.dp))
                            }

                            Spacer(Modifier.width(10.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(effect.title, color = if (isOn) GlassPalette.TextPrimary else Color.Gray, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                Text(if (isExpanded) "Editing Controls ▼" else effect.category, color = if (isExpanded) GlassPalette.CyanGlow else GlassPalette.TextSecondary, fontSize = 10.sp)
                            }

                            IconButton(onClick = { onRemoveSlot(effect) }, modifier = Modifier.size(28.dp)) {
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

    if (showAddEffectDialog) {
        AddEffectBrowserDialog(
            rackSlots = rackSlots,
            onSelect = { effect ->
                showAddEffectDialog = false
                onAddSlot(effect)
            },
            onDismiss = { showAddEffectDialog = false }
        )
    }
}

@Composable
fun AddEffectBrowserDialog(
    rackSlots: List<EffectType>,
    onSelect: (EffectType) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val originals = remember { EffectType.entries.filter { it.isOriginal } }
    val newEffectsAlpha = remember { EffectType.entries.filter { !it.isOriginal }.sortedBy { it.title.lowercase() } }

    val filteredOrig = originals.filter { searchQuery.isBlank() || it.title.contains(searchQuery, true) || it.category.contains(searchQuery, true) }
    val filteredNew = newEffectsAlpha.filter { searchQuery.isBlank() || it.title.contains(searchQuery, true) || it.category.contains(searchQuery, true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0C1324),
        title = {
            Column {
                Text("Add Pro Effect (${EffectType.entries.size})", color = GlassPalette.CyanGlow, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search Waves, EQ, Noise, Reverb...", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (filteredOrig.isNotEmpty()) {
                    Text("ORIGINAL STUDIO EFFECTS (15)", color = GlassPalette.AmberWarm, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    filteredOrig.forEach { effect ->
                        EffectBrowserRow(effect, rackSlots.contains(effect)) { onSelect(effect) }
                    }
                    Spacer(Modifier.height(6.dp))
                }

                if (filteredNew.isNotEmpty()) {
                    Text("WAVES & ADOBE PRO EFFECTS (A–Z)", color = GlassPalette.CyanGlow, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    filteredNew.forEach { effect ->
                        EffectBrowserRow(effect, rackSlots.contains(effect)) { onSelect(effect) }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = GlassPalette.TextSecondary) }
        }
    )
}

@Composable
private fun EffectBrowserRow(effect: EffectType, alreadyAdded: Boolean, onClick: () -> Unit) {
    val isStar = effect == EffectType.ULTRA_NOISE_REDUCER || effect == EffectType.GRAPHIC_EQ_10 || effect == EffectType.GRAPHIC_EQ_20
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (isStar && !alreadyAdded) GlassPalette.EmeraldMeter.copy(0.14f) else Color.White.copy(0.05f))
            .border(1.dp, if (isStar && !alreadyAdded) GlassPalette.EmeraldMeter.copy(0.6f) else Color.White.copy(0.08f), RoundedCornerShape(10.dp))
            .clickable(enabled = !alreadyAdded) { onClick() }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = effect.title,
                color = if (alreadyAdded) Color.Gray else if (isStar) GlassPalette.EmeraldMeter else GlassPalette.TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(effect.category, color = GlassPalette.TextSecondary, fontSize = 10.sp)
        }
        if (alreadyAdded) {
            Text("ADDED", color = Color.Gray, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        } else {
            Icon(Icons.Default.AddCircleOutline, contentDescription = null, tint = GlassPalette.CyanGlow, modifier = Modifier.size(18.dp))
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
    EffectType.DE_BREATH -> s.deBreathEnabled
    EffectType.DE_PLOSIVE -> s.dePlosiveEnabled
    EffectType.DE_REVERB -> s.deReverbEnabled
    EffectType.DE_CLICK -> s.deClickEnabled
    EffectType.SPEECH_LEVELER -> s.speechLevelerEnabled
    EffectType.ULTRA_NOISE_REDUCER -> s.ultraDenoiseEnabled
    EffectType.GRAPHIC_EQ_10 -> s.eq10Enabled
    EffectType.GRAPHIC_EQ_20 -> s.eq20Enabled
    else -> s.extraEffects[type]?.enabled == true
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
    EffectType.DE_BREATH -> s.copy(deBreathEnabled = enable)
    EffectType.DE_PLOSIVE -> s.copy(dePlosiveEnabled = enable)
    EffectType.DE_REVERB -> s.copy(deReverbEnabled = enable)
    EffectType.DE_CLICK -> s.copy(deClickEnabled = enable)
    EffectType.SPEECH_LEVELER -> s.copy(speechLevelerEnabled = enable)
    EffectType.ULTRA_NOISE_REDUCER -> s.copy(ultraDenoiseEnabled = enable)
    EffectType.GRAPHIC_EQ_10 -> s.copy(eq10Enabled = enable)
    EffectType.GRAPHIC_EQ_20 -> s.copy(eq20Enabled = enable)
    else -> {
        val map = s.extraEffects.toMutableMap()
        if (enable) {
            val existing = map[type] ?: ExtraEffectConfig(enabled = true)
            map[type] = existing.copy(enabled = true)
        } else {
            val existing = map[type]
            if (existing != null) map[type] = existing.copy(enabled = false)
        }
        s.copy(extraEffects = map)
    }
}

@Composable
fun EffectDetailEditor(type: EffectType, state: DspState, onUpdate: (DspState) -> Unit) {
    when (type) {
        EffectType.ULTRA_NOISE_REDUCER -> LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("ULTRA-CLEAN SPECTRAL NOISE REDUCER ★", color = GlassPalette.EmeraldMeter, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text("8-Band Wiener Engine • Pure Studio Noise Removal", color = GlassPalette.TextSecondary, fontSize = 10.sp)
            Spacer(Modifier.height(8.dp))
            StudioEffectSlider("Noise Reduction Strength", state.ultraDenoiseStrength * 100f, 0f..100f, "%", GlassPalette.EmeraldMeter, state.ultraDenoiseEnabled) {
                onUpdate(state.copy(ultraDenoiseStrength = it / 100f))
            }
            StudioEffectSlider("Noise Floor Sensitivity", state.ultraDenoiseFloorDb, -75f..-10f, " dB", GlassPalette.CyanGlow, state.ultraDenoiseEnabled) {
                onUpdate(state.copy(ultraDenoiseFloorDb = it))
            }
            StudioEffectSlider("Voice Preservation (Naturalness)", state.ultraDenoiseVoicePreserve * 100f, 0f..100f, "%", GlassPalette.AmberWarm, state.ultraDenoiseEnabled) {
                onUpdate(state.copy(ultraDenoiseVoicePreserve = it / 100f))
            }
            StudioEffectSlider("AC Hum (50/60Hz) & Hiss Cut", state.ultraDenoiseHumHiss * 100f, 0f..100f, "%", GlassPalette.PurpleGlow, state.ultraDenoiseEnabled) {
                onUpdate(state.copy(ultraDenoiseHumHiss = it / 100f))
            }
        }

        EffectType.GRAPHIC_EQ_10 -> GraphicEqStripPanel(
            title = "GRAPHIC EQUALIZER — 10-BAND STRIP (±24 dB)",
            labels = listOf("31", "62", "125", "250", "500", "1k", "2k", "4k", "8k", "16k"),
            gains = state.eq10Gains,
            enabled = state.eq10Enabled,
            onUpdateGains = { onUpdate(state.copy(eq10Gains = it)) }
        )

        EffectType.GRAPHIC_EQ_20 -> GraphicEqStripPanel(
            title = "GRAPHIC EQUALIZER — 20-BAND STRIP (±24 dB)",
            labels = listOf("31", "44", "62", "88", "125", "177", "250", "355", "500", "710", "1k", "1.4k", "2k", "2.8k", "4k", "5.6k", "8k", "11.3k", "16k", "20k"),
            gains = state.eq20Gains,
            enabled = state.eq20Enabled,
            onUpdateGains = { onUpdate(state.copy(eq20Gains = it)) }
        )

        EffectType.DE_BREATH -> LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("DE-BREATH (BREATH SOUND REMOVER)", color = GlassPalette.CyanGlow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            StudioEffectSlider("Breath Reduction", state.deBreathAmount * 100f, 0f..100f, "%", GlassPalette.CyanGlow, state.deBreathEnabled) { onUpdate(state.copy(deBreathAmount = it / 100f)) }
            StudioEffectSlider("Breath Sensitivity", state.deBreathSensitivity * 100f, 0f..100f, "%", GlassPalette.AmberWarm, state.deBreathEnabled) { onUpdate(state.copy(deBreathSensitivity = it / 100f)) }
        }
        EffectType.DE_PLOSIVE -> LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("DE-PLOSIVE ('P', 'F', 'B' POP REMOVER)", color = GlassPalette.AmberWarm, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            StudioEffectSlider("Pop / Air Blast Suppression", state.dePlosiveAmount * 100f, 0f..100f, "%", GlassPalette.AmberWarm, state.dePlosiveEnabled) { onUpdate(state.copy(dePlosiveAmount = it / 100f)) }
        }
        EffectType.DE_REVERB -> LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("DE-REVERB (ROOM ECHO REMOVER)", color = GlassPalette.PurpleGlow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            StudioEffectSlider("Echo Tail Reduction", state.deReverbAmount * 100f, 0f..100f, "%", GlassPalette.PurpleGlow, state.deReverbEnabled) { onUpdate(state.copy(deReverbAmount = it / 100f)) }
        }
        EffectType.DE_CLICK -> LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("MOUTH DE-CLICKER", color = GlassPalette.EmeraldMeter, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            StudioEffectSlider("Click Removal Strength", state.deClickAmount * 100f, 0f..100f, "%", GlassPalette.EmeraldMeter, state.deClickEnabled) { onUpdate(state.copy(deClickAmount = it / 100f)) }
        }
        EffectType.SPEECH_LEVELER -> LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("SPEECH VOLUME LEVELER (AUTO CORRECTOR)", color = GlassPalette.CyanGlow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            StudioEffectSlider("Target Loudness", state.speechLevelerTargetDb, -24f..-6f, " dB", GlassPalette.CyanGlow, state.speechLevelerEnabled) { onUpdate(state.copy(speechLevelerTargetDb = it)) }
            StudioEffectSlider("Leveling Strength", state.speechLevelerStrength * 100f, 0f..100f, "%", GlassPalette.EmeraldMeter, state.speechLevelerEnabled) { onUpdate(state.copy(speechLevelerStrength = it / 100f)) }
        }
        EffectType.CRISP_AIR -> LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("BIGG BOSS CRISP AIR & PRESENCE (0%–200%)", color = GlassPalette.CyanGlow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            StudioEffectSlider("Vocal Bite / Presence (4.2kHz)", state.crispPresence * 100f, 0f..200f, "%", GlassPalette.CyanGlow, state.crispAirEnabled) { onUpdate(state.copy(crispPresence = it / 100f)) }
            StudioEffectSlider("Ultra-Crisp Studio Air (12kHz+)", state.crispAir * 100f, 0f..200f, "%", GlassPalette.EmeraldMeter, state.crispAirEnabled) { onUpdate(state.copy(crispAir = it / 100f)) }
        }
        EffectType.DEEP_VOICE -> LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("DEEP VOICE & SUB-BASS RESONATOR", color = GlassPalette.PurpleGlow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            StudioEffectSlider("Sub-Harmonic Deep Bass", state.deepSubAmount * 100f, 0f..200f, "%", GlassPalette.PurpleGlow, state.deepVoiceEnabled) { onUpdate(state.copy(deepSubAmount = it / 100f)) }
            StudioEffectSlider("Chest Resonance Boom (95Hz)", state.deepChestDb, 0f..18f, " dB", GlassPalette.AmberWarm, state.deepVoiceEnabled) { onUpdate(state.copy(deepChestDb = it)) }
        }
        EffectType.TAPE_STEREO -> LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("ANALOG TAPE & STEREO BODY", color = GlassPalette.AmberWarm, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            StudioEffectSlider("Film Tape Saturation Drive", state.tapeDrive * 100f, 0f..200f, "%", GlassPalette.AmberWarm, state.tapeEnabled) { onUpdate(state.copy(tapeDrive = it / 100f)) }
            StudioEffectSlider("Stereo Widener (Big Voice)", state.stereoWidth * 100f, 0f..100f, "%", GlassPalette.CyanGlow, state.tapeEnabled) { onUpdate(state.copy(stereoWidth = it / 100f)) }
        }
        EffectType.PARAMETRIC_EQ -> GraphicEqStripPanel(
            title = "Q10 / F6 PARAMETRIC EQ (±24 dB)",
            labels = listOf("60", "120", "280", "600", "1.5k", "3.5k", "7k", "12k"),
            gains = state.eqGains,
            enabled = state.eqEnabled,
            onUpdateGains = { onUpdate(state.copy(eqGains = it)) }
        )
        EffectType.NOISE_CLEANER -> LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("CLARITY SPECTRAL NOISE CLEANER", color = GlassPalette.CyanGlow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            StudioEffectSlider("Low-Cut Rumble Filter", state.hpfFreqHz, 20f..500f, " Hz", GlassPalette.CyanGlow, state.noiseGateEnabled) { onUpdate(state.copy(hpfFreqHz = it)) }
            StudioEffectSlider("Noise Threshold", state.noiseThresholdDb, -70f..-5f, " dB", GlassPalette.CyanGlow, state.noiseGateEnabled) { onUpdate(state.copy(noiseThresholdDb = it)) }
            StudioEffectSlider("Reduction Strength", state.noiseReductionAmt * 100f, 0f..100f, "%", GlassPalette.EmeraldMeter, state.noiseGateEnabled) { onUpdate(state.copy(noiseReductionAmt = it / 100f)) }
        }
        EffectType.DE_ESSER -> LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("SIBILANCE DE-ESSER ('S'/'SH')", color = GlassPalette.AmberWarm, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            StudioEffectSlider("Target Frequency", state.deEsserFreqHz, 2000f..12000f, " Hz", GlassPalette.AmberWarm, state.deEsserEnabled) { onUpdate(state.copy(deEsserFreqHz = it)) }
            StudioEffectSlider("De-Esser Strength", state.deEsserAmount * 100f, 0f..100f, "%", GlassPalette.AmberWarm, state.deEsserEnabled) { onUpdate(state.copy(deEsserAmount = it / 100f)) }
        }
        EffectType.COMPRESSOR -> LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("CLA-76 / RVOX COMPRESSOR", color = GlassPalette.AmberWarm, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            StudioEffectSlider("Threshold", state.compThresholdDb, -60f..0f, " dB", GlassPalette.AmberWarm, state.compEnabled) { onUpdate(state.copy(compThresholdDb = it)) }
            StudioEffectSlider("Compression Ratio", state.compRatio, 1f..20f, ":1", GlassPalette.AmberWarm, state.compEnabled) { onUpdate(state.copy(compRatio = it)) }
            StudioEffectSlider("Makeup Punch Gain", state.compMakeupDb, 0f..30f, " dB", GlassPalette.EmeraldMeter, state.compEnabled) { onUpdate(state.copy(compMakeupDb = it)) }
        }
        EffectType.AIR_WARMTH -> LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("APHEX FRESH AIR & TUBE WARMTH (0%–200%)", color = GlassPalette.CyanGlow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            StudioEffectSlider("Fresh Air Sparkle", state.airAmount * 100f, 0f..200f, "%", GlassPalette.CyanGlow, state.exciterEnabled) { onUpdate(state.copy(airAmount = it / 100f)) }
            StudioEffectSlider("Analog Tube Warmth", state.tubeWarmth * 100f, 0f..200f, "%", GlassPalette.AmberWarm, state.exciterEnabled) { onUpdate(state.copy(tubeWarmth = it / 100f)) }
        }
        EffectType.REVERB_DELAY -> LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("H-REVERB & STEREO DELAY", color = GlassPalette.PurpleGlow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            StudioEffectSlider("Reverb Mix", state.reverbMix * 100f, 0f..100f, "%", GlassPalette.PurpleGlow, state.reverbEnabled) { onUpdate(state.copy(reverbMix = it / 100f)) }
            StudioEffectSlider("Room Decay / Size", state.reverbDecay * 100f, 5f..99f, "%", GlassPalette.PurpleGlow, state.reverbEnabled) { onUpdate(state.copy(reverbDecay = it / 100f)) }
            StudioEffectSlider("Echo / Delay Mix", state.delayMix * 100f, 0f..100f, "%", GlassPalette.CyanGlow, state.reverbEnabled) { onUpdate(state.copy(delayMix = it / 100f)) }
            StudioEffectSlider("Delay Time", state.delayTimeMs, 30f..950f, " ms", GlassPalette.CyanGlow, state.reverbEnabled) { onUpdate(state.copy(delayTimeMs = it)) }
        }
        EffectType.LIMITER -> LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("L2 BROADCAST LIMITER (±24 dB)", color = GlassPalette.EmeraldMeter, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            StudioEffectSlider("Master Output Gain", state.masterGainDb, -24f..24f, " dB", GlassPalette.EmeraldMeter, true) { onUpdate(state.copy(masterGainDb = it)) }
        }

        else -> {
            val cfg = state.extraEffects[type] ?: ExtraEffectConfig()
            val (l1, l2, l3) = when (type.dspBehavior) {
                1, 6 -> Triple("Reduction Amount", "Threshold / Sensitivity", "Smoothness")
                2 -> Triple("DeReverb Reduction", "Tail Sensitivity", "Dryness")
                3 -> Triple("Hum / Notch Depth", "Frequency Focus", "Tightness")
                4 -> Triple("Click / Crackle Removal", "Sensitivity", "Precision")
                5 -> Triple("Breath Reduction", "Breath Sensitivity", "Smoothness")
                7 -> Triple("Low / Bass Tone", "Mid / Presence Tone", "High / Air Tone")
                8 -> Triple("Compression / Drive", "Ratio / Punch", "Makeup Output")
                9 -> Triple("Leveling Strength", "Target Loudness", "Response Speed")
                10 -> Triple("De-Esser Amount", "Sibilance Frequency", "Softness")
                11 -> Triple("Gain / Boost", "Ceiling / Limit", "Output Punch")
                12 -> Triple("Vintage / Radio Drive", "Bandpass Focus", "Wet Mix")
                13 -> Triple("Body & Warmth", "Vocal Presence", "Studio Air & Shine")
                14 -> Triple("Reverb Mix", "Room Decay / Size", "Damping")
                15 -> Triple("Pitch Shift (Low ↔ High)", "Formant Smooth", "Wet Mix")
                else -> Triple("Intensity", "Character", "Mix / Output")
            }

            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(type.title.uppercase(), color = GlassPalette.CyanGlow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(type.category, color = GlassPalette.TextSecondary, fontSize = 10.sp)
                Spacer(Modifier.height(6.dp))
                StudioEffectSlider(l1, cfg.p1 * 100f, 0f..100f, "%", GlassPalette.CyanGlow, cfg.enabled) { v ->
                    val map = state.extraEffects.toMutableMap(); map[type] = cfg.copy(p1 = v / 100f); onUpdate(state.copy(extraEffects = map))
                }
                StudioEffectSlider(l2, cfg.p2 * 100f, 0f..100f, "%", GlassPalette.AmberWarm, cfg.enabled) { v ->
                    val map = state.extraEffects.toMutableMap(); map[type] = cfg.copy(p2 = v / 100f); onUpdate(state.copy(extraEffects = map))
                }
                StudioEffectSlider(l3, cfg.p3 * 100f, 0f..100f, "%", GlassPalette.EmeraldMeter, cfg.enabled) { v ->
                    val map = state.extraEffects.toMutableMap(); map[type] = cfg.copy(p3 = v / 100f); onUpdate(state.copy(extraEffects = map))
                }
            }
        }
    }
}

@Composable
fun GraphicEqStripPanel(
    title: String,
    labels: List<String>,
    gains: List<Float>,
    enabled: Boolean,
    onUpdateGains: (List<Float>) -> Unit
) {
    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = GlassPalette.CyanGlow, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text("Reset Flat", color = GlassPalette.AmberWarm, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable {
                onUpdateGains(List(labels.size) { 0f })
            })
        }

        Spacer(Modifier.height(8.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(90.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF04070F))
                .padding(8.dp)
        ) {
            val midY = size.height / 2f
            drawLine(Color.White.copy(alpha = 0.15f), Offset(0f, midY), Offset(size.width, midY), 1f)
            val path = Path()
            val stepX = size.width / (labels.size - 1).coerceAtLeast(1).toFloat()
            gains.forEachIndexed { idx, gain ->
                val x = idx * stepX
                val y = midY - (gain / 24f) * (midY * 0.88f)
                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                drawCircle(GlassPalette.CyanGlow, radius = 4f, center = Offset(x, y))
            }
            drawPath(path, if (enabled) GlassPalette.CyanGlow else Color.Gray, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
        }

        Spacer(Modifier.height(8.dp))

        gains.forEachIndexed { index, gain ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("${labels[index]}Hz", color = GlassPalette.TextSecondary, fontSize = 10.sp, modifier = Modifier.width(46.dp))
                Slider(
                    value = gain.coerceIn(-24f, 24f),
                    onValueChange = { newVal ->
                        val updated = gains.toMutableList()
                        updated[index] = newVal
                        onUpdateGains(updated)
                    },
                    valueRange = -24f..24f,
                    enabled = enabled,
                    modifier = Modifier.weight(1f).height(28.dp),
                    colors = SliderDefaults.colors(thumbColor = GlassPalette.CyanGlow, activeTrackColor = GlassPalette.CyanGlow)
                )
                Text("${if (gain >= 0) "+" else ""}${String.format("%.1f", gain)}", color = GlassPalette.TextPrimary, fontSize = 10.sp, modifier = Modifier.width(40.dp))
            }
        }
    }
}

@Composable
fun MultiTrackMixerPanel(state: DspState, hasBgm: Boolean, onImportBgm: () -> Unit, onClearBgm: () -> Unit, onUpdate: (DspState) -> Unit) {
    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
        Text("MULTI-TRACK MIXER (VOCAL + 48kHz BGM)", color = GlassPalette.CyanGlow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = onImportBgm, colors = ButtonDefaults.buttonColors(containerColor = GlassPalette.PurpleGlow.copy(alpha = 0.35f)), modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.LibraryMusic, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (hasBgm) "Change BGM" else "Import BGM Track", fontSize = 12.sp)
            }
            if (hasBgm) OutlinedButton(onClick = onClearBgm) { Text("Remove", color = GlassPalette.CrimsonPeak, fontSize = 12.sp) }
        }
        Spacer(Modifier.height(12.dp))
        StudioEffectSlider("Vocal Level", state.vocalVolume * 100f, 0f..200f, "%", GlassPalette.CyanGlow) { onUpdate(state.copy(vocalVolume = it / 100f)) }
        StudioEffectSlider("BGM Music Level", state.bgmVolume * 100f, 0f..150f, "%", GlassPalette.PurpleGlow) { onUpdate(state.copy(bgmVolume = it / 100f)) }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("Broadcast Auto-Ducking", color = GlassPalette.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text("Automatically lowers BGM when you speak", color = GlassPalette.TextSecondary, fontSize = 11.sp)
            }
            Switch(checked = state.autoDuckEnabled, onCheckedChange = { onUpdate(state.copy(autoDuckEnabled = it)) })
        }
        StudioEffectSlider("Ducking Depth", state.duckAmount * 100f, 0f..98f, "%", GlassPalette.AmberWarm, state.autoDuckEnabled) { onUpdate(state.copy(duckAmount = it / 100f)) }
    }
}

@Composable
fun PresetPickerDialog(customPresets: List<StudioPreset>, activePresetName: String?, onSelect: (StudioPreset) -> Unit, onResetClean: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = Color(0xFF0C1324),
        title = { Text("Studio Presets", color = GlassPalette.CyanGlow, fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PresetDialogRow("Clean / Dry (Empty Rack)", "Turn off all effects", activePresetName == null, GlassPalette.EmeraldMeter) { onResetClean(); onDismiss() }
                if (customPresets.isNotEmpty()) {
                    Text("MY SAVED PRESETS", color = GlassPalette.AmberWarm, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    customPresets.forEach { preset ->
                        PresetDialogRow(preset.name, "${preset.activeSlots.size} effects • Custom", activePresetName == preset.name, GlassPalette.AmberWarm) { onSelect(preset); onDismiss() }
                    }
                }
                Text("BUILT-IN STUDIO PRESETS", color = GlassPalette.CyanGlow, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                StudioPresets.all.forEach { preset ->
                    PresetDialogRow(preset.name, preset.subtitle, activePresetName == preset.name, GlassPalette.CyanGlow) { onSelect(preset); onDismiss() }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close", color = GlassPalette.TextSecondary) } }
    )
}

@Composable
private fun PresetDialogRow(title: String, subtitle: String, isSelected: Boolean, accent: Color, onClick: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) accent.copy(0.18f) else Color.White.copy(0.05f))
            .border(1.dp, if (isSelected) accent else Color.White.copy(0.10f), RoundedCornerShape(12.dp))
            .clickable { onClick() }.padding(10.dp)
    ) {
        Text(title, color = if (isSelected) accent else GlassPalette.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Text(subtitle, color = GlassPalette.TextSecondary, fontSize = 10.sp)
    }
}

@Composable
fun SavePresetDialog(onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = Color(0xFF0C1324),
        title = { Text("Save Current Rack as Preset", color = GlassPalette.AmberWarm, fontWeight = FontWeight.Bold) },
        text = { OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Preset Name") }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
        confirmButton = { Button(onClick = { if (name.isNotBlank()) { onSave(name.trim()); onDismiss() } }, colors = ButtonDefaults.buttonColors(containerColor = GlassPalette.AmberWarm)) { Text("Save", color = Color.Black, fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = GlassPalette.TextSecondary) } }
    )
}

@Composable
fun StudioSettingsDialog(
    customPresets: List<StudioPreset>, isLooping: Boolean, onToggleLoop: (Boolean) -> Unit,
    onImportPresetFile: () -> Unit, onDownloadPreset: (StudioPreset) -> Unit,
    onSharePreset: (StudioPreset) -> Unit, onDeletePreset: (StudioPreset) -> Unit, onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = Color(0xFF0C1324),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Settings, contentDescription = null, tint = GlassPalette.CyanGlow)
                Spacer(Modifier.width(8.dp))
                Text("Studio Settings & Presets", color = GlassPalette.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth().heightIn(max = 440.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("Loop Playback", color = GlassPalette.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text("Repeat audio while editing", color = GlassPalette.TextSecondary, fontSize = 10.sp)
                    }
                    Switch(checked = isLooping, onCheckedChange = onToggleLoop)
                }
                HorizontalDivider(color = Color.White.copy(0.1f))
                Button(onClick = onImportPresetFile, colors = ButtonDefaults.buttonColors(containerColor = GlassPalette.CyanGlow.copy(0.25f)), modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.FileOpen, contentDescription = null, tint = GlassPalette.CyanGlow, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Import Preset (.json file)", color = GlassPalette.CyanGlow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Text("YOUR SAVED PRESETS (${customPresets.size})", color = GlassPalette.AmberWarm, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                if (customPresets.isEmpty()) {
                    Text("No custom presets saved yet. Tap 'SAVE' in the Effects Rack.", color = GlassPalette.TextSecondary, fontSize = 11.sp)
                } else {
                    customPresets.forEach { preset ->
                        Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color.White.copy(0.06f)).padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(preset.name, color = GlassPalette.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text("${preset.activeSlots.size} effects", color = GlassPalette.TextSecondary, fontSize = 10.sp)
                            }
                            IconButton(onClick = { onDownloadPreset(preset) }, modifier = Modifier.size(32.dp)) { Icon(Icons.Default.Download, contentDescription = "Download", tint = GlassPalette.EmeraldMeter, modifier = Modifier.size(18.dp)) }
                            IconButton(onClick = { onSharePreset(preset) }, modifier = Modifier.size(32.dp)) { Icon(Icons.Default.Share, contentDescription = "Share", tint = GlassPalette.CyanGlow, modifier = Modifier.size(18.dp)) }
                            IconButton(onClick = { onDeletePreset(preset) }, modifier = Modifier.size(32.dp)) { Icon(Icons.Default.Delete, contentDescription = "Delete", tint = GlassPalette.CrimsonPeak, modifier = Modifier.size(18.dp)) }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done", color = GlassPalette.CyanGlow, fontWeight = FontWeight.Bold) } }
    )
}
