package com.studio.auditionglass

enum class EffectType(val title: String, val category: String) {
    CRISP_AIR("Bigg Boss Crisp Air", "Vocal Clarity"),
    DEEP_VOICE("Deep Voice & Sub-Bass", "Voice Depth"),
    NOISE_CLEANER("Clarity Spectral Noise", "Noise Reduction"),
    PARAMETRIC_EQ("Q10 / F6 Parametric EQ", "Filter & EQ"),
    DE_ESSER("Sibilance De-Esser", "Dynamics"),
    COMPRESSOR("CLA-76 / RVox Compressor", "Dynamics"),
    AIR_WARMTH("Aphex Fresh Air & Warmth", "Harmonic Exciter"),
    TAPE_STEREO("Analog Tape & Stereo Body", "Film Saturation"),
    REVERB_DELAY("H-Reverb & Stereo Delay", "Reverb & Echo"),
    LIMITER("L2 Broadcast Limiter", "Mastering")
}

data class DspState(
    // 1. Clarity Noise Cleaner (Default OFF - Clean Start)
    val noiseGateEnabled: Boolean = false,
    val hpfFreqHz: Float = 80f,
    val noiseThresholdDb: Float = -42f,
    val noiseReductionAmt: Float = 0.75f,

    // 2. 8-Band Parametric EQ (Default Flat 0dB & OFF)
    val eqEnabled: Boolean = false,
    val eqGains: List<Float> = listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f),

    // 3. Split-Band De-Esser
    val deEsserEnabled: Boolean = false,
    val deEsserFreqHz: Float = 6500f,
    val deEsserAmount: Float = 0.45f,

    // 4. CLA-76 / RVox Compressor
    val compEnabled: Boolean = false,
    val compThresholdDb: Float = -18f,
    val compRatio: Float = 4.0f,
    val compMakeupDb: Float = 3.0f,

    // 5. Aphex Fresh Air & Tube Warmth
    val exciterEnabled: Boolean = false,
    val airAmount: Float = 0.45f,
    val tubeWarmth: Float = 0.35f,

    // 6. Deep Voice & Sub-Bass
    val deepVoiceEnabled: Boolean = false,
    val deepSubAmount: Float = 0.55f,
    val deepChestDb: Float = 6.5f,

    // 7. Bigg Boss Ultra-Crisp Air
    val crispAirEnabled: Boolean = false,
    val crispPresence: Float = 0.55f,
    val crispAir: Float = 0.65f,

    // 8. Analog Tape & Stereo Body
    val tapeEnabled: Boolean = false,
    val tapeDrive: Float = 0.40f,
    val stereoWidth: Float = 0.35f,

    // 9. H-Reverb & Delay
    val reverbEnabled: Boolean = false,
    val reverbMix: Float = 0.15f,
    val reverbDecay: Float = 0.50f,
    val delayMix: Float = 0.0f,
    val delayTimeMs: Float = 240f,

    // 10. L2 Broadcast Limiter & Master
    val limiterEnabled: Boolean = false,
    val masterGainDb: Float = 0.0f,

    // 11. Multi-Track BGM & Auto-Ducking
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
            name = "Bigg Boss / Trailer",
            subtitle = "Heavy Deep Voice + Crisp Air",
            activeSlots = listOf(
                EffectType.NOISE_CLEANER, EffectType.DEEP_VOICE,
                EffectType.CRISP_AIR, EffectType.COMPRESSOR,
                EffectType.TAPE_STEREO, EffectType.LIMITER
            ),
            state = DspState(
                noiseGateEnabled = true, hpfFreqHz = 60f, noiseThresholdDb = -40f, noiseReductionAmt = 0.85f,
                deepVoiceEnabled = true, deepSubAmount = 0.75f, deepChestDb = 8.5f,
                crispAirEnabled = true, crispPresence = 0.65f, crispAir = 0.80f,
                compEnabled = true, compThresholdDb = -22f, compRatio = 6.0f, compMakeupDb = 6.0f,
                tapeEnabled = true, tapeDrive = 0.45f, stereoWidth = 0.40f,
                limiterEnabled = true, masterGainDb = 2.5f
            )
        ),
        StudioPreset(
            name = "Film / Cinema VO",
            subtitle = "Rich Movie Theater Voice",
            activeSlots = listOf(
                EffectType.NOISE_CLEANER, EffectType.DEEP_VOICE,
                EffectType.PARAMETRIC_EQ, EffectType.CRISP_AIR,
                EffectType.COMPRESSOR, EffectType.TAPE_STEREO,
                EffectType.REVERB_DELAY, EffectType.LIMITER
            ),
            state = DspState(
                noiseGateEnabled = true, hpfFreqHz = 65f, noiseThresholdDb = -42f, noiseReductionAmt = 0.80f,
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
            name = "Mobile to Studio Pro",
            subtitle = "Phone Mic -> Condenser Mic",
            activeSlots = listOf(
                EffectType.NOISE_CLEANER, EffectType.PARAMETRIC_EQ,
                EffectType.DE_ESSER, EffectType.COMPRESSOR,
                EffectType.CRISP_AIR, EffectType.DEEP_VOICE, EffectType.LIMITER
            ),
            state = DspState(
                noiseGateEnabled = true, hpfFreqHz = 85f, noiseThresholdDb = -36f, noiseReductionAmt = 0.90f,
                eqEnabled = true, eqGains = listOf(-2.0f, 3.5f, -4.5f, -2.0f, 1.5f, 4.0f, 2.5f, 4.0f),
                deEsserEnabled = true, deEsserAmount = 0.50f,
                compEnabled = true, compThresholdDb = -22f, compRatio = 5.0f, compMakeupDb = 5.5f,
                crispAirEnabled = true, crispPresence = 0.55f, crispAir = 0.70f,
                deepVoiceEnabled = true, deepSubAmount = 0.35f, deepChestDb = 4.0f,
                limiterEnabled = true, masterGainDb = 2.5f
            )
        ),
        StudioPreset(
            name = "Hindi Documentary",
            subtitle = "Deep Chest + Broadcast Air",
            activeSlots = listOf(
                EffectType.NOISE_CLEANER, EffectType.PARAMETRIC_EQ,
                EffectType.DE_ESSER, EffectType.COMPRESSOR,
                EffectType.CRISP_AIR, EffectType.LIMITER
            ),
            state = DspState(
                noiseGateEnabled = true, noiseThresholdDb = -38f, noiseReductionAmt = 0.85f,
                eqEnabled = true, eqGains = listOf(-1.5f, 4.0f, -3.5f, -1.0f, 1.5f, 4.0f, 2.5f, 3.5f),
                deEsserEnabled = true, deEsserAmount = 0.45f,
                compEnabled = true, compThresholdDb = -20f, compRatio = 4.5f, compMakeupDb = 4.5f,
                crispAirEnabled = true, crispPresence = 0.50f, crispAir = 0.60f,
                limiterEnabled = true, masterGainDb = 2.0f
            )
        ),
        StudioPreset(
            name = "English Narration",
            subtitle = "Netflix / Discovery Clean",
            activeSlots = listOf(
                EffectType.NOISE_CLEANER, EffectType.PARAMETRIC_EQ,
                EffectType.COMPRESSOR, EffectType.AIR_WARMTH, EffectType.LIMITER
            ),
            state = DspState(
                noiseGateEnabled = true, noiseThresholdDb = -42f, noiseReductionAmt = 0.80f,
                eqEnabled = true, eqGains = listOf(-2.0f, 3.0f, -3.0f, -0.5f, 2.0f, 4.5f, 3.0f, 4.0f),
                compEnabled = true, compThresholdDb = -18f, compRatio = 4.0f, compMakeupDb = 4.0f,
                exciterEnabled = true, airAmount = 0.65f, tubeWarmth = 0.25f,
                limiterEnabled = true, masterGainDb = 1.5f
            )
        ),
        StudioPreset(
            name = "Radio / RJ Punch",
            subtitle = "Loud FM Broadcast Energy",
            activeSlots = listOf(
                EffectType.NOISE_CLEANER, EffectType.DEEP_VOICE,
                EffectType.COMPRESSOR, EffectType.CRISP_AIR, EffectType.LIMITER
            ),
            state = DspState(
                noiseGateEnabled = true, noiseThresholdDb = -38f, noiseReductionAmt = 0.85f,
                deepVoiceEnabled = true, deepSubAmount = 0.45f, deepChestDb = 6.0f,
                compEnabled = true, compThresholdDb = -25f, compRatio = 7.5f, compMakeupDb = 8.0f,
                crispAirEnabled = true, crispPresence = 0.70f, crispAir = 0.75f,
                limiterEnabled = true, masterGainDb = 3.5f
            )
        ),
        StudioPreset(
            name = "Studio Music Vocal",
            subtitle = "Silky Air + Plate Reverb",
            activeSlots = listOf(
                EffectType.PARAMETRIC_EQ, EffectType.DE_ESSER,
                EffectType.COMPRESSOR, EffectType.CRISP_AIR,
                EffectType.REVERB_DELAY, EffectType.LIMITER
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
        ),
        StudioPreset(
            name = "Raw Podcast / YT",
            subtitle = "Heavy Noise Cut + Loud",
            activeSlots = listOf(
                EffectType.NOISE_CLEANER, EffectType.PARAMETRIC_EQ,
                EffectType.COMPRESSOR, EffectType.LIMITER
            ),
            state = DspState(
                noiseGateEnabled = true, noiseThresholdDb = -34f, noiseReductionAmt = 0.95f,
                eqEnabled = true, eqGains = listOf(-2.5f, 2.5f, -4.0f, -1.5f, 1.5f, 3.5f, 1.5f, 2.5f),
                compEnabled = true, compThresholdDb = -24f, compRatio = 6.0f, compMakeupDb = 6.5f,
                limiterEnabled = true, masterGainDb = 3.0f
            )
        )
    )
}

object NativeAudioEngine {
    init {
        System.loadLibrary("studio_dsp_engine")
    }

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
        vocalVol: Float, bgmVol: Float, autoDuck: Boolean, duckAmt: Float,
        masterBypass: Boolean
    )

    external fun renderOfflineAudio(): FloatArray

    fun applyState(s: DspState) {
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
            s.vocalVolume, s.bgmVolume, s.autoDuckEnabled, s.duckAmount,
            s.masterBypass
        )
    }
}
