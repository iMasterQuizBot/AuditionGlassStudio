package com.studio.auditionglass

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

class PresetStorageManager(private val context: Context) {

    private val prefs = context.getSharedPreferences("audition_custom_presets", Context.MODE_PRIVATE)
    private val keyPresets = "saved_presets_json"

    fun loadCustomPresets(): List<StudioPreset> {
        val raw = prefs.getString(keyPresets, "[]") ?: "[]"
        val list = mutableListOf<StudioPreset>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                parsePreset(arr.getJSONObject(i))?.let { list.add(it) }
            }
        } catch (_: Exception) {}
        return list
    }

    fun saveCustomPreset(preset: StudioPreset): List<StudioPreset> {
        val current = loadCustomPresets().toMutableList()
        current.removeAll { it.name.equals(preset.name, ignoreCase = true) }
        current.add(0, preset)
        persistList(current)
        return current
    }

    fun deleteCustomPreset(name: String): List<StudioPreset> {
        val current = loadCustomPresets().filterNot { it.name.equals(name, ignoreCase = true) }
        persistList(current)
        return current
    }

    fun exportPresetToJsonString(preset: StudioPreset): String {
        return presetToJson(preset).toString(2)
    }

    fun downloadPresetFile(preset: StudioPreset): String {
        val safeName = preset.name.replace(Regex("[^a-zA-Z0-9_-]"), "_") + ".json"
        val jsonBytes = exportPresetToJsonString(preset).toByteArray(Charsets.UTF_8)

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, safeName)
                put(MediaStore.Downloads.MIME_TYPE, "application/json")
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/AuditionGlassPresets")
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Could not save file")
            context.contentResolver.openOutputStream(uri)?.use { it.write(jsonBytes) }
            "Downloads/AuditionGlassPresets/$safeName"
        } else {
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                "AuditionGlassPresets"
            )
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, safeName)
            FileOutputStream(file).use { it.write(jsonBytes) }
            file.absolutePath
        }
    }

    fun sharePreset(preset: StudioPreset) {
        val json = exportPresetToJsonString(preset)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Audition Glass Preset: ${preset.name}")
            putExtra(Intent.EXTRA_TEXT, json)
        }
        context.startActivity(Intent.createChooser(intent, "Share Preset: ${preset.name}"))
    }

    fun importPresetFromUri(uri: Uri): StudioPreset? {
        return try {
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: return null
            val obj = JSONObject(text)
            parsePreset(obj)
        } catch (_: Exception) {
            null
        }
    }

    private fun persistList(list: List<StudioPreset>) {
        val arr = JSONArray()
        list.forEach { arr.put(presetToJson(it)) }
        prefs.edit().putString(keyPresets, arr.toString()).apply()
    }

    private fun presetToJson(p: StudioPreset): JSONObject {
        val s = p.state
        val slotsArr = JSONArray().apply { p.activeSlots.forEach { put(it.name) } }
        val eqArr = JSONArray().apply { s.eqGains.forEach { put(it.toDouble()) } }

        val stateObj = JSONObject().apply {
            put("noiseGateEnabled", s.noiseGateEnabled)
            put("hpfFreqHz", s.hpfFreqHz.toDouble())
            put("noiseThresholdDb", s.noiseThresholdDb.toDouble())
            put("noiseReductionAmt", s.noiseReductionAmt.toDouble())
            put("eqEnabled", s.eqEnabled)
            put("eqGains", eqArr)
            put("deEsserEnabled", s.deEsserEnabled)
            put("deEsserFreqHz", s.deEsserFreqHz.toDouble())
            put("deEsserAmount", s.deEsserAmount.toDouble())
            put("compEnabled", s.compEnabled)
            put("compThresholdDb", s.compThresholdDb.toDouble())
            put("compRatio", s.compRatio.toDouble())
            put("compMakeupDb", s.compMakeupDb.toDouble())
            put("exciterEnabled", s.exciterEnabled)
            put("airAmount", s.airAmount.toDouble())
            put("tubeWarmth", s.tubeWarmth.toDouble())
            put("deepVoiceEnabled", s.deepVoiceEnabled)
            put("deepSubAmount", s.deepSubAmount.toDouble())
            put("deepChestDb", s.deepChestDb.toDouble())
            put("crispAirEnabled", s.crispAirEnabled)
            put("crispPresence", s.crispPresence.toDouble())
            put("crispAir", s.crispAir.toDouble())
            put("tapeEnabled", s.tapeEnabled)
            put("tapeDrive", s.tapeDrive.toDouble())
            put("stereoWidth", s.stereoWidth.toDouble())
            put("reverbEnabled", s.reverbEnabled)
            put("reverbMix", s.reverbMix.toDouble())
            put("reverbDecay", s.reverbDecay.toDouble())
            put("delayMix", s.delayMix.toDouble())
            put("delayTimeMs", s.delayTimeMs.toDouble())
            put("limiterEnabled", s.limiterEnabled)
            put("masterGainDb", s.masterGainDb.toDouble())
            put("deBreathEnabled", s.deBreathEnabled)
            put("deBreathAmount", s.deBreathAmount.toDouble())
            put("deBreathSensitivity", s.deBreathSensitivity.toDouble())
            put("dePlosiveEnabled", s.dePlosiveEnabled)
            put("dePlosiveAmount", s.dePlosiveAmount.toDouble())
            put("deReverbEnabled", s.deReverbEnabled)
            put("deReverbAmount", s.deReverbAmount.toDouble())
            put("deClickEnabled", s.deClickEnabled)
            put("deClickAmount", s.deClickAmount.toDouble())
            put("speechLevelerEnabled", s.speechLevelerEnabled)
            put("speechLevelerTargetDb", s.speechLevelerTargetDb.toDouble())
            put("speechLevelerStrength", s.speechLevelerStrength.toDouble())
        }

        return JSONObject().apply {
            put("name", p.name)
            put("subtitle", p.subtitle)
            put("activeSlots", slotsArr)
            put("state", stateObj)
        }
    }

    private fun parsePreset(obj: JSONObject): StudioPreset? {
        return try {
            val name = obj.getString("name")
            val subtitle = obj.optString("subtitle", "Custom User Preset")
            val slotsArr = obj.getJSONArray("activeSlots")
            val slots = mutableListOf<EffectType>()
            for (i in 0 until slotsArr.length()) {
                runCatching { EffectType.valueOf(slotsArr.getString(i)) }.getOrNull()?.let { slots.add(it) }
            }
            val st = obj.getJSONObject("state")
            val eqJson = st.optJSONArray("eqGains")
            val eqList = if (eqJson != null && eqJson.length() == 8) {
                List(8) { idx -> eqJson.getDouble(idx).toFloat() }
            } else {
                listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)
            }

            val state = DspState(
                noiseGateEnabled = st.optBoolean("noiseGateEnabled", false),
                hpfFreqHz = st.optDouble("hpfFreqHz", 80.0).toFloat(),
                noiseThresholdDb = st.optDouble("noiseThresholdDb", -42.0).toFloat(),
                noiseReductionAmt = st.optDouble("noiseReductionAmt", 0.75).toFloat(),
                eqEnabled = st.optBoolean("eqEnabled", false),
                eqGains = eqList,
                deEsserEnabled = st.optBoolean("deEsserEnabled", false),
                deEsserFreqHz = st.optDouble("deEsserFreqHz", 6500.0).toFloat(),
                deEsserAmount = st.optDouble("deEsserAmount", 0.45).toFloat(),
                compEnabled = st.optBoolean("compEnabled", false),
                compThresholdDb = st.optDouble("compThresholdDb", -18.0).toFloat(),
                compRatio = st.optDouble("compRatio", 4.0).toFloat(),
                compMakeupDb = st.optDouble("compMakeupDb", 3.0).toFloat(),
                exciterEnabled = st.optBoolean("exciterEnabled", false),
                airAmount = st.optDouble("airAmount", 0.45).toFloat(),
                tubeWarmth = st.optDouble("tubeWarmth", 0.35).toFloat(),
                deepVoiceEnabled = st.optBoolean("deepVoiceEnabled", false),
                deepSubAmount = st.optDouble("deepSubAmount", 0.55).toFloat(),
                deepChestDb = st.optDouble("deepChestDb", 6.5).toFloat(),
                crispAirEnabled = st.optBoolean("crispAirEnabled", false),
                crispPresence = st.optDouble("crispPresence", 0.55).toFloat(),
                crispAir = st.optDouble("crispAir", 0.65).toFloat(),
                tapeEnabled = st.optBoolean("tapeEnabled", false),
                tapeDrive = st.optDouble("tapeDrive", 0.40).toFloat(),
                stereoWidth = st.optDouble("stereoWidth", 0.35).toFloat(),
                reverbEnabled = st.optBoolean("reverbEnabled", false),
                reverbMix = st.optDouble("reverbMix", 0.15).toFloat(),
                reverbDecay = st.optDouble("reverbDecay", 0.50).toFloat(),
                delayMix = st.optDouble("delayMix", 0.0).toFloat(),
                delayTimeMs = st.optDouble("delayTimeMs", 240.0).toFloat(),
                limiterEnabled = st.optBoolean("limiterEnabled", false),
                masterGainDb = st.optDouble("masterGainDb", 0.0).toFloat(),
                deBreathEnabled = st.optBoolean("deBreathEnabled", false),
                deBreathAmount = st.optDouble("deBreathAmount", 0.65).toFloat(),
                deBreathSensitivity = st.optDouble("deBreathSensitivity", 0.50).toFloat(),
                dePlosiveEnabled = st.optBoolean("dePlosiveEnabled", false),
                dePlosiveAmount = st.optDouble("dePlosiveAmount", 0.70).toFloat(),
                deReverbEnabled = st.optBoolean("deReverbEnabled", false),
                deReverbAmount = st.optDouble("deReverbAmount", 0.55).toFloat(),
                deClickEnabled = st.optBoolean("deClickEnabled", false),
                deClickAmount = st.optDouble("deClickAmount", 0.60).toFloat(),
                speechLevelerEnabled = st.optBoolean("speechLevelerEnabled", false),
                speechLevelerTargetDb = st.optDouble("speechLevelerTargetDb", -14.0).toFloat(),
                speechLevelerStrength = st.optDouble("speechLevelerStrength", 0.65).toFloat()
            )
            StudioPreset(name, subtitle, slots, state)
        } catch (_: Exception) {
            null
        }
    }
}
