package com.studio.auditionglass

enum class EffectType(
    val title: String,
    val category: String,
    val isOriginal: Boolean = false,
    val dspBehavior: Int = 0
) {
    // ===== ORIGINAL 15 EFFECTS (ALWAYS ON TOP) =====
    DE_BREATH("De-Breath (Breath Remover)", "Original • Restoration", true),
    DE_PLOSIVE("De-Plosive ('P/F/B' Pop Cut)", "Original • Restoration", true),
    DE_ESSER("Sibilance De-Esser ('S/Sh')", "Original • Restoration", true),
    DE_REVERB("De-Reverb (Room Echo Cut)", "Original • Restoration", true),
    DE_CLICK("Mouth De-Clicker", "Original • Restoration", true),
    NOISE_CLEANER("Clarity Spectral Noise", "Original • Noise Reduction", true),
    SPEECH_LEVELER("Speech Volume Leveler (AGC)", "Original • Audio Corrector", true),
    PARAMETRIC_EQ("Q10 / F6 Parametric EQ", "Original • Filter & EQ", true),
    COMPRESSOR("CLA-76 / RVox Compressor", "Original • Dynamics", true),
    CRISP_AIR("Bigg Boss Crisp Air", "Original • Vocal Clarity", true),
    DEEP_VOICE("Deep Voice & Sub-Bass", "Original • Voice Depth", true),
    AIR_WARMTH("Aphex Fresh Air & Warmth", "Original • Harmonic Exciter", true),
    TAPE_STEREO("Analog Tape & Stereo Body", "Original • Film Saturation", true),
    REVERB_DELAY("H-Reverb & Stereo Delay", "Original • Reverb & Echo", true),
    LIMITER("L2 Broadcast Limiter", "Original • Mastering", true),

    // ===== ALL NEW WAVES & ADOBE EFFECTS (STRICT A–Z ALPHABETICAL ORDER) =====
    ADOBE_ADAPTIVE_NR("Adaptive Noise Reduction [Adobe]", "Adobe • Noise Reduction", false, 1),
    ADOBE_AMPLIFY("Amplify / Gain [Adobe]", "Adobe • Loudness", false, 11),
    ADOBE_ANALOG_DELAY_DIST("Analog Delay / Distortion (Radio) [Adobe]", "Adobe • Special FX", false, 12),
    ADOBE_AUTO_CLICK("Automatic Click Remover [Adobe]", "Adobe • Restoration", false, 4),
    ADOBE_AUTO_PHASE("Automatic Phase Correction [Adobe]", "Adobe • Dynamics", false, 16),
    ADOBE_BASS_TREBLE("Bass / Treble [Adobe]", "Adobe • EQ & Tone", false, 7),
    ADOBE_CLICK_POP("Click/Pop Eliminator [Adobe]", "Adobe • Restoration", false, 4),
    ADOBE_CONV_REVERB("Convolution Reverb [Adobe]", "Adobe • Reverb", false, 14),
    ADOBE_DECLICKER("DeClicker [Adobe]", "Adobe • Restoration", false, 4),
    ADOBE_DEESSER("DeEsser [Adobe]", "Adobe • De-Essing", false, 10),
    ADOBE_DEHUMMER("DeHummer [Adobe]", "Adobe • Restoration", false, 3),
    ADOBE_DENOISE("DeNoise [Adobe]", "Adobe • Noise Reduction", false, 1),
    ADOBE_DEREVERB("DeReverb [Adobe]", "Adobe • Restoration", false, 2),
    ADOBE_DYNAMICS("Dynamics [Adobe]", "Adobe • Dynamics", false, 8),
    ADOBE_DYNAMICS_PROC("Dynamics Processing [Adobe]", "Adobe • Dynamics", false, 8),
    ADOBE_ESSENTIAL_SOUND("Essential Sound Panel (Dialogue) [Adobe]", "Adobe • Broadcast", false, 9),
    ADOBE_FFT_FILTER("FFT Filter [Adobe]", "Adobe • EQ & Tone", false, 7),
    GRAPHIC_EQ_10("Graphic Equalizer (10-Band Strip)", "EQ • 10-Strip Graphic", false, 0),
    GRAPHIC_EQ_20("Graphic Equalizer (20-Band Strip)", "EQ • 20-Strip Graphic", false, 0),
    ADOBE_HARD_LIMITER("Hard Limiter [Adobe]", "Adobe • Limiting", false, 11),
    ADOBE_HP_LP("Highpass / Lowpass Filter [Adobe]", "Adobe • EQ & Tone", false, 7),
    ADOBE_HISS_REDUCTION("Hiss Reduction (Process) [Adobe]", "Adobe • Noise Reduction", false, 1),
    ADOBE_LOUDNESS_RADAR("Loudness Radar [Adobe]", "Adobe • Loudness", false, 11),
    ADOBE_MATCH_LOUDNESS("Match Loudness [Adobe]", "Adobe • Loudness", false, 9),
    ADOBE_MULTIBAND_COMP("Multiband Compressor [Adobe]", "Adobe • Dynamics", false, 8),
    ADOBE_NOISE_RED_PROC("Noise Reduction (Process) [Adobe]", "Adobe • Noise Reduction", false, 1),
    ADOBE_NORMALIZE("Normalize [Adobe]", "Adobe • Loudness", false, 11),
    ADOBE_NOTCH_FILTER("Notch Filter [Adobe]", "Adobe • EQ & Tone", false, 3),
    ADOBE_PARAMETRIC_EQ("Parametric Equalizer [Adobe]", "Adobe • EQ & Tone", false, 7),
    ADOBE_PITCH_SHIFTER("Pitch Shifter [Adobe]", "Adobe • Special FX", false, 15),
    ADOBE_SCIENTIFIC_FILTER("Scientific Filter [Adobe]", "Adobe • EQ & Tone", false, 7),
    ADOBE_SINGLE_BAND_COMP("Single-Band Compressor [Adobe]", "Adobe • Dynamics", false, 8),
    ADOBE_SOUND_REMOVER("Sound Remover (Process) [Adobe]", "Adobe • Restoration", false, 1),
    ADOBE_SPEECH_LEVELER("Speech Volume Leveler [Adobe]", "Adobe • Dynamics", false, 9),
    ADOBE_SPOT_HEALING("Spot Healing Brush (Spectral) [Adobe]", "Adobe • Restoration", false, 4),
    ADOBE_STUDIO_REVERB("Studio Reverb [Adobe]", "Adobe • Reverb", false, 14),
    ADOBE_TUBE_COMP("Tube-Modeled Compressor [Adobe]", "Adobe • Dynamics", false, 8),
    ULTRA_NOISE_REDUCER("Ultra-Clean Spectral Noise Reducer ★ (Pro)", "Standalone • Pure Noise Cut", false, 0),
    ADOBE_VOCAL_ENHANCER("Vocal Enhancer [Premiere Pro]", "Adobe • Vocal Clarity", false, 13),
    WAVES_API_550("Waves API 550A / 550B", "Waves • EQ & Tone", false, 7),
    WAVES_BUTCH_VIG("Waves Butch Vig Vocals", "Waves • Special Voice", false, 13),
    WAVES_C1("Waves C1 Compressor", "Waves • Dynamics", false, 8),
    WAVES_C4("Waves C4 Multiband Compressor", "Waves • Dynamics", false, 8),
    WAVES_C6("Waves C6 Multiband Compressor", "Waves • Dynamics", false, 8),
    WAVES_CLA2A("Waves CLA-2A Compressor / Limiter", "Waves • Dynamics", false, 8),
    WAVES_CLA76("Waves CLA-76 Compressor / Limiter", "Waves • Dynamics", false, 8),
    WAVES_CLARITY_VX("Waves Clarity Vx", "Waves • Noise Reduction", false, 1),
    WAVES_CLARITY_DEREV("Waves Clarity Vx DeReverb", "Waves • Restoration", false, 2),
    WAVES_CLARITY_DEREV_PRO("Waves Clarity Vx DeReverb Pro", "Waves • Restoration", false, 2),
    WAVES_CLARITY_VX_PRO("Waves Clarity Vx Pro", "Waves • Noise Reduction", false, 1),
    WAVES_DEBREATH("Waves DeBreath", "Waves • Restoration", false, 5),
    WAVES_DEESSER("Waves DeEsser", "Waves • De-Essing", false, 10),
    WAVES_DORROUGH("Waves Dorrough Stereo / Surround", "Waves • Broadcast", false, 16),
    WAVES_F6("Waves F6 Floating-Band Dynamic EQ", "Waves • EQ & Tone", false, 7),
    WAVES_GREG_WELLS("Waves Greg Wells VoiceCentric", "Waves • Special Voice", false, 13),
    WAVES_HEQ("Waves H-EQ Hybrid Equalizer", "Waves • EQ & Tone", false, 7),
    WAVES_KINGS_MIC("Waves King's Microphones (Vintage)", "Waves • Archival Voice", false, 12),
    WAVES_L1("Waves L1 Ultramaximizer", "Waves • Limiting", false, 11),
    WAVES_L2("Waves L2 Ultramaximizer", "Waves • Limiting", false, 11),
    WAVES_L3("Waves L3 Multimaximizer", "Waves • Limiting", false, 11),
    WAVES_LINEAR_EQ("Waves Linear Phase EQ", "Waves • EQ & Tone", false, 7),
    WAVES_MV2("Waves MV2", "Waves • Dynamics", false, 8),
    WAVES_MAXXVOLUME("Waves MaxxVolume", "Waves • Dynamics", false, 9),
    WAVES_NS1("Waves NS1 Noise Suppressor", "Waves • Noise Reduction", false, 1),
    WAVES_PSE("Waves Primary Source Expander (PSE)", "Waves • Restoration", false, 6),
    WAVES_PUIGCHILD("Waves PuigChild 660 / 670", "Waves • Dynamics", false, 8),
    WAVES_PUIGTEC("Waves PuigTec EQP-1A", "Waves • EQ & Tone", false, 7),
    WAVES_Q10("Waves Q10 Equalizer", "Waves • EQ & Tone", false, 7),
    WAVES_RCOMP("Waves Renaissance Compressor (RComp)", "Waves • Dynamics", false, 8),
    WAVES_RDEESSER("Waves Renaissance DeEsser", "Waves • De-Essing", false, 10),
    WAVES_REQ("Waves Renaissance Equalizer (REQ)", "Waves • EQ & Tone", false, 7),
    WAVES_RVOX("Waves Renaissance Vox (RVox)", "Waves • Dynamics", false, 8),
    WAVES_SSL_E("Waves SSL E-Channel", "Waves • EQ & Tone", false, 7),
    WAVES_SSL_G("Waves SSL G-Channel", "Waves • EQ & Tone", false, 7),
    WAVES_SCHEPS_OMNI("Waves Scheps Omni Channel", "Waves • EQ & Tone", false, 13),
    WAVES_SIBILANCE("Waves Sibilance", "Waves • De-Essing", false, 10),
    WAVES_SILK_VOCAL("Waves Silk Vocal", "Waves • Special Voice", false, 13),
    WAVES_VOCAL_RIDER("Waves Vocal Rider", "Waves • Leveling", false, 9),
    WAVES_WLM_PLUS("Waves WLM Plus Loudness Meter", "Waves • Broadcast", false, 11),
    WAVES_WNS("Waves WNS (Waves Noise Suppressor)", "Waves • Noise Reduction", false, 1),
    WAVES_X_CLICK("Waves X-Click", "Waves • Restoration", false, 4),
    WAVES_X_CRACKLE("Waves X-Crackle", "Waves • Restoration", false, 4),
    WAVES_X_HUM("Waves X-Hum", "Waves • Restoration", false, 3),
    WAVES_X_NOISE("Waves X-Noise", "Waves • Noise Reduction", false, 1),
    WAVES_Z_NOISE("Waves Z-Noise", "Waves • Noise Reduction", false, 1)
}

data class ExtraEffectConfig(
    val enabled: Boolean = true,
    val p1: Float = 0.55f,
    val p2: Float = 0.50f,
    val p3: Float = 0.50f
)

data class DspState(
    val noiseGateEnabled: Boolean = false,
    val hpfFreqHz: Float = 80f,
    val noiseThresholdDb: Float = -42f,
    val noiseReductionAmt: Float = 0.75f,

    val eqEnabled: Boolean = false,
    val eqGains: List<Float> = List(8) { 0f },

    val deEsserEnabled: Boolean = false,
    val deEsserFreqHz: Float = 6500f,
    val deEsserAmount: Float = 0.45f,

    val compEnabled: Boolean = false,
    val compThresholdDb: Float = -18f,
    val compRatio: Float = 4.0f,
    val compMakeupDb: Float = 3.0f,

    val exciterEnabled: Boolean = false,
    val airAmount: Float = 0.45f,
    val tubeWarmth: Float = 0.35f,

    val deepVoiceEnabled: Boolean = false,
    val deepSubAmount: Float = 0.55f,
    val deepChestDb: Float = 6.5f,

    val crispAirEnabled: Boolean = false,
    val crispPresence: Float = 0.55f,
    val crispAir: Float = 0.65f,

    val tapeEnabled: Boolean = false,
    val tapeDrive: Float = 0.40f,
    val stereoWidth: Float = 0.35f,

    val reverbEnabled: Boolean = false,
    val reverbMix: Float = 0.15f,
    val reverbDecay: Float = 0.50f,
    val delayMix: Float = 0.0f,
    val delayTimeMs: Float = 240f,

    val limiterEnabled: Boolean = false,
    val masterGainDb: Float = 0.0f,

    val deBreathEnabled: Boolean = false,
    val deBreathAmount: Float = 0.65f,
    val deBreathSensitivity: Float = 0.50f,

    val dePlosiveEnabled: Boolean = false,
    val dePlosiveAmount: Float = 0.70f,

    val deReverbEnabled: Boolean = false,
    val deReverbAmount: Float = 0.55f,

    val deClickEnabled: Boolean = false,
    val deClickAmount: Float = 0.60f,

    val speechLevelerEnabled: Boolean = false,
    val speechLevelerTargetDb: Float = -14f,
    val speechLevelerStrength: Float = 0.65f,

    // NEW: Standalone Ultra-Clean Spectral Noise Reducer
    val ultraDenoiseEnabled: Boolean = false,
    val ultraDenoiseStrength: Float = 0.85f,
    val ultraDenoiseFloorDb: Float = -44f,
    val ultraDenoiseVoicePreserve: Float = 0.75f,
    val ultraDenoiseHumHiss: Float = 0.70f,

    // NEW: 10-Band & 20-Band Graphic EQ Strips
    val eq10Enabled: Boolean = false,
    val eq10Gains: List<Float> = List(10) { 0f },

    val eq20Enabled: Boolean = false,
    val eq20Gains: List<Float> = List(20) { 0f },

    // NEW: Dynamic Waves & Adobe Pro Plugin Configurations
    val extraEffects: Map<EffectType, ExtraEffectConfig> = emptyMap(),

    val vocalVolume: Float = 1.0f,
    val bgmVolume: Float = 0.35f,
    val autoDuckEnabled: Boolean = true,
    val duckAmount: Float = 0.65f,

    val masterBypass: Boolean = false
)

data class StudioPreset(
    val name: String,
    val subtitle: String,
    val activeSlots: List<EffectType>,
    val state: DspState
)

object StudioPresets {
    val all = listOf(
        StudioPreset(
            name = "Pure Noise Removal Only ★",
            subtitle = "Ultra-Clean Spectral Denoiser Only",
            activeSlots = listOf(EffectType.ULTRA_NOISE_REDUCER),
            state = DspState(
                ultraDenoiseEnabled = true,
                ultraDenoiseStrength = 0.88f,
                ultraDenoiseFloorDb = -42f,
                ultraDenoiseVoicePreserve = 0.80f,
                ultraDenoiseHumHiss = 0.75f
            )
        ),
        StudioPreset(
            name = "Bigg Boss / Trailer",
            subtitle = "Heavy Deep Voice + Crisp Air",
            activeSlots = listOf(
                EffectType.ULTRA_NOISE_REDUCER, EffectType.DE_BREATH, EffectType.DE_PLOSIVE,
                EffectType.DEEP_VOICE, EffectType.CRISP_AIR, EffectType.COMPRESSOR,
                EffectType.TAPE_STEREO, EffectType.LIMITER
            ),
            state = DspState(
                ultraDenoiseEnabled = true, ultraDenoiseStrength = 0.80f, ultraDenoiseFloorDb = -44f,
                deBreathEnabled = true, deBreathAmount = 0.65f,
                dePlosiveEnabled = true, dePlosiveAmount = 0.75f,
                deepVoiceEnabled = true, deepSubAmount = 0.75f, deepChestDb = 8.5f,
                crispAirEnabled = true, crispPresence = 0.65f, crispAir = 0.80f,
                compEnabled = true, compThresholdDb = -22f, compRatio = 6.0f, compMakeupDb = 6.0f,
                tapeEnabled = true, tapeDrive = 0.45f, stereoWidth = 0.40f,
                limiterEnabled = true, masterGainDb = 2.5f
            )
        ),
        StudioPreset(
            name = "Mobile to Studio Pro",
            subtitle = "Ultra Denoise + 10-Band EQ + Polish",
            activeSlots = listOf(
                EffectType.ULTRA_NOISE_REDUCER, EffectType.DE_CLICK, EffectType.DE_PLOSIVE,
                EffectType.DE_BREATH, EffectType.SPEECH_LEVELER, EffectType.GRAPHIC_EQ_10,
                EffectType.CRISP_AIR, EffectType.LIMITER
            ),
            state = DspState(
                ultraDenoiseEnabled = true, ultraDenoiseStrength = 0.85f, ultraDenoiseFloorDb = -40f,
                deClickEnabled = true, deClickAmount = 0.60f,
                dePlosiveEnabled = true, dePlosiveAmount = 0.75f,
                deBreathEnabled = true, deBreathAmount = 0.70f,
                speechLevelerEnabled = true, speechLevelerTargetDb = -14f, speechLevelerStrength = 0.70f,
                eq10Enabled = true, eq10Gains = listOf(-4f, -1f, 3.5f, -3.5f, -1.5f, 1.0f, 2.5f, 4.0f, 3.0f, 3.5f),
                crispAirEnabled = true, crispPresence = 0.55f, crispAir = 0.70f,
                limiterEnabled = true, masterGainDb = 2.0f
            )
        ),
        StudioPreset(
            name = "Film / Cinema VO",
            subtitle = "Rich Movie Theater Voice",
            activeSlots = listOf(
                EffectType.ULTRA_NOISE_REDUCER, EffectType.DEEP_VOICE, EffectType.PARAMETRIC_EQ,
                EffectType.CRISP_AIR, EffectType.COMPRESSOR, EffectType.TAPE_STEREO,
                EffectType.REVERB_DELAY, EffectType.LIMITER
            ),
            state = DspState(
                ultraDenoiseEnabled = true, ultraDenoiseStrength = 0.75f,
                deepVoiceEnabled = true, deepSubAmount = 0.50f, deepChestDb = 5.5f,
                eqEnabled = true, eqGains = listOf(0f, 3.0f, -3.5f, -1.0f, 1.5f, 3.0f, 2.0f, 3.0f),
                crispAirEnabled = true, crispPresence = 0.45f, crispAir = 0.65f,
                compEnabled = true, compThresholdDb = -20f, compRatio = 4.5f, compMakeupDb = 4.5f,
                tapeEnabled = true, tapeDrive = 0.55f, stereoWidth = 0.45f,
                reverbEnabled = true, reverbMix = 0.12f, reverbDecay = 0.45f,
                limiterEnabled = true, masterGainDb = 2.0f
            )
        ),
        StudioPreset(
            name = "Hindi Documentary",
            subtitle = "Deep Chest + Broadcast Air",
            activeSlots = listOf(
                EffectType.ULTRA_NOISE_REDUCER, EffectType.DE_BREATH, EffectType.PARAMETRIC_EQ,
                EffectType.DE_ESSER, EffectType.COMPRESSOR, EffectType.CRISP_AIR, EffectType.LIMITER
            ),
            state = DspState(
                ultraDenoiseEnabled = true, ultraDenoiseStrength = 0.80f,
                deBreathEnabled = true, deBreathAmount = 0.60f,
                eqEnabled = true, eqGains = listOf(-1.5f, 4.0f, -3.5f, -1.0f, 1.5f, 4.0f, 2.5f, 3.5f),
                deEsserEnabled = true, deEsserAmount = 0.50f,
                compEnabled = true, compThresholdDb = -20f, compRatio = 4.5f, compMakeupDb = 4.5f,
                crispAirEnabled = true, crispPresence = 0.50f, crispAir = 0.60f,
                limiterEnabled = true, masterGainDb = 2.0f
            )
        ),
        StudioPreset(
            name = "Studio Music Vocal",
            subtitle = "Silky Air + Plate Reverb",
            activeSlots = listOf(
                EffectType.PARAMETRIC_EQ, EffectType.DE_ESSER, EffectType.COMPRESSOR,
                EffectType.CRISP_AIR, EffectType.REVERB_DELAY, EffectType.LIMITER
            ),
            state = DspState(
                eqEnabled = true, eqGains = listOf(-3.0f, 1.5f, -2.5f, -1.0f, 1.5f, 3.5f, 4.0f, 5.5f),
                deEsserEnabled = true, deEsserAmount = 0.45f,
                compEnabled = true, compThresholdDb = -22f, compRatio = 5.5f, compMakeupDb = 5.5f,
                crispAirEnabled = true, crispPresence = 0.55f, crispAir = 0.85f,
                reverbEnabled = true, reverbMix = 0.30f, reverbDecay = 0.72f, delayMix = 0.18f, delayTimeMs = 280f,
                limiterEnabled = true, masterGainDb = 2.0f
            )
        ),
        StudioPreset(
            name = "90s Retro Warmth",
            subtitle = "Analog Tape + Classic Echo",
            activeSlots = listOf(
                EffectType.PARAMETRIC_EQ, EffectType.COMPRESSOR,
                EffectType.TAPE_STEREO, EffectType.REVERB_DELAY, EffectType.LIMITER
            ),
            state = DspState(
                eqEnabled = true, eqGains = listOf(0.0f, 3.5f, -1.5f, 1.5f, 2.5f, 1.5f, 0.5f, 2.0f),
                compEnabled = true, compThresholdDb = -18f, compRatio = 4.0f, compMakeupDb = 4.0f,
                tapeEnabled = true, tapeDrive = 0.85f, stereoWidth = 0.35f,
                reverbEnabled = true, reverbMix = 0.34f, reverbDecay = 0.78f, delayMix = 0.25f, delayTimeMs = 340f,
                limiterEnabled = true, masterGainDb = 1.5f
            )
        )
    )
}

object NativeAudioEngine {
    init { System.loadLibrary("studio_dsp_engine") }

    external fun initEngine()
    external fun loadVocalPcm(pcm: FloatArray, sampleRate: Int)
    external fun loadBgmPcm(pcm: FloatArray)
    external fun clearBgm()
    external fun setLooping(loop: Boolean)
    external fun play(): Boolean
    external fun stop()
    external fun seek(sampleIdx: Int)
    external fun getProgress(): Float
    external fun isPlaying(): Boolean
    external fun getLiveMeters(): FloatArray

    external fun updateAllParams(
        noiseEn: Boolean, hpfHz: Float, noiseThresh: Float, noiseAmt: Float,
        eqEn: Boolean, eqGains: FloatArray,
        deEssEn: Boolean, deEssFreq: Float, deEssAmt: Float,
        compEn: Boolean, compThresh: Float, compRatio: Float, compMakeup: Float,
        exciterEn: Boolean, airAmt: Float, warmthAmt: Float,
        deepEn: Boolean, deepSubAmt: Float, deepChestDb: Float,
        crispEn: Boolean, crispPres: Float, crispAir: Float,
        tapeEn: Boolean, tapeDrive: Float, stereoWidth: Float,
        reverbEn: Boolean, reverbMix: Float, reverbDecay: Float, delayMix: Float, delayTimeMs: Float,
        limiterEn: Boolean, masterGainDb: Float,
        deBreathEn: Boolean, deBreathAmt: Float, deBreathSens: Float,
        dePlosiveEn: Boolean, dePlosiveAmt: Float,
        deReverbEn: Boolean, deReverbAmt: Float,
        deClickEn: Boolean, deClickAmt: Float,
        levelerEn: Boolean, levelerTargetDb: Float, levelerStrength: Float,
        ultraEn: Boolean, ultraStr: Float, ultraFloorDb: Float, ultraVoicePres: Float, ultraHumHiss: Float,
        eq10En: Boolean, eq10Gains: FloatArray,
        eq20En: Boolean, eq20Gains: FloatArray,
        extraBehaviors: IntArray, extraP1: FloatArray, extraP2: FloatArray, extraP3: FloatArray,
        vocalVol: Float, bgmVol: Float, autoDuck: Boolean, duckAmt: Float,
        masterBypass: Boolean
    )

    external fun renderOfflineAudio(): FloatArray

    fun applyState(s: DspState) {
        val activeExtras = s.extraEffects.entries.filter { it.value.enabled && it.key.dspBehavior > 0 }.take(16)
        val behaviors = IntArray(activeExtras.size) { activeExtras[it].key.dspBehavior }
        val p1 = FloatArray(activeExtras.size) { activeExtras[it].value.p1 }
        val p2 = FloatArray(activeExtras.size) { activeExtras[it].value.p2 }
        val p3 = FloatArray(activeExtras.size) { activeExtras[it].value.p3 }

        updateAllParams(
            s.noiseGateEnabled, s.hpfFreqHz, s.noiseThresholdDb, s.noiseReductionAmt,
            s.eqEnabled, s.eqGains.toFloatArray(),
            s.deEsserEnabled, s.deEsserFreqHz, s.deEsserAmount,
            s.compEnabled, s.compThresholdDb, s.compRatio, s.compMakeupDb,
            s.exciterEnabled, s.airAmount, s.tubeWarmth,
            s.deepVoiceEnabled, s.deepSubAmount, s.deepChestDb,
            s.crispAirEnabled, s.crispPresence, s.crispAir,
            s.tapeEnabled, s.tapeDrive, s.stereoWidth,
            s.reverbEnabled, s.reverbMix, s.reverbDecay, s.delayMix, s.delayTimeMs,
            s.limiterEnabled, s.masterGainDb,
            s.deBreathEnabled, s.deBreathAmount, s.deBreathSensitivity,
            s.dePlosiveEnabled, s.dePlosiveAmount,
            s.deReverbEnabled, s.deReverbAmount,
            s.deClickEnabled, s.deClickAmount,
            s.speechLevelerEnabled, s.speechLevelerTargetDb, s.speechLevelerStrength,
            s.ultraDenoiseEnabled, s.ultraDenoiseStrength, s.ultraDenoiseFloorDb, s.ultraDenoiseVoicePreserve, s.ultraDenoiseHumHiss,
            s.eq10Enabled, s.eq10Gains.toFloatArray(),
            s.eq20Enabled, s.eq20Gains.toFloatArray(),
            behaviors, p1, p2, p3,
            s.vocalVolume, s.bgmVolume, s.autoDuckEnabled, s.duckAmount,
            s.masterBypass
        )
    }
}
