package com.studio.auditionglass

enum class EffectType(val title: String, val category: String) {
    NOISE_CLEANER("Clarity Spectral Noise", "Noise Reduction"),
    PARAMETRIC_EQ("Q10 / F6 Parametric EQ", "Filter & EQ"),
    DE_ESSER("Sibilance De-Esser", "Dynamics"),
    COMPRESSOR("CLA-76 / RVox Compressor", "Dynamics"),
    AIR_WARMTH("Aphex Fresh Air & Warmth", "Harmonic Exciter"),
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

    // 5. Aphex Fresh Air & Tube Warmth (Supports up to 2.0 = 200% Extreme)
    val exciterEnabled: Boolean = false,
    val airAmount: Float = 0.45f,
    val tubeWarmth: Float = 0.35f,

    // 6. H-Reverb & Delay
    val reverbEnabled: Boolean = false,
    val reverbMix: Float = 0.18f,
    val reverbDecay: Float = 0.50f,
    val delayMix: Float = 0.0f,
    val delayTimeMs: Float = 240f,

    // 7. L2 Broadcast Limiter & Master
    val limiterEnabled: Boolean = false,
    val masterGainDb: Float = 0.0f,

    // 8. Multi-Track BGM & Auto-Ducking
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
            name = "Hindi Documentary",
            subtitle = "Deep Bass + Broadcast Air",
            activeSlots = listOf(
                EffectType.NOISE_CLEANER, EffectType.PARAMETRIC_EQ,
                EffectType.DE_ESSER, EffectType.COMPRESSOR,
                EffectType.AIR_WARMTH, EffectType.LIMITER
            ),
            state = DspState(
                noiseGateEnabled = true, noiseThresholdDb = -38f, noiseReductionAmt = 0.85f,
                eqEnabled = true, eqGains = listOf(-1.5f, 4.0f, -3.5f, -1.0f, 1.5f, 4.0f, 2.5f, 3.5f),
                deEsserEnabled = true, deEsserAmount = 0.45f,
                compEnabled = true, compThresholdDb = -20f, compRatio = 4.5f, compMakeupDb = 4.5f,
                exciterEnabled = true, airAmount = 0.55f, tubeWarmth = 0.40f,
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
            name = "Studio Music Vocal",
            subtitle = "Silky Air + Plate Reverb",
            activeSlots = listOf(
                EffectType.PARAMETRIC_EQ, EffectType.DE_ESSER,
                EffectType.COMPRESSOR, EffectType.AIR_WARMTH,
                EffectType.REVERB_DELAY, EffectType.LIMITER
            ),
            state = DspState(
                eqEnabled = true, eqGains = listOf(-3.0f, 1.5f, -2.5f, -1.0f, 1.5f, 3.5f, 4.0f, 5.5f),
                deEsserEnabled = true, deEsserAmount = 0.45f,
                compEnabled = true, compThresholdDb = -22f, compRatio = 5.5f, compMakeupDb = 5.5f,
                exciterEnabled = true, airAmount = 0.75f, tubeWarmth = 0.40f,
                reverbEnabled = true, reverbMix = 0.32f, reverbDecay = 0.72f, delayMix = 0.18f, delayTimeMs = 280f,
                limiterEnabled = true, masterGainDb = 2.0f
            )
        ),
        StudioPreset(
            name = "90s Retro Warmth",
            subtitle = "Analog Glow + Classic Echo",
            activeSlots = listOf(
                EffectType.PARAMETRIC_EQ, EffectType.COMPRESSOR,
                EffectType.AIR_WARMTH, EffectType.REVERB_DELAY, EffectType.LIMITER
            ),
            state = DspState(
                eqEnabled = true, eqGains = listOf(0.0f, 3.5f, -1.5f, 1.5f, 2.5f, 1.5f, 0.5f, 2.0f),
                compEnabled = true, compThresholdDb = -18f, compRatio = 4.0f, compMakeupDb = 4.0f,
                exciterEnabled = true, airAmount = 0.30f, tubeWarmth = 0.85f,
                reverbEnabled = true, reverbMix = 0.36f, reverbDecay = 0.80f, delayMix = 0.26f, delayTimeMs = 340f,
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
            s.reverbEnabled, s.reverbMix, s.reverbDecay, s.delayMix, s.delayTimeMs,
            s.limiterEnabled, s.masterGainDb,
            s.vocalVolume, s.bgmVolume, s.autoDuckEnabled, s.duckAmount,
            s.masterBypass
        )
    }
}
