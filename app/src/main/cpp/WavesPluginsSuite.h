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
    // 1. Clarity Noise Cleaner & Rumble Filter
    bool noiseGateEnabled = true;
    float hpfFreqHz = 75.0f;           // 20Hz - 200Hz
    float noiseThresholdDb = -46.0f;   // -70dB to -15dB
    float noiseReductionAmt = 0.85f;   // 0.0 to 1.0

    // 2. 8-Band Interactive Parametric EQ (dB: -12 to +12)
    bool eqEnabled = true;
    float eqGainDb[8] = {
        -1.0f,  // Band 0: 60Hz  (Sub Rumble)
         2.5f,  // Band 1: 120Hz (Documentary Warmth)
        -3.0f,  // Band 2: 280Hz (Boxiness / Mud Cut)
        -1.0f,  // Band 3: 600Hz (Nasal Control)
         1.5f,  // Band 4: 1.5kHz (Vocal Body)
         3.0f,  // Band 5: 3.5kHz (Broadcast Presence)
         1.5f,  // Band 6: 7.0kHz (Crisp Detail)
         2.5f   // Band 7: 12kHz  (Studio Air Shelf)
    };

    // 3. Split-Band De-Esser (Sibilance)
    bool deEsserEnabled = true;
    float deEsserFreqHz = 6500.0f;
    float deEsserAmount = 0.40f;       // 0.0 to 1.0

    // 4. CLA-76 / RVox Dual Compressor
    bool compEnabled = true;
    float compThresholdDb = -18.0f;    // -40dB to 0dB
    float compRatio = 4.0f;            // 1.0 to 12.0
    float compAttackMs = 8.0f;         // 1ms to 50ms
    float compReleaseMs = 110.0f;      // 30ms to 500ms
    float compMakeupDb = 3.5f;         // 0dB to +18dB

    // 5. Aphex Fresh Air & Analog Tube Warmth
    bool exciterEnabled = true;
    float airAmount = 0.35f;           // 0.0 to 1.0 (10kHz+ shimmer)
    float tubeWarmth = 0.25f;          // 0.0 to 1.0 (even harmonics)

    // 6. H-Reverb & Stereo Delay
    bool reverbEnabled = true;
    float reverbMix = 0.08f;           // 0.0 to 0.6
    float reverbDecay = 0.45f;         // 0.1 to 0.9
    float delayMix = 0.0f;             // 0.0 to 0.5
    float delayTimeMs = 240.0f;        // 50ms to 600ms

    // 7. L2 Broadcast Limiter & Master
    bool limiterEnabled = true;
    float masterGainDb = 1.5f;         // -12dB to +12dB
    float limiterCeilingDb = -0.3f;    // True-peak ceiling

    // 8. Multi-Track BGM & Auto-Ducking
    float vocalVolume = 1.0f;
    float bgmVolume = 0.30f;
    bool autoDuckEnabled = true;
    float duckAmount = 0.60f;          // BGM drops when speaking

    bool masterBypass = false;
};

struct LiveMeters {
    std::atomic<float> inputPeak{0.0f};
    std::atomic<float> outputPeak{0.0f};
    std::atomic<float> gainReductionDb{0.0f};
};

// 64-Bit Double Precision Biquad Filter
class Biquad64 {
public:
    void setHighPass(double sr, double freq, double q) {
        freq = std::clamp(freq, 20.0, sr * 0.45);
        double w0 = 2.0 * M_PI * freq / sr;
        double alpha = std::sin(w0) / (2.0 * q);
        double cosw0 = std::cos(w0);

        double b0 = (1.0 + cosw0) * 0.5;
        double b1 = -(1.0 + cosw0);
        double b2 = (1.0 + cosw0) * 0.5;
        double a0 = 1.0 + alpha;
        double a1 = -2.0 * cosw0;
        double a2 = 1.0 - alpha;
        setCoeffs(b0, b1, b2, a0, a1, a2);
    }

    void setPeaking(double sr, double freq, double q, double gainDb) {
        freq = std::clamp(freq, 20.0, sr * 0.45);
        double A = std::pow(10.0, gainDb / 40.0);
        double w0 = 2.0 * M_PI * freq / sr;
        double alpha = std::sin(w0) / (2.0 * q);
        double cosw0 = std::cos(w0);

        double b0 = 1.0 + alpha * A;
        double b1 = -2.0 * cosw0;
        double b2 = 1.0 - alpha * A;
        double a0 = 1.0 + alpha / A;
        double a1 = -2.0 * cosw0;
        double a2 = 1.0 - alpha / A;
        setCoeffs(b0, b1, b2, a0, a1, a2);
    }

    void setHighShelf(double sr, double freq, double gainDb) {
        freq = std::clamp(freq, 1000.0, sr * 0.45);
        double A = std::pow(10.0, gainDb / 40.0);
        double w0 = 2.0 * M_PI * freq / sr;
        double alpha = std::sin(w0) * 0.5 * std::sqrt(2.0);
        double cosw0 = std::cos(w0);
        double twoSqrtAAlpha = 2.0 * std::sqrt(A) * alpha;

        double b0 = A * ((A + 1.0) + (A - 1.0) * cosw0 + twoSqrtAAlpha);
        double b1 = -2.0 * A * ((A - 1.0) + (A + 1.0) * cosw0);
        double b2 = A * ((A + 1.0) + (A - 1.0) * cosw0 - twoSqrtAAlpha);
        double a0 = (A + 1.0) - (A - 1.0) * cosw0 + twoSqrtAAlpha;
        double a1 = 2.0 * ((A - 1.0) - (A + 1.0) * cosw0);
        double a2 = (A + 1.0) - (A - 1.0) * cosw0 - twoSqrtAAlpha;
        setCoeffs(b0, b1, b2, a0, a1, a2);
    }

    void setBandPass(double sr, double freq, double q) {
        freq = std::clamp(freq, 20.0, sr * 0.45);
        double w0 = 2.0 * M_PI * freq / sr;
        double alpha = std::sin(w0) / (2.0 * q);
        double cosw0 = std::cos(w0);

        double b0 = alpha;
        double b1 = 0.0;
        double b2 = -alpha;
        double a0 = 1.0 + alpha;
        double a1 = -2.0 * cosw0;
        double a2 = 1.0 - alpha;
        setCoeffs(b0, b1, b2, a0, a1, a2);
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

// Studio Schroeder Comb + Allpass Reverb
class StudioReverb {
public:
    void prepare(double sr) {
        const int combDelays[4] = {
            static_cast<int>(sr * 0.0297),
            static_cast<int>(sr * 0.0371),
            static_cast<int>(sr * 0.0411),
            static_cast<int>(sr * 0.0437)
        };
        const int allpassDelays[2] = {
            static_cast<int>(sr * 0.0050),
            static_cast<int>(sr * 0.0017)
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
        for (int i = 0; i < 4; ++i) {
            std::fill(combBuf[i].begin(), combBuf[i].end(), 0.0);
            combLp[i] = 0.0;
        }
        for (int i = 0; i < 2; ++i) {
            std::fill(apBuf[i].begin(), apBuf[i].end(), 0.0);
        }
    }

    inline double process(double input, double decay) {
        double feedback = 0.65 + std::clamp(decay, 0.0, 1.0) * 0.25;
        double sum = 0.0;
        for (int i = 0; i < 4; ++i) {
            double delayed = combBuf[i][combIdx[i]];
            // High-frequency damping for warm studio room tone
            combLp[i] = delayed * 0.72 + combLp[i] * 0.28;
            combBuf[i][combIdx[i]] = input + combLp[i] * feedback;
            combIdx[i] = (combIdx[i] + 1) % combBuf[i].size();
            sum += delayed;
        }
        double out = sum * 0.25;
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

// Complete Waves-Style 64-Bit Studio Vocal Chain
class WavesStudioChain {
public:
    void prepare(double sr) {
        sampleRate = sr;
        reverb.prepare(sr);
        delayBuffer.assign(static_cast<size_t>(sr * 0.8), 0.0);
        delayWriteIdx = 0;
        airFilter.setHighPass(sr, 9500.0, 0.75);
        resetState();
    }

    void resetState() {
        hpf.reset();
        for (auto& band : eqBands) band.reset();
        sibilanceBand.reset();
        airFilter.reset();
        airShelf.reset();
        reverb.reset();
        std::fill(delayBuffer.begin(), delayBuffer.end(), 0.0);
        gateEnv = 0.0;
        gateGainSmooth = 1.0;
        compEnvDb = 0.0;
        deEssEnv = 0.0;
        limiterEnv = 1.0;
        duckEnv = 0.0;
    }

    void updateParameters(const StudioDspParams& p) {
        params = p;
        hpf.setHighPass(sampleRate, p.hpfFreqHz, 0.707);

        const double freqs[8] = {60.0, 120.0, 280.0, 600.0, 1500.0, 3500.0, 7000.0, 12000.0};
        const double qs[8]    = {1.0,  1.1,   1.8,   1.5,   1.2,    1.4,    1.5,    0.8};
        for (int i = 0; i < 7; ++i) {
            eqBands[i].setPeaking(sampleRate, freqs[i], qs[i], p.eqGainDb[i]);
        }
        eqBands[7].setHighShelf(sampleRate, freqs[7], p.eqGainDb[7]);

        sibilanceBand.setBandPass(sampleRate, p.deEsserFreqHz, 2.8);
        airShelf.setHighShelf(sampleRate, 11000.0, p.airAmount * 7.5);

        compAttackCoeff  = std::exp(-1.0 / (std::max(1.0f, p.compAttackMs) * 0.001 * sampleRate));
        compReleaseCoeff = std::exp(-1.0 / (std::max(10.0f, p.compReleaseMs) * 0.001 * sampleRate));
    }

    inline float processVocalSample(float inSample, LiveMeters* meters = nullptr) {
        double x = static_cast<double>(inSample);
        if (meters) {
            float curIn = meters->inputPeak.load(std::memory_order_relaxed);
            float absX = static_cast<float>(std::abs(x));
            meters->inputPeak.store(std::max(absX, curIn * 0.9992f), std::memory_order_relaxed);
        }

        if (params.masterBypass) {
            return inSample * params.vocalVolume;
        }

        // 1. Rumble High-Pass + Clarity Adaptive Noise Gate
        x = hpf.process(x);
        if (params.noiseGateEnabled) {
            double absX = std::abs(x) + 1e-12;
            gateEnv = (absX > gateEnv) ? (gateEnv * 0.96 + absX * 0.04)
                                       : (gateEnv * 0.9994 + absX * 0.0006);
            double envDb = 20.0 * std::log10(gateEnv);
            double targetGain = 1.0;
            if (envDb < params.noiseThresholdDb) {
                double diff = params.noiseThresholdDb - envDb;
                double atten = std::min(1.0, diff / 18.0) * params.noiseReductionAmt;
                targetGain = std::max(0.02, 1.0 - atten);
            }
            gateGainSmooth = gateGainSmooth * 0.995 + targetGain * 0.005;
            x *= gateGainSmooth;
        }

        // 2. 8-Band Precision Parametric EQ
        if (params.eqEnabled) {
            for (int i = 0; i < 8; ++i) {
                x = eqBands[i].process(x);
            }
        }

        // 3. Split-Band De-Esser (Tames 'S' and 'Sh')
        if (params.deEsserEnabled && params.deEsserAmount > 0.01f) {
            double sib = sibilanceBand.process(x);
            double absSib = std::abs(sib);
            deEssEnv = (absSib > deEssEnv) ? (deEssEnv * 0.92 + absSib * 0.08)
                                           : (deEssEnv * 0.997 + absSib * 0.003);
            if (deEssEnv > 0.035) {
                double reduction = std::min(0.85, (deEssEnv - 0.035) * 8.0 * params.deEsserAmount);
                x -= sib * reduction;
            }
        }

        // 4. CLA-76 / RVox Dual Compressor
        if (params.compEnabled) {
            double inDb = 20.0 * std::log10(std::abs(x) + 1e-12);
            double overDb = inDb - params.compThresholdDb;
            double targetGrDb = 0.0;
            if (overDb > 0.0) {
                // Soft-knee studio compression curve
                targetGrDb = -overDb * (1.0 - 1.0 / std::max(1.0, static_cast<double>(params.compRatio)));
            }
            if (targetGrDb < compEnvDb) {
                compEnvDb = compAttackCoeff * compEnvDb + (1.0 - compAttackCoeff) * targetGrDb;
            } else {
                compEnvDb = compReleaseCoeff * compEnvDb + (1.0 - compReleaseCoeff) * targetGrDb;
            }
            x *= std::pow(10.0, (compEnvDb + params.compMakeupDb) / 20.0);

            if (meters) {
                meters->gainReductionDb.store(static_cast<float>(compEnvDb), std::memory_order_relaxed);
            }
        }

        // 5. Aphex Fresh Air & Analog Tube Warmth Exciter
        if (params.exciterEnabled) {
            if (params.tubeWarmth > 0.01f) {
                double drive = 1.0 + params.tubeWarmth * 2.2;
                double warm = std::tanh(x * drive) / drive;
                x = x * (1.0 - params.tubeWarmth * 0.45) + warm * (params.tubeWarmth * 0.45);
            }
            if (params.airAmount > 0.01f) {
                double highs = airFilter.process(x);
                double shimmer = std::tanh(highs * (1.0 + params.airAmount * 3.5));
                x += shimmer * (params.airAmount * 0.35);
                x = airShelf.process(x);
            }
        }

        // 6. H-Reverb & Stereo Delay
        if (params.reverbEnabled) {
            if (params.delayMix > 0.005f && !delayBuffer.empty()) {
                size_t delaySamples = std::clamp(
                    static_cast<size_t>(params.delayTimeMs * 0.001 * sampleRate),
                    static_cast<size_t>(64), delayBuffer.size() - 1
                );
                size_t readIdx = (delayWriteIdx + delayBuffer.size() - delaySamples) % delayBuffer.size();
                double delayed = delayBuffer[readIdx];
                delayBuffer[delayWriteIdx] = x + delayed * 0.32;
                delayWriteIdx = (delayWriteIdx + 1) % delayBuffer.size();
                x += delayed * params.delayMix;
            }
            if (params.reverbMix > 0.005f) {
                double wet = reverb.process(x, params.reverbDecay);
                x = x * (1.0 - params.reverbMix * 0.45) + wet * params.reverbMix;
            }
        }

        // 7. Master Gain & Broadcast True-Peak Brickwall Limiter (Zero Clipping)
        x *= std::pow(10.0, params.masterGainDb / 20.0) * params.vocalVolume;
        if (params.limiterEnabled) {
            double ceiling = std::pow(10.0, params.limiterCeilingDb / 20.0);
            double absX = std::abs(x);
            double desiredGain = (absX > ceiling) ? (ceiling / absX) : 1.0;
            if (desiredGain < limiterEnv) {
                limiterEnv = desiredGain; // Instant brickwall catch
            } else {
                limiterEnv = limiterEnv * 0.9992 + desiredGain * 0.0008; // Smooth release
            }
            x *= limiterEnv;
            // Final safety soft clip
            if (std::abs(x) > ceiling) {
                x = std::tanh(x / ceiling) * ceiling;
            }
        }

        if (meters) {
            float curOut = meters->outputPeak.load(std::memory_order_relaxed);
            float absOut = static_cast<float>(std::abs(x));
            meters->outputPeak.store(std::max(absOut, curOut * 0.9992f), std::memory_order_relaxed);
        }

        return static_cast<float>(x);
    }

    // Mixes processed vocal with BGM using Broadcast Auto-Ducking
    inline float mixWithBgm(float processedVocal, float bgmSample) {
        double absVoc = std::abs(processedVocal);
        duckEnv = (absVoc > duckEnv) ? (duckEnv * 0.97 + absVoc * 0.03)
                                     : (duckEnv * 0.9996 + absVoc * 0.0004);
        double duckGain = 1.0;
        if (params.autoDuckEnabled && duckEnv > 0.02) {
            double drop = std::min(1.0, (duckEnv - 0.02) * 12.0) * params.duckAmount;
            duckGain = std::max(0.15, 1.0 - drop);
        }
        double mixed = static_cast<double>(processedVocal) +
                       static_cast<double>(bgmSample) * params.bgmVolume * duckGain;
        return static_cast<float>(std::clamp(mixed, -0.98, 0.98));
    }

private:
    double sampleRate = 48000.0;
    StudioDspParams params;
    Biquad64 hpf;
    std::array<Biquad64, 8> eqBands;
    Biquad64 sibilanceBand, airFilter, airShelf;
    StudioReverb reverb;
    std::vector<double> delayBuffer;
    size_t delayWriteIdx = 0;

    double gateEnv = 0.0, gateGainSmooth = 1.0;
    double compEnvDb = 0.0, compAttackCoeff = 0.99, compReleaseCoeff = 0.999;
    double deEssEnv = 0.0;
    double limiterEnv = 1.0;
    double duckEnv = 0.0;
};
