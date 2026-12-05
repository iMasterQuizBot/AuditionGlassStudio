package com.studio.auditionglass

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        NativeAudioEngine.initEngine()
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                AuditionGlassStudioApp()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        NativeAudioEngine.stop()
    }
}

@Composable
fun AuditionGlassStudioApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ioManager = remember { StudioIoManager(context) }
    val presetStorage = remember { PresetStorageManager(context) }

    // Clean Start: No preset pre-selected, Empty Audition Rack
    var dspState by remember { mutableStateOf(DspState()) }
    var activePresetName by remember { mutableStateOf<String?>(null) }
    val rackSlots = remember { mutableStateListOf<EffectType>() }
    var selectedSlot by remember { mutableStateOf<EffectType?>(null) }
    var customPresets by remember { mutableStateOf(presetStorage.loadCustomPresets()) }

    // Dialog States
    var showPresetsDialog by remember { mutableStateOf(false) }
    var showSavePresetDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    var vocalPcm by remember { mutableStateOf(FloatArray(0)) }
    var vocalSampleRate by remember { mutableIntStateOf(StudioIoManager.STUDIO_SAMPLE_RATE) }
    var hasBgm by remember { mutableStateOf(false) }

    var selStart by remember { mutableFloatStateOf(0f) }
    var selEnd by remember { mutableFloatStateOf(1f) }
    val undoStack = remember { mutableStateListOf<FloatArray>() }

    var isRecording by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var isLooping by remember { mutableStateOf(true) }
    var isExporting by remember { mutableStateOf(false) }
    var recordingLevel by remember { mutableFloatStateOf(0f) }
    var playbackProgress by remember { mutableFloatStateOf(0f) }

    var outputPeak by remember { mutableFloatStateOf(0f) }
    var gainReduction by remember { mutableFloatStateOf(0f) }

    var activeTab by remember { mutableIntStateOf(0) } // 0=Effects Rack, 1=BGM Mixer

    fun pushUndo() {
        if (vocalPcm.isNotEmpty()) {
            if (undoStack.size >= 5) undoStack.removeAt(0)
            undoStack.add(vocalPcm.copyOf())
        }
    }

    fun reloadVocal(newPcm: FloatArray) {
        NativeAudioEngine.stop()
        isPlaying = false
        vocalPcm = newPcm
        playbackProgress = 0f
        outputPeak = 0f
        gainReduction = 0f
        NativeAudioEngine.loadVocalPcm(newPcm, vocalSampleRate)
    }

    fun updateDsp(newState: DspState) {
        dspState = newState
        NativeAudioEngine.applyState(newState)
    }

    fun applyPreset(preset: StudioPreset) {
        activePresetName = preset.name
        rackSlots.clear()
        rackSlots.addAll(preset.activeSlots)
        selectedSlot = preset.activeSlots.firstOrNull()
        updateDsp(preset.state.copy(vocalVolume = dspState.vocalVolume, bgmVolume = dspState.bgmVolume))
    }

    LaunchedEffect(Unit) {
        NativeAudioEngine.applyState(dspState)
        NativeAudioEngine.setLooping(isLooping)
    }

    LaunchedEffect(isPlaying) {
        if (!isPlaying) {
            outputPeak = 0f
            gainReduction = 0f
            return@LaunchedEffect
        }
        while (isPlaying) {
            playbackProgress = NativeAudioEngine.getProgress()
            val meters = NativeAudioEngine.getLiveMeters()
            if (meters.size >= 3) {
                outputPeak = meters[1].coerceIn(0f, 1f)
                gainReduction = (abs(meters[2]) / 18f).coerceIn(0f, 1f)
            }
            if (!NativeAudioEngine.isPlaying()) {
                isPlaying = false
            }
            delay(33L)
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            NativeAudioEngine.stop()
            isPlaying = false
            isRecording = true
            ioManager.startRecording { level -> recordingLevel = level }
        } else {
            Toast.makeText(context, "Mic permission required", Toast.LENGTH_SHORT).show()
        }
    }

    val vocalImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            scope.launch {
                Toast.makeText(context, "Decoding & Resampling to 48kHz...", Toast.LENGTH_SHORT).show()
                val (pcm, sr) = ioManager.importAudioUri(it)
                if (pcm.isNotEmpty()) {
                    undoStack.clear()
                    vocalSampleRate = sr
                    selStart = 0f
                    selEnd = 1f
                    reloadVocal(pcm)
                    Toast.makeText(context, "Vocal Loaded (48kHz PCM)", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val bgmImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            scope.launch {
                Toast.makeText(context, "Resampling BGM to 48kHz...", Toast.LENGTH_SHORT).show()
                val (pcm, _) = ioManager.importAudioUri(it)
                if (pcm.isNotEmpty()) {
                    NativeAudioEngine.loadBgmPcm(pcm)
                    hasBgm = true
                    Toast.makeText(context, "48kHz BGM Track Ready", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val presetImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            val imported = presetStorage.importPresetFromUri(it)
            if (imported != null) {
                customPresets = presetStorage.saveCustomPreset(imported)
                applyPreset(imported)
                Toast.makeText(context, "Imported Preset: ${imported.name}", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Invalid Preset JSON file", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(GlassPalette.DeepSpaceBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Studio Header Bar (With Three-Dot Settings Menu)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "AUDITION GLASS",
                        color = GlassPalette.TextPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.1.sp
                    )
                    Text(
                        "15-FX Pro Studio DSP",
                        color = GlassPalette.CyanGlow,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (dspState.masterBypass) GlassPalette.CrimsonPeak.copy(0.3f) else GlassPalette.CyanGlow.copy(0.2f))
                            .border(1.dp, if (dspState.masterBypass) GlassPalette.CrimsonPeak else GlassPalette.CyanGlow, RoundedCornerShape(10.dp))
                            .clickable { updateDsp(dspState.copy(masterBypass = !dspState.masterBypass)) }
                            .padding(horizontal = 9.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (dspState.masterBypass) "RAW" else "FX ON",
                            color = GlassPalette.TextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(GlassPalette.EmeraldMeter.copy(0.22f))
                            .border(1.dp, GlassPalette.EmeraldMeter, RoundedCornerShape(10.dp))
                            .clickable(enabled = !isExporting && vocalPcm.isNotEmpty()) {
                                scope.launch {
                                    isExporting = true
                                    NativeAudioEngine.stop()
                                    isPlaying = false
                                    val rendered = NativeAudioEngine.renderOfflineAudio()
                                    val path = ioManager.exportToWav(
                                        rendered,
                                        vocalSampleRate,
                                        "StudioMaster_${System.currentTimeMillis()}.wav"
                                    )
                                    isExporting = false
                                    Toast.makeText(context, "Saved: $path", Toast.LENGTH_LONG).show()
                                }
                            }
                            .padding(horizontal = 9.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (isExporting) "SAVING..." else "EXPORT",
                            color = GlassPalette.EmeraldMeter,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Three-Dot Settings Icon
                    IconButton(
                        onClick = { showSettingsDialog = true },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Settings",
                            tint = GlassPalette.TextPrimary
                        )
                    }
                }
            }

            // Live Broadcast Meters
            LiquidGlassCard(contentPadding = 10.dp) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StudioLevelMeter("OUTPUT", outputPeak, false, Modifier.weight(1f))
                    StudioLevelMeter("COMP GR", gainReduction, true, Modifier.weight(1f))
                }
            }

            // Audition Pro Waveform Editor
            AuditionWaveformPanel(
                pcmData = vocalPcm,
                progress = playbackProgress,
                selStart = selStart,
                selEnd = selEnd,
                canUndo = undoStack.isNotEmpty(),
                isRecording = isRecording,
                recordingLevel = recordingLevel,
                onSelectionChange = { s, e -> selStart = s; selEnd = e },
                onSeek = { ratio ->
                    playbackProgress = ratio
                    NativeAudioEngine.seek((ratio * vocalPcm.size).toInt())
                },
                onTrim = {
                    if (vocalPcm.isEmpty()) return@AuditionWaveformPanel
                    if (selStart <= 0.01f && selEnd >= 0.99f) {
                        Toast.makeText(context, "Drag purple handles first", Toast.LENGTH_SHORT).show()
                    } else {
                        pushUndo()
                        val trimmed = ioManager.trimSelection(vocalPcm, selStart, selEnd)
                        selStart = 0f; selEnd = 1f
                        reloadVocal(trimmed)
                        Toast.makeText(context, "Trimmed", Toast.LENGTH_SHORT).show()
                    }
                },
                onCut = {
                    if (vocalPcm.isEmpty()) return@AuditionWaveformPanel
                    if (selStart <= 0.01f && selEnd >= 0.99f) {
                        Toast.makeText(context, "Drag purple handles first", Toast.LENGTH_SHORT).show()
                    } else {
                        pushUndo()
                        val cut = ioManager.cutSelection(vocalPcm, selStart, selEnd)
                        selStart = 0f; selEnd = 1f
                        reloadVocal(cut)
                        Toast.makeText(context, "Selection Cut", Toast.LENGTH_SHORT).show()
                    }
                },
                onSilence = {
                    if (vocalPcm.isEmpty()) return@AuditionWaveformPanel
                    pushUndo()
                    reloadVocal(ioManager.silenceSelection(vocalPcm, selStart, selEnd))
                    Toast.makeText(context, "Silenced", Toast.LENGTH_SHORT).show()
                },
                onFade = {
                    if (vocalPcm.isEmpty()) return@AuditionWaveformPanel
                    pushUndo()
                    reloadVocal(ioManager.applyFadeInOut(vocalPcm, vocalSampleRate / 2))
                    Toast.makeText(context, "Fade Applied", Toast.LENGTH_SHORT).show()
                },
                onNormalize = {
                    if (vocalPcm.isEmpty()) return@AuditionWaveformPanel
                    pushUndo()
                    reloadVocal(ioManager.normalizeAudio(vocalPcm))
                    Toast.makeText(context, "Normalized", Toast.LENGTH_SHORT).show()
                },
                onUndo = {
                    if (undoStack.isNotEmpty()) {
                        val prev = undoStack.removeAt(undoStack.lastIndex)
                        selStart = 0f; selEnd = 1f
                        reloadVocal(prev)
                        Toast.makeText(context, "Undo Applied", Toast.LENGTH_SHORT).show()
                    }
                }
            )

            // Transport Bar: Import | Record | Play/Stop | Loop
            LiquidGlassCard(contentPadding = 10.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { vocalImportLauncher.launch("audio/*") }) {
                        Icon(Icons.Default.FolderOpen, contentDescription = "Import", tint = GlassPalette.CyanGlow)
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(if (isRecording) GlassPalette.CrimsonPeak else GlassPalette.CrimsonPeak.copy(0.25f))
                            .border(2.dp, GlassPalette.CrimsonPeak, CircleShape)
                            .clickable {
                                if (isRecording) {
                                    val rec = ioManager.stopRecording()
                                    isRecording = false
                                    if (rec.isNotEmpty()) {
                                        undoStack.clear()
                                        vocalSampleRate = StudioIoManager.STUDIO_SAMPLE_RATE
                                        selStart = 0f; selEnd = 1f
                                        reloadVocal(rec)
                                    }
                                } else {
                                    val hasPerm = ContextCompat.checkSelfPermission(
                                        context, Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasPerm) {
                                        NativeAudioEngine.stop()
                                        isPlaying = false
                                        isRecording = true
                                        ioManager.startRecording { recordingLevel = it }
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            }
                    ) {
                        Icon(
                            imageVector = if (isRecording) Icons.Default.Stop else Icons.Default.Mic,
                            contentDescription = "Record",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(GlassPalette.CyanGlow.copy(0.22f))
                            .border(2.dp, GlassPalette.CyanGlow, CircleShape)
                            .clickable {
                                if (vocalPcm.isEmpty()) {
                                    Toast.makeText(context, "Record or Import audio first", Toast.LENGTH_SHORT).show()
                                } else if (isPlaying) {
                                    NativeAudioEngine.stop()
                                    isPlaying = false
                                } else {
                                    if (NativeAudioEngine.play()) {
                                        isPlaying = true
                                    }
                                }
                            }
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                            contentDescription = "Play",
                            tint = GlassPalette.CyanGlow,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    IconButton(onClick = {
                        isLooping = !isLooping
                        NativeAudioEngine.setLooping(isLooping)
                        Toast.makeText(context, if (isLooping) "Loop ON" else "Loop OFF", Toast.LENGTH_SHORT).show()
                    }) {
                        Icon(
                            imageVector = Icons.Default.Repeat,
                            contentDescription = "Loop",
                            tint = if (isLooping) GlassPalette.AmberWarm else Color.Gray
                        )
                    }
                }
            }

            // 2-Tab Navigation: Effects Rack | BGM Mixer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val tabs = listOf("Effects Rack", "BGM Mixer")
                tabs.forEachIndexed { idx, title ->
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (activeTab == idx) GlassPalette.CyanGlow.copy(0.25f) else Color.Transparent)
                            .clickable { activeTab = idx }
                            .padding(vertical = 10.dp)
                    ) {
                        Text(
                            text = title,
                            color = if (activeTab == idx) GlassPalette.CyanGlow else GlassPalette.TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Active Studio Panel
            when (activeTab) {
                0 -> AdobeAuditionEffectsRack(
                    rackSlots = rackSlots,
                    selectedSlot = selectedSlot,
                    activePresetName = activePresetName,
                    state = dspState,
                    onOpenPresets = { showPresetsDialog = true },
                    onSavePresetClick = {
                        if (rackSlots.isEmpty()) {
                            Toast.makeText(context, "Add at least 1 effect first", Toast.LENGTH_SHORT).show()
                        } else {
                            showSavePresetDialog = true
                        }
                    },
                    onAddSlot = { effect ->
                        if (!rackSlots.contains(effect)) {
                            rackSlots.add(effect)
                            selectedSlot = effect
                            activePresetName = "Custom"
                            updateDsp(toggleEffect(effect, dspState, true))
                        }
                    },
                    onRemoveSlot = { effect ->
                        rackSlots.remove(effect)
                        if (selectedSlot == effect) selectedSlot = rackSlots.firstOrNull()
                        updateDsp(toggleEffect(effect, dspState, false))
                    },
                    onSelectSlot = { selectedSlot = it },
                    onUpdate = {
                        activePresetName = "Custom"
                        updateDsp(it)
                    }
                )
                1 -> MultiTrackMixerPanel(
                    state = dspState,
                    hasBgm = hasBgm,
                    onImportBgm = { bgmImportLauncher.launch("audio/*") },
                    onClearBgm = {
                        NativeAudioEngine.clearBgm()
                        hasBgm = false
                    },
                    onUpdate = { updateDsp(it) }
                )
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    // 1. Preset Picker Dialog
    if (showPresetsDialog) {
        PresetPickerDialog(
            customPresets = customPresets,
            activePresetName = activePresetName,
            onSelect = { applyPreset(it) },
            onResetClean = {
                activePresetName = null
                rackSlots.clear()
                selectedSlot = null
                updateDsp(DspState(vocalVolume = dspState.vocalVolume, bgmVolume = dspState.bgmVolume))
            },
            onDismiss = { showPresetsDialog = false }
        )
    }

    // 2. Save Custom Preset Dialog
    if (showSavePresetDialog) {
        SavePresetDialog(
            onSave = { name ->
                val newPreset = StudioPreset(
                    name = name,
                    subtitle = "Custom User Preset",
                    activeSlots = rackSlots.toList(),
                    state = dspState
                )
                customPresets = presetStorage.saveCustomPreset(newPreset)
                activePresetName = name
                Toast.makeText(context, "Preset Saved: $name", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showSavePresetDialog = false }
        )
    }

    // 3. Three-Dot Settings & Preset Share/Download Dialog
    if (showSettingsDialog) {
        StudioSettingsDialog(
            customPresets = customPresets,
            isLooping = isLooping,
            onToggleLoop = {
                isLooping = it
                NativeAudioEngine.setLooping(it)
            },
            onImportPresetFile = {
                showSettingsDialog = false
                presetImportLauncher.launch("*/*")
            },
            onDownloadPreset = { preset ->
                try {
                    val path = presetStorage.downloadPresetFile(preset)
                    Toast.makeText(context, "Downloaded: $path", Toast.LENGTH_LONG).show()
                } catch (e: Exception) {
                    Toast.makeText(context, "Download failed", Toast.LENGTH_SHORT).show()
                }
            },
            onSharePreset = { preset ->
                presetStorage.sharePreset(preset)
            },
            onDeletePreset = { preset ->
                customPresets = presetStorage.deleteCustomPreset(preset.name)
                Toast.makeText(context, "Deleted: ${preset.name}", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showSettingsDialog = false }
        )
    }
}
