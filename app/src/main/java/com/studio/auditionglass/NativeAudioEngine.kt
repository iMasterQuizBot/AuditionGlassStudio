package com.studio.auditionglass

data class DspState(
    // 1. Clarity Noise Cleaner
    val noiseGateEnabled: Boolean = true,
    val hpfFreqHz: Float = 80f,
    val noiseThresholdDb: Float = -40f,
    val noiseReductionAmt: Float = 0.80f,

    // 2. 8-Band Parametric EQ
    val eqEnabled: Boolean = true,
    val eqGains: List<Float> = listOf(-1.0f, 2.5f, -3.0f, -1.0f, 1.5f, 3.0f, 1.5f, 2.5f),

    // 3. Split-Band De-Esser
    val deEsserEnabled: Boolean = true,
    val deEsserFreqHz: Float = 6500f,
    val deEsserAmount: Float = 0.45f,

    // 4. CLA-76 / RVox Compressor
    val compEnabled: Boolean = true,
    val compThresholdDb: Float = -18f,
    val compRatio: Float = 4.5f,
    val compMakeupDb: Float = 4.0f,

    // 5. Aphex Fresh Air & Tube Warmth
    val exciterEnabled: Boolean = true,
    val airAmount: Float = 0.40f,
    val tubeWarmth: Float = 0.30f,

    // 6. H-Reverb & Delay
    val reverbEnabled: Boolean = true,
    val reverbMix: Float = 0.10f,
    val reverbDecay: Float = 0.45f,
    val delayMix: Float = 0.0f,
    val delayTimeMs: Float = 240f,

    // 7. L2 Broadcast Limiter & Master
    val limiterEnabled: Boolean = true,
    val masterGainDb: Float = 1.5f,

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
    val state: DspState
)

object StudioPresets {
    val all = listOf(
        StudioPreset(
            name = "Hindi Documentary",
            subtitle = "Deep Chest Bass + Crisp Broadcast Air",
            state = DspState(
                noiseThresholdDb = -38f, noiseReductionAmt = 0.85f,
                eqGains = listOf(-1.5f, 3.5f, -3.5f, -1.0f, 1.5f, 3.5f, 2.0f, 3.0f),
                deEsserAmount = 0.45f,
                compThresholdDb = -20f, compRatio = 4.5f, compMakeupDb = 4.5f,
                airAmount = 0.45f, tubeWarmth = 0.35f,
                reverbMix = 0.08f, reverbDecay = 0.38f, delayMix = 0.0f,
                masterGainDb = 2.0f
            )
        ),
        StudioPreset(
            name = "English Narration",
            subtitle = "Netflix / Discovery Ultra-Clean Voice",
            state = DspState(
                noiseThresholdDb = -42f, noiseReductionAmt = 0.80f,
                eqGains = listOf(-2.0f, 2.5f, -3.0f, -0.5f, 2.0f, 4.0f, 2.5f, 3.5f),
                deEsserAmount = 0.50f,
                compThresholdDb = -18f, compRatio = 4.0f, compMakeupDb = 4.0f,
                airAmount = 0.55f, tubeWarmth = 0.25f,
                reverbMix = 0.06f, reverbDecay = 0.32f, delayMix = 0.0f,
                masterGainDb = 1.5f
            )
        ),
        StudioPreset(
            name = "Studio Music Vocal",
            subtitle = "Silky Air + Plate Reverb + Punch",
            state = DspState(
                noiseThresholdDb = -46f, noiseReductionAmt = 0.70f,
                eqGains = listOf(-3.0f, 1.0f, -2.5f, -1.0f, 1.0f, 3.0f, 3.5f, 4.5f),
                deEsserAmount = 0.40f,
                compThresholdDb = -22f, compRatio = 5.5f, compMakeupDb = 5.5f,
                airAmount = 0.65f, tubeWarmth = 0.35f,
                reverbMix = 0.30f, reverbDecay = 0.70f, delayMix = 0.16f, delayTimeMs = 280f,
                masterGainDb = 2.0f
            )
        ),
        StudioPreset(
            name = "90s Retro Warmth",
            subtitle = "Analog Tape Glow + Classic Echo",
            state = DspState(
                noiseThresholdDb = -44f, noiseReductionAmt = 0.65f,
                eqGains = listOf(0.0f, 3.0f, -1.5f, 1.0f, 2.5f, 1.5f, 0.5f, 1.5f),
                deEsserAmount = 0.30f,
                compThresholdDb = -18f, compRatio = 4.0f, compMakeupDb = 4.0f,
                airAmount = 0.25f, tubeWarmth = 0.70f,
                reverbMix = 0.34f, reverbDecay = 0.78f, delayMix = 0.24f, delayTimeMs = 340f,
                masterGainDb = 1.5f
            )
        ),
        StudioPreset(
            name = "Raw Podcast / YT",
            subtitle = "Heavy Noise Cut + -14 LUFS Loudness",
            state = DspState(
                noiseThresholdDb = -34f, noiseReductionAmt = 0.95f,
                eqGains = listOf(-2.5f, 2.0f, -4.0f, -1.5f, 1.5f, 3.0f, 1.5f, 2.0f),
                deEsserAmount = 0.50f,
                compThresholdDb = -24f, compRatio = 6.0f, compMakeupDb = 6.5f,
                airAmount = 0.35f, tubeWarmth = 0.20f,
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
