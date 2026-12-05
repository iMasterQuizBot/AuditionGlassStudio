#pragma once
#include <cmath>
#include <vector>
#include <array>
#include <algorithm>
#include <atomic>

#ifndef M_PI
#define M_PI 3.14159265358979323846
#endif

struct StudioDspParams {
    // 1. Clarity Multi-Band Spectral Denoiser & Rumble Filter
    bool noiseGateEnabled = false;
    float hpfFreqHz = 80.0f;
    float noiseThresholdDb = -42.0f;
    float noiseReductionAmt = 0.75f;

    // 2. 8-Band Interactive Parametric EQ
    bool eqEnabled = false;
    float eqGainDb[8] = {0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f};

    // 3. Split-Band De-Esser
    bool deEsserEnabled = false;
    float deEsserFreqHz = 6500.0f;
    float deEsserAmount = 0.45f;

    // 4. CLA-76 / RVox Dual Compressor
    bool compEnabled = false;
    float compThresholdDb = -18.0f;
    float compRatio = 4.0f;
    float compAttackMs = 6.0f;
    float compReleaseMs = 100.0f;
    float compMakeupDb = 3.0f;

    // 5. Aphex Fresh Air & Analog Tube Warmth
    bool exciterEnabled = false;
    float airAmount = 0.45f;
    float tubeWarmth = 0.35f;

    // 6. Deep Voice & Sub-Bass Resonator (Bigg Boss / Trailer)
    bool deepVoiceEnabled = false;
    float deepSubAmount = 0.50f;       // 0.0 to 2.0 (Sub-harmonic bass)
    float deepChestDb = 6.0f;          // 0dB to +18dB (95Hz Chest Boom)

    // 7. Bigg Boss Ultra-Crisp Air & Presence
    bool crispAirEnabled = false;
    float crispPresence = 0.50f;       // 0.0 to 2.0 (4.2kHz Bite)
    float crispAir = 0.60f;            // 0.0 to 2.0 (12kHz+ Silk Air)

    // 8. Analog Tape Saturation & Stereo Body
    bool tapeEnabled = false;
    float tapeDrive = 0.40f;           // 0.0 to 2.0
    float stereoWidth = 0.35f;         // 0.0 to 1.0 (Haas Stereo Widener)

    // 9. H-Reverb & Stereo Delay
    bool reverbEnabled = false;
    float reverbMix = 0.12f;
    float reverbDecay = 0.50f;
    float delayMix = 0.0f;
    float delayTimeMs = 240.0f;

    // 10. L2 Broadcast Limiter & Master
    bool limiterEnabled = false;
    float masterGainDb = 0.0f;
    float limiterCeilingDb = -0.3f;

    // 11. Multi-Track BGM & Auto-Ducking
    float vocalVolume = 1.0f;
    float bgmVolume = 0.35f;
    bool autoDuckEnabled = true;
    float duckAmount = 0.65f;

    bool masterBypass = false;
};

struct LiveMeters {
    std::atomic<float> inputPeak{0.0f};
    std::atomic<float> outputPeak{0.0f};
    std::atomic<float> gainReductionDb{0.0f};

    void reset() {
        inputPeak.store(0.0f, std::memory_order_relaxed);
        outputPeak.store(0.0f, std::memory_order_relaxed);
        gainReductionDb.store(0.0f, std::memory_order_relaxed);
    }
};

class Biquad64 {
public:
    void setLowPass(double sr, double freq, double q) {
        freq = std::clamp(freq, 20.0, sr * 0.45);
        double w0 = 2.0 * M_PI * freq / sr;
        double alpha = std::sin(w0) / (2.0 * q);
        double cosw0 = std::cos(w0);
        setCoeffs((1.0 - cosw0) * 0.5, 1.0 - cosw0, (1.0 - cosw0) * 0.5, 1.0 + alpha, -2.0 * cosw0, 1.0 - alpha);
    }

    void setHighPass(double sr, double freq, double q) {
        freq = std::clamp(freq, 20.0, sr * 0.45);
        double w0 = 2.0 * M_PI * freq / sr;
        double alpha = std::sin(w0) / (2.0 * q);
        double cosw0 = std::cos(w0);
        setCoeffs((1.0 + cosw0) * 0.5, -(1.0 + cosw0), (1.0 + cosw0) * 0.5, 1.0 + alpha, -2.0 * cosw0, 1.0 - alpha);
    }

    void setPeaking(double sr, double freq, double q, double gainDb) {
        freq = std::clamp(freq, 20.0, sr * 0.45);
        double A = std::pow(10.0, gainDb / 40.0);
        double w0 = 2.0 * M_PI * freq / sr;
        double alpha = std::sin(w0) / (2.0 * q);
        double cosw0 = std::cos(w0);
        setCoeffs(1.0 + alpha * A, -2.0 * cosw0, 1.0 - alpha * A, 1.0 + alpha / A, -2.0 * cosw0, 1.0 - alpha / A);
    }

    void setHighShelf(double sr, double freq, double gainDb) {
        freq = std::clamp(freq, 1000.0, sr * 0.45);
        double A = std::pow(10.0, gainDb / 40.0);
        double w0 = 2.0 * M_PI * freq / sr;
        double alpha = std::sin(w0) * 0.5 * std::sqrt(2.0);
        double cosw0 = std::cos(w0);
        double twoSqrtAAlpha = 2.0 * std::sqrt(A) * alpha;
        setCoeffs(
            A * ((A + 1.0) + (A - 1.0) * cosw0 + twoSqrtAAlpha),
            -2.0 * A * ((A - 1.0) + (A + 1.0) * cosw0),
            A * ((A + 1.0) + (A - 1.0) * cosw0 - twoSqrtAAlpha),
            (A + 1.0) - (A - 1.0) * cosw0 + twoSqrtAAlpha,
            2.0 * ((A - 1.0) - (A + 1.0) * cosw0),
            (A + 1.0) - (A - 1.0) * cosw0 - twoSqrtAAlpha
        );
    }

    void setBandPass(double sr, double freq, double q) {
        freq = std::clamp(freq, 20.0, sr * 0.45);
        double w0 = 2.0 * M_PI * freq / sr;
        double alpha = std::sin(w0) / (2.0 * q);
        double cosw0 = std::cos(w0);
        setCoeffs(alpha, 0.0, -alpha, 1.0 + alpha, -2.0 * cosw0, 1.0 - alpha);
    }

    inline double process(double x) {
        double y = nb0 * x + z1;
        z1 = nb1 * x - na1 * y + z2;
        z2 = nb2 * x - na2 * y;
        return y;
    }

    void reset() { z1 = z2 = 0.0; }

private:
    void setCoeffs(double b0, double b1, double b2, double a0, double a1, double a2) {
        nb0 = b0 / a0; nb1 = b1 / a0; nb2 = b2 / a0;
        na1 = a1 / a0; na2 = a2 / a0;
    }
    double nb0 = 1.0, nb1 = 0.0, nb2 = 0.0, na1 = 0.0, na2 = 0.0;
    double z1 = 0.0, z2 = 0.0;
};

// 4-Band Real-Time Spectral Noise Suppressor
class MultiBandSpectralDenoiser {
public:
    void prepare(double sr) {
        const double freqs[4] = {150.0, 500.0, 2000.0, 6800.0};
        const double qs[4]    = {0.85,  0.85,  0.85,   0.75};
        for (int i = 0; i < 4; ++i) {
            bands[i].setBandPass(sr, freqs[i], qs[i]);
            noiseFloor[i] = 0.003;
            bandEnv[i] = 0.0;
            bandGain[i] = 1.0;
        }
    }

    void reset() {
        for (int i = 0; i < 4; ++i) {
            bands[i].reset();
            noiseFloor[i] = 0.003;
            bandEnv[i] = 0.0;
            bandGain[i] = 1.0;
        }
    }

    inline double process(double x, double thresholdDb, double amount) {
        double threshLin = std::pow(10.0, thresholdDb / 20.0);
        double out = x;
        for (int i = 0; i < 4; ++i) {
            double b = bands[i].process(x);
            double absB = std::abs(b) + 1e-12;
            bandEnv[i] = (absB > bandEnv[i]) ? (bandEnv[i] * 0.92 + absB * 0.08)
                                             : (bandEnv[i] * 0.998 + absB * 0.002);
            if (bandEnv[i] < noiseFloor[i]) {
                noiseFloor[i] = noiseFloor[i] * 0.995 + bandEnv[i] * 0.005;
            } else if (bandEnv[i] < threshLin * 2.0) {
                noiseFloor[i] = noiseFloor[i] * 0.9998 + bandEnv[i] * 0.0002;
            }
            double floorRef = std::max(noiseFloor[i] * 1.8, threshLin);
            double snr = bandEnv[i] / (floorRef + 1e-9);
            double targetG = (snr < 1.0) ? std::max(0.04, 1.0 - (1.0 - snr) * amount) : 1.0;
            bandGain[i] = bandGain[i] * 0.985 + targetG * 0.015;
            out -= b * (1.0 - bandGain[i]) * 0.85;
        }
        return out;
    }

private:
    Biquad64 bands[4];
    double noiseFloor[4] = {0.003, 0.003, 0.003, 0.003};
    double bandEnv[4] = {0.0};
    double bandGain[4] = {1.0, 1.0, 1.0, 1.0};
};

class StudioReverb {
public:
    void prepare(double sr) {
        const int combDelays[4] = {
            static_cast<int>(sr * 0.0317), static_cast<int>(sr * 0.0391),
            static_cast<int>(sr * 0.0443), static_cast<int>(sr * 0.0499)
        };
        const int allpassDelays[2] = {
            static_cast<int>(sr * 0.0061), static_cast<int>(sr * 0.0023)
        };
        for (int i = 0; i < 4; ++i) {
            combBuf[i].assign(std::max(64, combDelays[i]), 0.0);
            combIdx[i] = 0;
            combLp[i] = 0.0;
        }
        for (int i = 0; i < 2; ++i) {
            apBuf[i].assign(std::max(32, allpassDelays[i]), 0.0);
            apIdx[i] = 0;
        }
    }

    void reset() {
        for (int i = 0; i < 4; ++i) { std::fill(combBuf[i].begin(), combBuf[i].end(), 0.0); combLp[i] = 0.0; }
        for (int i = 0; i < 2; ++i) { std::fill(apBuf[i].begin(), apBuf[i].end(), 0.0); }
    }

    inline double process(double input, double decay) {
        double feedback = 0.62 + std::clamp(decay, 0.0, 1.0) * 0.30;
        double sum = 0.0;
        for (int i = 0; i < 4; ++i) {
            double delayed = combBuf[i][combIdx[i]];
            combLp[i] = delayed * 0.70 + combLp[i] * 0.30;
            combBuf[i][combIdx[i]] = input + combLp[i] * feedback;
            combIdx[i] = (combIdx[i] + 1) % combBuf[i].size();
            sum += delayed;
        }
        double out = sum * 0.30;
        for (int i = 0; i < 2; ++i) {
            double bufOut = apBuf[i][apIdx[i]];
            double apIn = out + bufOut * 0.5;
            apBuf[i][apIdx[i]] = apIn;
            apIdx[i] = (apIdx[i] + 1) % apBuf[i].size();
            out = bufOut - apIn * 0.5;
        }
        return out;
    }

private:
    std::vector<double> combBuf[4];
    size_t combIdx[4] = {0};
    double combLp[4] = {0.0};
    std::vector<double> apBuf[2];
    size_t apIdx[2] = {0};
};

class WavesStudioChain {
public:
    void prepare(double sr) {
        sampleRate = sr;
        denoiser.prepare(sr);
        reverb.prepare(sr);
        delayBuffer.assign(static_cast<size_t>(sr * 1.0), 0.0);
        delayWriteIdx = 0;
        haasBuffer.assign(static_cast<size_t>(sr * 0.015), 0.0); // 15ms Haas Stereo Widener
        haasIdx = 0;

        airFilter.setHighPass(sr, 7000.0, 0.707);
        crispAirHpf.setHighPass(sr, 9500.0, 0.8);
        subInputLp.setLowPass(sr, 165.0, 0.707);
        subOutputLp.setLowPass(sr, 95.0, 0.9);
        subOutputHp.setHighPass(sr, 42.0, 0.707);
        resetState();
    }

    void resetState() {
        hpf.reset();
        denoiser.reset();
        for (auto& band : eqBands) band.reset();
        sibilanceBand.reset();
        airFilter.reset();
        airShelf.reset();
        warmthLowBand.reset();
        deepChestEq.reset();
        subInputLp.reset();
        subOutputLp.reset();
        subOutputHp.reset();
        crispPresenceEq.reset();
        crispAirHpf.reset();
        crispAirShelf.reset();
        reverb.reset();
        std::fill(delayBuffer.begin(), delayBuffer.end(), 0.0);
        std::fill(haasBuffer.begin(), haasBuffer.end(), 0.0);
        gateEnv = 0.0; gateGainSmooth = 1.0;
        compEnvDb = 0.0; deEssEnv = 0.0; limiterEnv = 1.0; duckEnv = 0.0;
        subPhaseSign = 1.0; prevLowSample = 0.0;
    }

    void updateParameters(const StudioDspParams& p) {
        params = p;
        hpf.setHighPass(sampleRate, p.hpfFreqHz, 0.707);
        const double freqs[8] = {60.0, 120.0, 280.0, 600.0, 1500.0, 3500.0, 7000.0, 12000.0};
        const double qs[8]    = {1.0,  1.1,   1.8,   1.5,   1.2,    1.4,    1.5,    0.8};
        for (int i = 0; i < 7; ++i) eqBands[i].setPeaking(sampleRate, freqs[i], qs[i], p.eqGainDb[i]);
        eqBands[7].setHighShelf(sampleRate, freqs[7], p.eqGainDb[7]);

        sibilanceBand.setBandPass(sampleRate, p.deEsserFreqHz, 2.4);
        airShelf.setHighShelf(sampleRate, 8000.0, p.airAmount * 9.0);
        warmthLowBand.setPeaking(sampleRate, 170.0, 0.9, p.tubeWarmth * 4.5);

        deepChestEq.setPeaking(sampleRate, 95.0, 1.0, p.deepChestDb);
        crispPresenceEq.setPeaking(sampleRate, 4200.0, 1.3, p.crispPresence * 7.5);
        crispAirShelf.setHighShelf(sampleRate, 11500.0, p.crispAir * 8.5);

        compAttackCoeff  = std::exp(-1.0 / (std::max(1.0f, p.compAttackMs) * 0.001 * sampleRate));
        compReleaseCoeff = std::exp(-1.0 / (std::max(10.0f, p.compReleaseMs) * 0.001 * sampleRate));
    }

    inline float processVocalSample(float inSample, LiveMeters* meters = nullptr) {
        double x = static_cast<double>(inSample);
        if (meters) {
            float curIn = meters->inputPeak.load(std::memory_order_relaxed);
            meters->inputPeak.store(std::max(static_cast<float>(std::abs(x)), curIn * 0.9992f), std::memory_order_relaxed);
        }
        if (params.masterBypass) {
            if (meters) {
                meters->gainReductionDb.store(0.0f, std::memory_order_relaxed);
                float curOut = meters->outputPeak.load(std::memory_order_relaxed);
                meters->outputPeak.store(std::max(static_cast<float>(std::abs(x * params.vocalVolume)), curOut * 0.9992f), std::memory_order_relaxed);
            }
            return inSample * params.vocalVolume;
        }

        // 1. Sub-Rumble HPF + Multi-Band Spectral Denoiser + Smooth Gate
        x = hpf.process(x);
        if (params.noiseGateEnabled) {
            x = denoiser.process(x, params.noiseThresholdDb, params.noiseReductionAmt);
            double absX = std::abs(x) + 1e-12;
            gateEnv = (absX > gateEnv) ? (gateEnv * 0.95 + absX * 0.05) : (gateEnv * 0.9992 + absX * 0.0008);
            double envDb = 20.0 * std::log10(gateEnv);
            double targetGain = 1.0;
            if (envDb < params.noiseThresholdDb) {
                double diff = params.noiseThresholdDb - envDb;
                targetGain = std::max(0.005, 1.0 - std::min(1.0, diff / 14.0) * params.noiseReductionAmt);
            }
            gateGainSmooth = gateGainSmooth * 0.992 + targetGain * 0.008;
            x *= gateGainSmooth;
        }

        // 2. 8-Band Precision Parametric EQ
        if (params.eqEnabled) {
            for (int i = 0; i < 8; ++i) x = eqBands[i].process(x);
        }

        // 3. Deep Voice & Sub-Bass Resonator (Bigg Boss / Film Trailer Depth)
        if (params.deepVoiceEnabled) {
            x = deepChestEq.process(x);
            if (params.deepSubAmount > 0.01f) {
                double low = subInputLp.process(x);
                // Zero-crossing octave divider for natural sub-harmonic chest bass
                if (prevLowSample <= 0.0 && low > 0.0) {
                    subPhaseSign = -subPhaseSign;
                }
                prevLowSample = low;
                double subRaw = std::abs(low) * subPhaseSign;
                double subSmooth = subOutputHp.process(subOutputLp.process(subRaw));
                x += subSmooth * (params.deepSubAmount * 0.85);
            }
        }

        // 4. Split-Band De-Esser (Sibilance Control)
        if (params.deEsserEnabled && params.deEsserAmount > 0.01f) {
            double sib = sibilanceBand.process(x);
            double absSib = std::abs(sib);
            deEssEnv = (absSib > deEssEnv) ? (deEssEnv * 0.90 + absSib * 0.10) : (deEssEnv * 0.996 + absSib * 0.004);
            if (deEssEnv > 0.015) {
                double reduction = std::min(0.92, (deEssEnv - 0.015) * 14.0 * params.deEsserAmount);
                x -= sib * reduction;
            }
        }

        // 5. CLA-76 / RVox Dual Compressor
        if (params.compEnabled) {
            double inDb = 20.0 * std::log10(std::abs(x) + 1e-12);
            double overDb = inDb - params.compThresholdDb;
            double targetGrDb = (overDb > 0.0) ? (-overDb * (1.0 - 1.0 / std::max(1.0, static_cast<double>(params.compRatio)))) : 0.0;
            compEnvDb = (targetGrDb < compEnvDb)
                ? (compAttackCoeff * compEnvDb + (1.0 - compAttackCoeff) * targetGrDb)
                : (compReleaseCoeff * compEnvDb + (1.0 - compReleaseCoeff) * targetGrDb);
            x *= std::pow(10.0, (compEnvDb + params.compMakeupDb) / 20.0);
            if (meters) meters->gainReductionDb.store(static_cast<float>(compEnvDb), std::memory_order_relaxed);
        } else if (meters) {
            meters->gainReductionDb.store(0.0f, std::memory_order_relaxed);
        }

        // 6. Bigg Boss Ultra-Crisp Air & Presence Exciter
        if (params.crispAirEnabled) {
            x = crispPresenceEq.process(x);
            if (params.crispAir > 0.01f) {
                double ultraHighs = crispAirHpf.process(x);
                double crispHarmonics = std::tanh(ultraHighs * (1.0 + params.crispAir * 4.0));
                x += crispHarmonics * (params.crispAir * 0.42);
                x = crispAirShelf.process(x);
            }
        }

        // 7. Aphex Fresh Air & Analog Tube Warmth
        if (params.exciterEnabled) {
            if (params.tubeWarmth > 0.01f) {
                double drive = 1.0 + params.tubeWarmth * 3.0;
                double warm = std::tanh(x * drive) / std::tanh(drive);
                x = warmthLowBand.process(x * (1.0 - params.tubeWarmth * 0.5) + warm * (params.tubeWarmth * 0.5));
            }
            if (params.airAmount > 0.01f) {
                double highs = airFilter.process(x);
                x += std::tanh(highs * (1.0 + params.airAmount * 4.0)) * (params.airAmount * 0.40);
                x = airShelf.process(x);
            }
        }

        // 8. Analog Tape & Console Saturation
        if (params.tapeEnabled && params.tapeDrive > 0.01f) {
            double drive = 1.0 + params.tapeDrive * 3.5;
            // Asymmetric tape curve for even + odd film harmonics
            double sat = std::tanh((x + 0.04 * x * x) * drive) / std::tanh(drive);
            x = x * 0.35 + sat * 0.65;
        }

        // 9. H-Reverb & Stereo Delay
        if (params.reverbEnabled) {
            if (params.delayMix > 0.005f && !delayBuffer.empty()) {
                size_t dSamp = std::clamp(static_cast<size_t>(params.delayTimeMs * 0.001 * sampleRate), static_cast<size_t>(64), delayBuffer.size() - 1);
                size_t rIdx = (delayWriteIdx + delayBuffer.size() - dSamp) % delayBuffer.size();
                double delayed = delayBuffer[rIdx];
                delayBuffer[delayWriteIdx] = x + delayed * 0.36;
                delayWriteIdx = (delayWriteIdx + 1) % delayBuffer.size();
                x += delayed * (params.delayMix * 1.15);
            }
            if (params.reverbMix > 0.005f) {
                double wet = reverb.process(x, params.reverbDecay);
                x = x * (1.0 - params.reverbMix * 0.35) + wet * (params.reverbMix * 1.35);
            }
        }

        // 10. L2 Broadcast Brickwall Limiter
        x *= std::pow(10.0, params.masterGainDb / 20.0) * params.vocalVolume;
        if (params.limiterEnabled) {
            double ceiling = std::pow(10.0, params.limiterCeilingDb / 20.0);
            double absX = std::abs(x);
            double desiredGain = (absX > ceiling) ? (ceiling / absX) : 1.0;
            limiterEnv = (desiredGain < limiterEnv) ? desiredGain : (limiterEnv * 0.999 + desiredGain * 0.001);
            x *= limiterEnv;
            if (std::abs(x) > ceiling) x = std::tanh(x / ceiling) * ceiling;
        }

        if (meters) {
            float curOut = meters->outputPeak.load(std::memory_order_relaxed);
            meters->outputPeak.store(std::max(static_cast<float>(std::abs(x)), curOut * 0.9992f), std::memory_order_relaxed);
        }
        return static_cast<float>(x);
    }

    // Haas Stereo Widener for Right Channel (Makes Mono Mobile Mic sound Huge & Cinematic)
    inline float getRightChannel(float monoProcessed) {
        if (!params.tapeEnabled || params.masterBypass || params.stereoWidth < 0.01f || haasBuffer.empty()) {
            return monoProcessed;
        }
        double delayed = haasBuffer[haasIdx];
        haasBuffer[haasIdx] = static_cast<double>(monoProcessed);
        haasIdx = (haasIdx + 1) % haasBuffer.size();
        double w = std::clamp(static_cast<double>(params.stereoWidth), 0.0, 1.0) * 0.55;
        return static_cast<float>(monoProcessed * (1.0 - w) + delayed * w);
    }

    inline float mixWithBgm(float processedVocal, float bgmSample) {
        double absVoc = std::abs(processedVocal);
        duckEnv = (absVoc > duckEnv) ? (duckEnv * 0.96 + absVoc * 0.04) : (duckEnv * 0.9995 + absVoc * 0.0005);
        double duckGain = 1.0;
        if (params.autoDuckEnabled && duckEnv > 0.015) {
            duckGain = std::max(0.10, 1.0 - std::min(1.0, (duckEnv - 0.015) * 14.0) * params.duckAmount);
        }
        return static_cast<float>(std::clamp(static_cast<double>(processedVocal) + static_cast<double>(bgmSample) * params.bgmVolume * duckGain, -0.98, 0.98));
    }

private:
    double sampleRate = 48000.0;
    StudioDspParams params;
    Biquad64 hpf;
    MultiBandSpectralDenoiser denoiser;
    std::array<Biquad64, 8> eqBands;
    Biquad64 sibilanceBand, airFilter, airShelf, warmthLowBand;
    Biquad64 deepChestEq, subInputLp, subOutputLp, subOutputHp;
    Biquad64 crispPresenceEq, crispAirHpf, crispAirShelf;
    StudioReverb reverb;
    std::vector<double> delayBuffer, haasBuffer;
    size_t delayWriteIdx = 0, haasIdx = 0;
    double gateEnv = 0.0, gateGainSmooth = 1.0, compEnvDb = 0.0, compAttackCoeff = 0.99, compReleaseCoeff = 0.999, deEssEnv = 0.0, limiterEnv = 1.0, duckEnv = 0.0;
    double subPhaseSign = 1.0, prevLowSample = 0.0;
};
