package com.studio.auditionglass

data class DspState(
    // 1. Clarity Noise Cleaner
    val noiseGateEnabled: Boolean = true,
    val hpfFreqHz: Float = 75f,
    val noiseThresholdDb: Float = -46f,
    val noiseReductionAmt: Float = 0.85f,

    // 2. 8-Band Parametric EQ (60, 120, 280, 600, 1.5k, 3.5k, 7k, 12k)
    val eqEnabled: Boolean = true,
    val eqGains: List<Float> = listOf(-1.0f, 2.5f, -3.0f, -1.0f, 1.5f, 3.0f, 1.5f, 2.5f),

    // 3. Split-Band De-Esser
    val deEsserEnabled: Boolean = true,
    val deEsserAmount: Float = 0.40f,

    // 4. CLA-76 / RVox Compressor
    val compEnabled: Boolean = true,
    val compThresholdDb: Float = -18f,
    val compRatio: Float = 4.0f,
    val compMakeupDb: Float = 3.5f,

    // 5. Aphex Fresh Air & Tube Warmth
    val exciterEnabled: Boolean = true,
    val airAmount: Float = 0.35f,
    val tubeWarmth: Float = 0.25f,

    // 6. H-Reverb & Delay
    val reverbEnabled: Boolean = true,
    val reverbMix: Float = 0.08f,
    val reverbDecay: Float = 0.45f,
    val delayMix: Float = 0.0f,

    // 7. L2 Broadcast Limiter & Master
    val limiterEnabled: Boolean = true,
    val masterGainDb: Float = 1.5f,

    // 8. Multi-Track BGM & Auto-Ducking
    val vocalVolume: Float = 1.0f,
    val bgmVolume: Float = 0.30f,
    val autoDuckEnabled: Boolean = true,
    val duckAmount: Float = 0.60f,

    val masterBypass: Boolean = false
)

data class StudioPreset(
    val name: String,
    val subtitle: String,
    val state: DspState
)

object StudioPresets {
    val all = listOf(
        StudioPreset(
            name = "Hindi Documentary",
            subtitle = "Deep Chest Bass + Crisp Broadcast Air",
            state = DspState(
                noiseThresholdDb = -44f, noiseReductionAmt = 0.90f,
                eqGains = listOf(-1.5f, 3.5f, -3.5f, -1.0f, 1.5f, 3.5f, 2.0f, 3.0f),
                deEsserAmount = 0.45f,
                compThresholdDb = -19f, compRatio = 4.5f, compMakeupDb = 4.5f,
                airAmount = 0.42f, tubeWarmth = 0.30f,
                reverbMix = 0.05f, reverbDecay = 0.35f, delayMix = 0.0f,
                masterGainDb = 2.0f
            )
        ),
        StudioPreset(
            name = "English Narration",
            subtitle = "Netflix / Discovery Ultra-Clean Voice",
            state = DspState(
                noiseThresholdDb = -48f, noiseReductionAmt = 0.85f,
                eqGains = listOf(-2.0f, 2.5f, -3.0f, -0.5f, 2.0f, 4.0f, 2.5f, 3.5f),
                deEsserAmount = 0.50f,
                compThresholdDb = -17f, compRatio = 3.8f, compMakeupDb = 3.5f,
                airAmount = 0.48f, tubeWarmth = 0.20f,
                reverbMix = 0.04f, reverbDecay = 0.30f, delayMix = 0.0f,
                masterGainDb = 1.5f
            )
        ),
        StudioPreset(
            name = "Studio Music Vocal",
            subtitle = "Silky Air + Plate Reverb + Punch",
            state = DspState(
                noiseThresholdDb = -50f, noiseReductionAmt = 0.75f,
                eqGains = listOf(-3.0f, 1.0f, -2.5f, -1.0f, 1.0f, 3.0f, 3.5f, 4.5f),
                deEsserAmount = 0.40f,
                compThresholdDb = -20f, compRatio = 5.0f, compMakeupDb = 5.0f,
                airAmount = 0.60f, tubeWarmth = 0.35f,
                reverbMix = 0.22f, reverbDecay = 0.65f, delayMix = 0.12f,
                masterGainDb = 2.0f
            )
        ),
        StudioPreset(
            name = "90s Retro Warmth",
            subtitle = "Analog Tape Glow + Classic Echo",
            state = DspState(
                noiseThresholdDb = -46f, noiseReductionAmt = 0.70f,
                eqGains = listOf(0.0f, 3.0f, -1.5f, 1.0f, 2.5f, 1.5f, 0.5f, 1.5f),
                deEsserAmount = 0.30f,
                compThresholdDb = -16f, compRatio = 3.5f, compMakeupDb = 3.5f,
                airAmount = 0.20f, tubeWarmth = 0.65f,
                reverbMix = 0.26f, reverbDecay = 0.72f, delayMix = 0.18f,
                masterGainDb = 1.5f
            )
        ),
        StudioPreset(
            name = "Raw Podcast / YT",
            subtitle = "Heavy Noise Cut + -14 LUFS Loudness",
            state = DspState(
                noiseThresholdDb = -40f, noiseReductionAmt = 0.95f,
                eqGains = listOf(-2.5f, 2.0f, -4.0f, -1.5f, 1.5f, 3.0f, 1.5f, 2.0f),
                deEsserAmount = 0.45f,
                compThresholdDb = -22f, compRatio = 5.5f, compMakeupDb = 6.0f,
                airAmount = 0.30f, tubeWarmth = 0.15f,
                reverbMix = 0.0f, reverbDecay = 0.20f, delayMix = 0.0f,
                masterGainDb = 3.0f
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
    external fun play(): Boolean
    external fun stop()
    external fun seek(sampleIdx: Int)
    external fun getProgress(): Float
    external fun isPlaying(): Boolean
    external fun getLiveMeters(): FloatArray

    external fun updateAllParams(
        noiseEn: Boolean, hpfHz: Float, noiseThresh: Float, noiseAmt: Float,
        eqEn: Boolean, eqGains: FloatArray,
        deEssEn: Boolean, deEssAmt: Float,
        compEn: Boolean, compThresh: Float, compRatio: Float, compMakeup: Float,
        exciterEn: Boolean, airAmt: Float, warmthAmt: Float,
        reverbEn: Boolean, reverbMix: Float, reverbDecay: Float, delayMix: Float,
        limiterEn: Boolean, masterGainDb: Float,
        vocalVol: Float, bgmVol: Float, autoDuck: Boolean, duckAmt: Float,
        masterBypass: Boolean
    )

    external fun renderOfflineAudio(): FloatArray

    fun applyState(s: DspState) {
        updateAllParams(
            s.noiseGateEnabled, s.hpfFreqHz, s.noiseThresholdDb, s.noiseReductionAmt,
            s.eqEnabled, s.eqGains.toFloatArray(),
            s.deEsserEnabled, s.deEsserAmount,
            s.compEnabled, s.compThresholdDb, s.compRatio, s.compMakeupDb,
            s.exciterEnabled, s.airAmount, s.tubeWarmth,
            s.reverbEnabled, s.reverbMix, s.reverbDecay, s.delayMix,
            s.limiterEnabled, s.masterGainDb,
            s.vocalVolume, s.bgmVolume, s.autoDuckEnabled, s.duckAmount,
            s.masterBypass
        )
    }
}
