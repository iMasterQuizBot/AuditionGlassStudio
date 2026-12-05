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
    static constexpr int MAX_EXTRA_SLOTS = 16;

    // 1. Original Clarity Noise Cleaner
    bool noiseGateEnabled = false;
    float hpfFreqHz = 80.0f;
    float noiseThresholdDb = -42.0f;
    float noiseReductionAmt = 0.75f;

    // 2. Original 8-Band Parametric EQ
    bool eqEnabled = false;
    float eqGainDb[8] = {0.0f};

    // 3. Original De-Esser
    bool deEsserEnabled = false;
    float deEsserFreqHz = 6500.0f;
    float deEsserAmount = 0.45f;

    // 4. Original CLA-76 / RVox Compressor
    bool compEnabled = false;
    float compThresholdDb = -18.0f;
    float compRatio = 4.0f;
    float compAttackMs = 6.0f;
    float compReleaseMs = 100.0f;
    float compMakeupDb = 3.0f;

    // 5. Original Aphex Fresh Air & Warmth
    bool exciterEnabled = false;
    float airAmount = 0.45f;
    float tubeWarmth = 0.35f;

    // 6. Original Deep Voice & Sub-Bass
    bool deepVoiceEnabled = false;
    float deepSubAmount = 0.50f;
    float deepChestDb = 6.0f;

    // 7. Original Bigg Boss Crisp Air
    bool crispAirEnabled = false;
    float crispPresence = 0.50f;
    float crispAir = 0.60f;

    // 8. Original Analog Tape & Stereo Body
    bool tapeEnabled = false;
    float tapeDrive = 0.40f;
    float stereoWidth = 0.35f;

    // 9. Original H-Reverb & Delay
    bool reverbEnabled = false;
    float reverbMix = 0.12f;
    float reverbDecay = 0.50f;
    float delayMix = 0.0f;
    float delayTimeMs = 240.0f;

    // 10. Original L2 Limiter
    bool limiterEnabled = false;
    float masterGainDb = 0.0f;
    float limiterCeilingDb = -0.3f;

    // 11-15. Original Restoration & Leveler
    bool deBreathEnabled = false;
    float deBreathAmount = 0.65f;
    float deBreathSensitivity = 0.50f;

    bool dePlosiveEnabled = false;
    float dePlosiveAmount = 0.70f;

    bool deReverbEnabled = false;
    float deReverbAmount = 0.55f;

    bool deClickEnabled = false;
    float deClickAmount = 0.60f;

    bool speechLevelerEnabled = false;
    float speechLevelerTargetDb = -14.0f;
    float speechLevelerStrength = 0.65f;

    // NEW: Dedicated Standalone Ultra-Clean Spectral Noise Reducer
    bool ultraDenoiseEnabled = false;
    float ultraDenoiseStrength = 0.85f;
    float ultraDenoiseFloorDb = -44.0f;
    float ultraDenoiseVoicePreserve = 0.75f;
    float ultraDenoiseHumHiss = 0.70f;

    // NEW: 10-Band & 20-Band Graphic Equalizer Strips
    bool eq10Enabled = false;
    float eq10GainDb[10] = {0.0f};

    bool eq20Enabled = false;
    float eq20GainDb[20] = {0.0f};

    // NEW: Dynamic Waves & Adobe Pro Plugin Slots (up to 16 active at once)
    int extraSlotCount = 0;
    int extraSlotBehavior[MAX_EXTRA_SLOTS] = {0};
    float extraSlotP1[MAX_EXTRA_SLOTS] = {0.5f};
    float extraSlotP2[MAX_EXTRA_SLOTS] = {0.5f};
    float extraSlotP3[MAX_EXTRA_SLOTS] = {0.5f};

    // Mixer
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
        double w0 = 2.0 * M_PI * freq / sr, a = std::sin(w0) / (2.0 * q), c = std::cos(w0);
        setCoeffs((1.0 - c) * 0.5, 1.0 - c, (1.0 - c) * 0.5, 1.0 + a, -2.0 * c, 1.0 - a);
    }
    void setHighPass(double sr, double freq, double q) {
        freq = std::clamp(freq, 20.0, sr * 0.45);
        double w0 = 2.0 * M_PI * freq / sr, a = std::sin(w0) / (2.0 * q), c = std::cos(w0);
        setCoeffs((1.0 + c) * 0.5, -(1.0 + c), (1.0 + c) * 0.5, 1.0 + a, -2.0 * c, 1.0 - a);
    }
    void setNotch(double sr, double freq, double q) {
        freq = std::clamp(freq, 20.0, sr * 0.45);
        double w0 = 2.0 * M_PI * freq / sr, a = std::sin(w0) / (2.0 * q), c = std::cos(w0);
        setCoeffs(1.0, -2.0 * c, 1.0, 1.0 + a, -2.0 * c, 1.0 - a);
    }
    void setPeaking(double sr, double freq, double q, double gainDb) {
        freq = std::clamp(freq, 20.0, sr * 0.45);
        double A = std::pow(10.0, gainDb / 40.0);
        double w0 = 2.0 * M_PI * freq / sr, a = std::sin(w0) / (2.0 * q), c = std::cos(w0);
        setCoeffs(1.0 + a * A, -2.0 * c, 1.0 - a * A, 1.0 + a / A, -2.0 * c, 1.0 - a / A);
    }
    void setHighShelf(double sr, double freq, double gainDb) {
        freq = std::clamp(freq, 1000.0, sr * 0.45);
        double A = std::pow(10.0, gainDb / 40.0);
        double w0 = 2.0 * M_PI * freq / sr, a = std::sin(w0) * 0.5 * std::sqrt(2.0), c = std::cos(w0);
        double t = 2.0 * std::sqrt(A) * a;
        setCoeffs(A * ((A + 1) + (A - 1) * c + t), -2 * A * ((A - 1) + (A + 1) * c), A * ((A + 1) + (A - 1) * c - t),
                  (A + 1) - (A - 1) * c + t, 2 * ((A - 1) - (A + 1) * c), (A + 1) - (A - 1) * c - t);
    }
    void setBandPass(double sr, double freq, double q) {
        freq = std::clamp(freq, 20.0, sr * 0.45);
        double w0 = 2.0 * M_PI * freq / sr, a = std::sin(w0) / (2.0 * q), c = std::cos(w0);
        setCoeffs(a, 0.0, -a, 1.0 + a, -2.0 * c, 1.0 - a);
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
        nb0 = b0 / a0; nb1 = b1 / a0; nb2 = b2 / a0; na1 = a1 / a0; na2 = a2 / a0;
    }
    double nb0 = 1.0, nb1 = 0.0, nb2 = 0.0, na1 = 0.0, na2 = 0.0, z1 = 0.0, z2 = 0.0;
};

// Dedicated 8-Band Wiener Spectral Noise Reducer + 50/60Hz Hum Notch + Hiss Suppressor
class UltraSpectralDenoiser {
public:
    void prepare(double sr) {
        const double freqs[8] = {90.0, 210.0, 450.0, 950.0, 2000.0, 4000.0, 7500.0, 12500.0};
        for (int i = 0; i < 8; ++i) {
            bands[i].setBandPass(sr, freqs[i], 1.15);
            noiseFloor[i] = 0.002;
            bandEnv[i] = 0.0;
            bandGain[i] = 1.0;
        }
        hum50.setNotch(sr, 50.0, 14.0);
        hum60.setNotch(sr, 60.0, 14.0);
        hum100.setNotch(sr, 100.0, 14.0);
        hissLp.setLowPass(sr, 10500.0, 0.707);
        voiceDetectBp.setBandPass(sr, 650.0, 0.8);
        voiceEnv = 0.0;
    }

    void reset() {
        for (int i = 0; i < 8; ++i) {
            bands[i].reset(); noiseFloor[i] = 0.002; bandEnv[i] = 0.0; bandGain[i] = 1.0;
        }
        hum50.reset(); hum60.reset(); hum100.reset(); hissLp.reset(); voiceDetectBp.reset();
        voiceEnv = 0.0;
    }

    inline double process(double x, double strength, double floorDb, double voicePreserve, double humHiss) {
        if (humHiss > 0.05) {
            double deHummed = hum100.process(hum60.process(hum50.process(x)));
            x = x * (1.0 - humHiss * 0.85) + deHummed * (humHiss * 0.85);
        }

        double vSig = std::abs(voiceDetectBp.process(x));
        voiceEnv = (vSig > voiceEnv) ? (voiceEnv * 0.94 + vSig * 0.06) : (voiceEnv * 0.998 + vSig * 0.002);
        double floorLin = std::pow(10.0, floorDb / 20.0);
        bool isSpeaking = voiceEnv > floorLin * 1.4;

        double out = x;
        for (int i = 0; i < 8; ++i) {
            double b = bands[i].process(x);
            double absB = std::abs(b) + 1e-12;
            bandEnv[i] = (absB > bandEnv[i]) ? (bandEnv[i] * 0.90 + absB * 0.10)
                                             : (bandEnv[i] * 0.997 + absB * 0.003);
            if (!isSpeaking && bandEnv[i] < floorLin * 2.5) {
                noiseFloor[i] = noiseFloor[i] * 0.996 + bandEnv[i] * 0.004;
            }
            double nRef = std::max(noiseFloor[i] * 1.75, floorLin);
            double snr = (bandEnv[i] * bandEnv[i]) / (nRef * nRef + 1e-12);
            // Smooth Wiener Filter Gain
            double wiener = snr / (snr + (1.2 + strength * 2.5));
            // Protect human vocal formants (bands 1..5) during active speech
            double protect = (isSpeaking && i >= 1 && i <= 5) ? (voicePreserve * 0.65) : 0.0;
            double targetG = std::clamp(wiener + protect * (1.0 - wiener), 0.015, 1.0);
            bandGain[i] = bandGain[i] * 0.985 + targetG * 0.015;
            out -= b * (1.0 - bandGain[i]) * strength * 0.90;
        }

        if (humHiss > 0.1 && !isSpeaking) {
            double smooth = hissLp.process(out);
            out = out * (1.0 - humHiss * 0.7) + smooth * (humHiss * 0.7);
        }
        return out;
    }

private:
    Biquad64 bands[8], hum50, hum60, hum100, hissLp, voiceDetectBp;
    double noiseFloor[8] = {0.002};
    double bandEnv[8] = {0.0};
    double bandGain[8] = {1.0};
    double voiceEnv = 0.0;
};

class MultiBandSpectralDenoiser {
public:
    void prepare(double sr) {
        const double freqs[4] = {150.0, 500.0, 2000.0, 6800.0};
        for (int i = 0; i < 4; ++i) {
            bands[i].setBandPass(sr, freqs[i], 0.85);
            noiseFloor[i] = 0.003; bandEnv[i] = 0.0; bandGain[i] = 1.0;
        }
    }
    void reset() {
        for (int i = 0; i < 4; ++i) { bands[i].reset(); noiseFloor[i] = 0.003; bandEnv[i] = 0.0; bandGain[i] = 1.0; }
    }
    inline double process(double x, double thresholdDb, double amount) {
        double threshLin = std::pow(10.0, thresholdDb / 20.0);
        double out = x;
        for (int i = 0; i < 4; ++i) {
            double b = bands[i].process(x);
            double absB = std::abs(b) + 1e-12;
            bandEnv[i] = (absB > bandEnv[i]) ? (bandEnv[i] * 0.92 + absB * 0.08) : (bandEnv[i] * 0.998 + absB * 0.002);
            if (bandEnv[i] < noiseFloor[i]) noiseFloor[i] = noiseFloor[i] * 0.995 + bandEnv[i] * 0.005;
            double snr = bandEnv[i] / (std::max(noiseFloor[i] * 1.8, threshLin) + 1e-9);
            double targetG = (snr < 1.0) ? std::max(0.04, 1.0 - (1.0 - snr) * amount) : 1.0;
            bandGain[i] = bandGain[i] * 0.985 + targetG * 0.015;
            out -= b * (1.0 - bandGain[i]) * 0.85;
        }
        return out;
    }
private:
    Biquad64 bands[4];
    double noiseFloor[4] = {0.003}, bandEnv[4] = {0.0}, bandGain[4] = {1.0};
};

class StudioReverb {
public:
    void prepare(double sr) {
        const int cd[4] = {static_cast<int>(sr * 0.0317), static_cast<int>(sr * 0.0391), static_cast<int>(sr * 0.0443), static_cast<int>(sr * 0.0499)};
        const int ad[2] = {static_cast<int>(sr * 0.0061), static_cast<int>(sr * 0.0023)};
        for (int i = 0; i < 4; ++i) { combBuf[i].assign(std::max(64, cd[i]), 0.0); combIdx[i] = 0; combLp[i] = 0.0; }
        for (int i = 0; i < 2; ++i) { apBuf[i].assign(std::max(32, ad[i]), 0.0); apIdx[i] = 0; }
    }
    void reset() {
        for (int i = 0; i < 4; ++i) { std::fill(combBuf[i].begin(), combBuf[i].end(), 0.0); combLp[i] = 0.0; }
        for (int i = 0; i < 2; ++i) std::fill(apBuf[i].begin(), apBuf[i].end(), 0.0);
    }
    inline double process(double input, double decay) {
        double fb = 0.62 + std::clamp(decay, 0.0, 1.0) * 0.30, sum = 0.0;
        for (int i = 0; i < 4; ++i) {
            double d = combBuf[i][combIdx[i]];
            combLp[i] = d * 0.70 + combLp[i] * 0.30;
            combBuf[i][combIdx[i]] = input + combLp[i] * fb;
            combIdx[i] = (combIdx[i] + 1) % combBuf[i].size();
            sum += d;
        }
        double out = sum * 0.30;
        for (int i = 0; i < 2; ++i) {
            double bo = apBuf[i][apIdx[i]], ai = out + bo * 0.5;
            apBuf[i][apIdx[i]] = ai;
            apIdx[i] = (apIdx[i] + 1) % apBuf[i].size();
            out = bo - ai * 0.5;
        }
        return out;
    }
private:
    std::vector<double> combBuf[4], apBuf[2];
    size_t combIdx[4] = {0}, apIdx[2] = {0};
    double combLp[4] = {0.0};
};

// Dedicated Runtime Engine for All 80+ Waves & Adobe Pro Plugins
class ExtraSlotRuntime {
public:
    void prepare(double sr) {
        sampleRate = sr;
        f1.setPeaking(sr, 120.0, 1.0, 0.0);
        f2.setPeaking(sr, 2800.0, 1.2, 0.0);
        f3.setHighShelf(sr, 10000.0, 0.0);
        bp1.setBandPass(sr, 6500.0, 2.5);
        bp2.setBandPass(sr, 2500.0, 1.0);
        notch1.setNotch(sr, 50.0, 12.0);
        notch2.setNotch(sr, 100.0, 12.0);
        rev.prepare(sr);
        pitchBuf.assign(4096, 0.0);
        reset();
    }

    void reset() {
        f1.reset(); f2.reset(); f3.reset(); bp1.reset(); bp2.reset(); notch1.reset(); notch2.reset();
        rev.reset();
        std::fill(pitchBuf.begin(), pitchBuf.end(), 0.0);
        env1 = 0.0; env2 = 0.0; smoothG = 1.0; prev1 = 0.0; pitchWrite = 0; pitchRead = 0.0;
    }

    inline double process(double x, double sr, int behavior, float p1, float p2, float p3) {
        switch (behavior) {
            case 1: { // Noise Reduction (Clarity Vx, NS1, WNS, X-Noise, Z-Noise, DeNoise, Hiss)
                double thresh = std::pow(10.0, (-65.0 + p2 * 50.0) / 20.0);
                double ax = std::abs(x) + 1e-12;
                env1 = (ax > env1) ? (env1 * 0.94 + ax * 0.06) : (env1 * 0.9985 + ax * 0.0015);
                double g = (env1 < thresh) ? std::max(0.02, 1.0 - (1.0 - env1 / thresh) * p1) : 1.0;
                smoothG = smoothG * 0.99 + g * 0.01;
                return x * smoothG;
            }
            case 2: { // DeReverb (Clarity Vx DeReverb, Adobe DeReverb)
                double ax = std::abs(x) + 1e-9;
                env1 = (ax > env1) ? (env1 * 0.92 + ax * 0.08) : (env1 * 0.997 + ax * 0.003);
                env2 = (ax > env2) ? (env2 * 0.994 + ax * 0.006) : (env2 * 0.9995 + ax * 0.0005);
                double g = (env2 > env1 * (1.05 + (1.0 - p2) * 0.4))
                    ? std::max(0.08, 1.0 - (1.0 - env1 / (env2 + 1e-9)) * p1 * 1.3) : 1.0;
                smoothG = smoothG * 0.993 + g * 0.007;
                return x * smoothG;
            }
            case 3: { // DeHum / Notch (Waves X-Hum, Adobe DeHummer, Notch Filter)
                double f = 50.0 + p2 * 150.0;
                if (std::abs(f - lastParam) > 1.0) { notch1.setNotch(sr, f, 10.0); notch2.setNotch(sr, f * 2.0, 10.0); lastParam = f; }
                double clean = notch2.process(notch1.process(x));
                return x * (1.0 - p1) + clean * p1;
            }
            case 4: { // DeClick / Crackle / Spot Healing
                double ax = std::abs(x);
                env1 = env1 * 0.99 + ax * 0.01;
                if (std::abs(x - prev1) > std::max(0.015, env1 * (4.0 - p2 * 2.5))) {
                    x = x * (1.0 - p1 * 0.85) + prev1 * (p1 * 0.85);
                }
                prev1 = x;
                return x;
            }
            case 5: { // DeBreath (Waves DeBreath)
                double b = std::abs(bp2.process(x));
                env1 = env1 * 0.985 + b * 0.015;
                env2 = env2 * 0.985 + std::abs(x) * 0.015;
                double g = (env1 > env2 * (0.45 + (1.0 - p2) * 0.4) && env2 < 0.06) ? std::max(0.04, 1.0 - p1 * 0.9) : 1.0;
                smoothG = smoothG * 0.993 + g * 0.007;
                return x * smoothG;
            }
            case 6: { // Primary Source Expander (Waves PSE)
                double thresh = std::pow(10.0, (-55.0 + p2 * 40.0) / 20.0);
                double ax = std::abs(x) + 1e-12;
                env1 = (ax > env1) ? (env1 * 0.95 + ax * 0.05) : (env1 * 0.999 + ax * 0.001);
                double g = (env1 < thresh) ? std::max(0.05, std::pow(env1 / thresh, 1.0 + p1 * 2.0)) : 1.0;
                smoothG = smoothG * 0.992 + g * 0.008;
                return x * smoothG;
            }
            case 7: { // EQ & Tone Shaping (REQ, SSL, API 550, PuigTec, H-EQ, Linear EQ, Bass/Treble)
                double lowDb = (p1 - 0.5) * 24.0;
                double midDb = (p2 - 0.5) * 24.0;
                double hiDb  = (p3 - 0.5) * 24.0;
                if (std::abs(lowDb - lastLow) > 0.2 || std::abs(midDb - lastMid) > 0.2 || std::abs(hiDb - lastHi) > 0.2) {
                    f1.setPeaking(sr, 120.0, 1.0, lowDb);
                    f2.setPeaking(sr, 2600.0, 1.2, midDb);
                    f3.setHighShelf(sr, 9500.0, hiDb);
                    lastLow = lowDb; lastMid = midDb; lastHi = hiDb;
                }
                return f3.process(f2.process(f1.process(x)));
            }
            case 8: { // Dynamics / Compressor (CLA-2A, CLA-76, RComp, RVox, C1/C4/C6, MV2, PuigChild)
                double threshDb = -45.0 + (1.0 - p1) * 40.0;
                double ratio = 1.0 + p2 * 11.0;
                double makeup = p3 * 16.0;
                double inDb = 20.0 * std::log10(std::abs(x) + 1e-12);
                double over = inDb - threshDb;
                double gr = (over > 0.0) ? (-over * (1.0 - 1.0 / ratio)) : 0.0;
                env1 = (gr < env1) ? (env1 * 0.95 + gr * 0.05) : (env1 * 0.998 + gr * 0.002);
                return x * std::pow(10.0, (env1 + makeup) / 20.0);
            }
            case 9: { // Leveler / Vocal Rider / MaxxVolume / Match Loudness
                env1 = env1 * 0.9993 + (x * x) * 0.0007;
                double rms = std::sqrt(env1 + 1e-12);
                if (rms > 0.004) {
                    double target = std::pow(10.0, (-24.0 + p2 * 18.0) / 20.0);
                    double g = std::clamp(target / rms, 0.25, 4.0);
                    smoothG = smoothG * 0.999 + (1.0 + (g - 1.0) * p1) * 0.001;
                }
                return x * smoothG;
            }
            case 10: { // De-Essing (Waves Sibilance, Renaissance DeEsser, Adobe DeEsser)
                double sib = bp1.process(x);
                double as = std::abs(sib);
                env1 = (as > env1) ? (env1 * 0.90 + as * 0.10) : (env1 * 0.996 + as * 0.004);
                if (env1 > 0.015) x -= sib * std::min(0.92, (env1 - 0.015) * 14.0 * p1);
                return x;
            }
            case 11: { // Limiting & Loudness (L1, L2, L3, Hard Limiter, Amplify, Normalize)
                double gainDb = (p1 - 0.2) * 20.0;
                double ceil = std::pow(10.0, (-6.0 + p2 * 5.7) / 20.0);
                x *= std::pow(10.0, gainDb / 20.0);
                if (std::abs(x) > ceil) x = std::tanh(x / ceil) * ceil;
                return x;
            }
            case 12: { // Vintage / Archival / Radio / Walkie-Talkie (King's Mic, Analog Distortion)
                if (std::abs(p2 - lastParam) > 0.02) {
                    bp2.setBandPass(sr, 900.0 + p2 * 1600.0, 1.1);
                    lastParam = p2;
                }
                double drive = 1.0 + p1 * 8.0;
                double radio = std::tanh(bp2.process(x) * drive) / std::tanh(drive);
                return x * (1.0 - p3) + radio * p3;
            }
            case 13: { // Special Vocal Polish (Greg Wells, Butch Vig, Silk Vocal, Vocal Enhancer)
                if (std::abs(p1 - lastLow) > 0.02 || std::abs(p3 - lastHi) > 0.02) {
                    f1.setPeaking(sr, 110.0, 1.0, p1 * 8.0);
                    f2.setPeaking(sr, 3800.0, 1.3, p2 * 7.0);
                    f3.setHighShelf(sr, 11000.0, p3 * 9.0);
                    lastLow = p1; lastHi = p3;
                }
                double y = f3.process(f2.process(f1.process(x)));
                return std::tanh(y * (1.0 + p1 * 1.2)) / std::tanh(1.0 + p1 * 1.2);
            }
            case 14: { // Reverb (Convolution Reverb, Studio Reverb)
                double wet = rev.process(x, p2);
                return x * (1.0 - p1 * 0.4) + wet * (p1 * 1.3);
            }
            case 15: { // Pitch Shifter (Real-time Granular Delay-Line Shifter)
                pitchBuf[pitchWrite] = x;
                pitchWrite = (pitchWrite + 1) % pitchBuf.size();
                double rate = 0.5 + p1 * 1.0; // 0.5x (deep) to 1.5x (high)
                pitchRead += rate;
                while (pitchRead >= pitchBuf.size()) pitchRead -= pitchBuf.size();
                size_t i0 = static_cast<size_t>(pitchRead);
                size_t i1 = (i0 + 1) % pitchBuf.size();
                double frac = pitchRead - i0;
                double shifted = pitchBuf[i0] * (1.0 - frac) + pitchBuf[i1] * frac;
                return x * (1.0 - p3) + shifted * p3;
            }
            default: { // Phase / Broadcast Polish
                return x * (0.5 + p1);
            }
        }
    }

private:
    double sampleRate = 48000.0;
    Biquad64 f1, f2, f3, bp1, bp2, notch1, notch2;
    StudioReverb rev;
    std::vector<double> pitchBuf;
    size_t pitchWrite = 0;
    double pitchRead = 0.0;
    double env1 = 0.0, env2 = 0.0, smoothG = 1.0, prev1 = 0.0;
    double lastParam = -1.0, lastLow = -99.0, lastMid = -99.0, lastHi = -99.0;
};

class WavesStudioChain {
public:
    void prepare(double sr) {
        sampleRate = sr;
        ultraDenoiser.prepare(sr);
        denoiser.prepare(sr);
        reverb.prepare(sr);
        delayBuffer.assign(static_cast<size_t>(sr * 1.0), 0.0);
        delayWriteIdx = 0;
        haasBuffer.assign(static_cast<size_t>(sr * 0.015), 0.0);
        haasIdx = 0;

        airFilter.setHighPass(sr, 7000.0, 0.707);
        crispAirHpf.setHighPass(sr, 9500.0, 0.8);
        subInputLp.setLowPass(sr, 165.0, 0.707);
        subOutputLp.setLowPass(sr, 95.0, 0.9);
        subOutputHp.setHighPass(sr, 42.0, 0.707);
        plosiveLp.setLowPass(sr, 150.0, 0.8);
        breathBand.setBandPass(sr, 2800.0, 1.0);
        voiceFundBand.setBandPass(sr, 260.0, 1.2);
        for (auto& ex : extraRuntimes) ex.prepare(sr);
        resetState();
    }

    void resetState() {
        ultraDenoiser.reset();
        hpf.reset(); denoiser.reset();
        for (auto& b : eqBands) b.reset();
        for (auto& b : eq10Bands) b.reset();
        for (auto& b : eq20Bands) b.reset();
        sibilanceBand.reset(); airFilter.reset(); airShelf.reset(); warmthLowBand.reset();
        deepChestEq.reset(); subInputLp.reset(); subOutputLp.reset(); subOutputHp.reset();
        crispPresenceEq.reset(); crispAirHpf.reset(); crispAirShelf.reset();
        plosiveLp.reset(); breathBand.reset(); voiceFundBand.reset();
        reverb.reset();
        for (auto& ex : extraRuntimes) ex.reset();
        std::fill(delayBuffer.begin(), delayBuffer.end(), 0.0);
        std::fill(haasBuffer.begin(), haasBuffer.end(), 0.0);

        gateEnv = 0.0; gateGainSmooth = 1.0; compEnvDb = 0.0; deEssEnv = 0.0;
        limiterEnv = 1.0; duckEnv = 0.0; subPhaseSign = 1.0; prevLowSample = 0.0;
        plosiveEnv = 0.0; breathAirEnv = 0.0; breathVoiceEnv = 0.0; breathGainSmooth = 1.0;
        deRevFastEnv = 0.0; deRevSlowEnv = 0.0; deRevGainSmooth = 1.0;
        prevSample1 = 0.0; prevSample2 = 0.0; clickLocalEnv = 0.0;
        levelerRms = 0.02; levelerGain = 1.0;
    }

    void updateParameters(const StudioDspParams& p) {
        params = p;
        hpf.setHighPass(sampleRate, p.hpfFreqHz, 0.707);

        const double freqs8[8] = {60.0, 120.0, 280.0, 600.0, 1500.0, 3500.0, 7000.0, 12000.0};
        const double qs8[8]    = {1.0,  1.1,   1.8,   1.5,   1.2,    1.4,    1.5,    0.8};
        for (int i = 0; i < 7; ++i) eqBands[i].setPeaking(sampleRate, freqs8[i], qs8[i], p.eqGainDb[i]);
        eqBands[7].setHighShelf(sampleRate, freqs8[7], p.eqGainDb[7]);

        const double freqs10[10] = {31.0, 62.0, 125.0, 250.0, 500.0, 1000.0, 2000.0, 4000.0, 8000.0, 16000.0};
        for (int i = 0; i < 10; ++i) eq10Bands[i].setPeaking(sampleRate, freqs10[i], 1.4, p.eq10GainDb[i]);

        const double freqs20[20] = {
            31.0, 44.0, 62.0, 88.0, 125.0, 177.0, 250.0, 355.0, 500.0, 710.0,
            1000.0, 1400.0, 2000.0, 2800.0, 4000.0, 5600.0, 8000.0, 11300.0, 16000.0, 19500.0
        };
        for (int i = 0; i < 20; ++i) eq20Bands[i].setPeaking(sampleRate, freqs20[i], 2.2, p.eq20GainDb[i]);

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

        if (params.ultraDenoiseEnabled) {
            x = ultraDenoiser.process(x, params.ultraDenoiseStrength, params.ultraDenoiseFloorDb, params.ultraDenoiseVoicePreserve, params.ultraDenoiseHumHiss);
        }

        if (params.deClickEnabled && params.deClickAmount > 0.01f) {
            double absX = std::abs(x);
            clickLocalEnv = clickLocalEnv * 0.992 + absX * 0.008;
            if (std::abs(x - prevSample1) > std::max(0.015, clickLocalEnv * (4.5 - params.deClickAmount * 2.5)) && absX > clickLocalEnv * 2.2) {
                x = x * (1.0 - params.deClickAmount * 0.85) + ((prevSample1 + prevSample2) * 0.5) * (params.deClickAmount * 0.85);
            }
            prevSample2 = prevSample1; prevSample1 = x;
        }

        if (params.dePlosiveEnabled && params.dePlosiveAmount > 0.01f) {
            double lowBlast = plosiveLp.process(x);
            double absLow = std::abs(lowBlast);
            plosiveEnv = (absLow > plosiveEnv) ? (plosiveEnv * 0.85 + absLow * 0.15) : (plosiveEnv * 0.995 + absLow * 0.005);
            if (plosiveEnv > 0.07) x -= lowBlast * std::min(1.0, (plosiveEnv - 0.07) * 8.0) * params.dePlosiveAmount * 0.92;
        }

        if (params.deBreathEnabled && params.deBreathAmount > 0.01f) {
            double airB = std::abs(breathBand.process(x));
            double voiceB = std::abs(voiceFundBand.process(x));
            breathAirEnv = breathAirEnv * 0.985 + airB * 0.015;
            breathVoiceEnv = breathVoiceEnv * 0.985 + voiceB * 0.015;
            double ratio = breathAirEnv / (breathVoiceEnv + 1e-6);
            double targetG = (ratio > (1.6 - params.deBreathSensitivity * 1.1) && breathVoiceEnv < 0.06)
                ? std::max(0.05, 1.0 - params.deBreathAmount * 0.92) : 1.0;
            breathGainSmooth = breathGainSmooth * 0.994 + targetG * 0.006;
            x *= breathGainSmooth;
        }

        x = hpf.process(x);
        if (params.noiseGateEnabled) {
            x = denoiser.process(x, params.noiseThresholdDb, params.noiseReductionAmt);
            double absX = std::abs(x) + 1e-12;
            gateEnv = (absX > gateEnv) ? (gateEnv * 0.95 + absX * 0.05) : (gateEnv * 0.9992 + absX * 0.0008);
            double envDb = 20.0 * std::log10(gateEnv);
            double targetGain = (envDb < params.noiseThresholdDb)
                ? std::max(0.005, 1.0 - std::min(1.0, (params.noiseThresholdDb - envDb) / 14.0) * params.noiseReductionAmt) : 1.0;
            gateGainSmooth = gateGainSmooth * 0.992 + targetGain * 0.008;
            x *= gateGainSmooth;
        }

        if (params.deReverbEnabled && params.deReverbAmount > 0.01f) {
            double absX = std::abs(x) + 1e-9;
            deRevFastEnv = (absX > deRevFastEnv) ? (deRevFastEnv * 0.92 + absX * 0.08) : (deRevFastEnv * 0.997 + absX * 0.003);
            deRevSlowEnv = (absX > deRevSlowEnv) ? (deRevSlowEnv * 0.995 + absX * 0.005) : (deRevSlowEnv * 0.9996 + absX * 0.0004);
            double targetG = (deRevSlowEnv > deRevFastEnv * 1.15)
                ? std::max(0.10, 1.0 - (1.0 - deRevFastEnv / (deRevSlowEnv + 1e-9)) * params.deReverbAmount * 1.25) : 1.0;
            deRevGainSmooth = deRevGainSmooth * 0.994 + targetG * 0.006;
            x *= deRevGainSmooth;
        }

        if (params.speechLevelerEnabled && params.speechLevelerStrength > 0.01f) {
            levelerRms = levelerRms * 0.9993 + (x * x) * 0.0007;
            double rms = std::sqrt(levelerRms + 1e-12);
            if (rms > 0.004) {
                double desiredG = std::clamp(std::pow(10.0, params.speechLevelerTargetDb / 20.0) / rms, 0.25, 4.0);
                levelerGain = levelerGain * 0.9992 + (1.0 + (desiredG - 1.0) * params.speechLevelerStrength) * 0.0008;
            }
            x *= levelerGain;
        }

        if (params.eqEnabled) { for (int i = 0; i < 8; ++i) x = eqBands[i].process(x); }
        if (params.eq10Enabled) { for (int i = 0; i < 10; ++i) if (std::abs(params.eq10GainDb[i]) > 0.05f) x = eq10Bands[i].process(x); }
        if (params.eq20Enabled) { for (int i = 0; i < 20; ++i) if (std::abs(params.eq20GainDb[i]) > 0.05f) x = eq20Bands[i].process(x); }

        if (params.deepVoiceEnabled) {
            x = deepChestEq.process(x);
            if (params.deepSubAmount > 0.01f) {
                double low = subInputLp.process(x);
                if (prevLowSample <= 0.0 && low > 0.0) subPhaseSign = -subPhaseSign;
                prevLowSample = low;
                x += subOutputHp.process(subOutputLp.process(std::abs(low) * subPhaseSign)) * (params.deepSubAmount * 0.85);
            }
        }

        if (params.deEsserEnabled && params.deEsserAmount > 0.01f) {
            double sib = sibilanceBand.process(x);
            double absSib = std::abs(sib);
            deEssEnv = (absSib > deEssEnv) ? (deEssEnv * 0.90 + absSib * 0.10) : (deEssEnv * 0.996 + absSib * 0.004);
            if (deEssEnv > 0.015) x -= sib * std::min(0.92, (deEssEnv - 0.015) * 14.0 * params.deEsserAmount);
        }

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

        if (params.crispAirEnabled) {
            x = crispPresenceEq.process(x);
            if (params.crispAir > 0.01f) {
                x += std::tanh(crispAirHpf.process(x) * (1.0 + params.crispAir * 4.0)) * (params.crispAir * 0.42);
                x = crispAirShelf.process(x);
            }
        }

        if (params.exciterEnabled) {
            if (params.tubeWarmth > 0.01f) {
                double drive = 1.0 + params.tubeWarmth * 3.0;
                double warm = std::tanh(x * drive) / std::tanh(drive);
                x = warmthLowBand.process(x * (1.0 - params.tubeWarmth * 0.5) + warm * (params.tubeWarmth * 0.5));
            }
            if (params.airAmount > 0.01f) {
                x += std::tanh(airFilter.process(x) * (1.0 + params.airAmount * 4.0)) * (params.airAmount * 0.40);
                x = airShelf.process(x);
            }
        }

        if (params.tapeEnabled && params.tapeDrive > 0.01f) {
            double drive = 1.0 + params.tapeDrive * 3.5;
            x = x * 0.35 + (std::tanh((x + 0.04 * x * x) * drive) / std::tanh(drive)) * 0.65;
        }

        int count = std::min(params.extraSlotCount, StudioDspParams::MAX_EXTRA_SLOTS);
        for (int i = 0; i < count; ++i) {
            x = extraRuntimes[i].process(x, sampleRate, params.extraSlotBehavior[i], params.extraSlotP1[i], params.extraSlotP2[i], params.extraSlotP3[i]);
        }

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
        return static_cast<float>(std::clamp(x, -0.995, 0.995));
    }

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
        double duckGain = (params.autoDuckEnabled && duckEnv > 0.015)
            ? std::max(0.10, 1.0 - std::min(1.0, (duckEnv - 0.015) * 14.0) * params.duckAmount) : 1.0;
        return static_cast<float>(std::clamp(static_cast<double>(processedVocal) + static_cast<double>(bgmSample) * params.bgmVolume * duckGain, -0.98, 0.98));
    }

private:
    double sampleRate = 48000.0;
    StudioDspParams params;
    UltraSpectralDenoiser ultraDenoiser;
    Biquad64 hpf;
    MultiBandSpectralDenoiser denoiser;
    std::array<Biquad64, 8> eqBands;
    std::array<Biquad64, 10> eq10Bands;
    std::array<Biquad64, 20> eq20Bands;
    Biquad64 sibilanceBand, airFilter, airShelf, warmthLowBand;
    Biquad64 deepChestEq, subInputLp, subOutputLp, subOutputHp;
    Biquad64 crispPresenceEq, crispAirHpf, crispAirShelf;
    Biquad64 plosiveLp, breathBand, voiceFundBand;
    StudioReverb reverb;
    std::array<ExtraSlotRuntime, StudioDspParams::MAX_EXTRA_SLOTS> extraRuntimes;
    std::vector<double> delayBuffer, haasBuffer;
    size_t delayWriteIdx = 0, haasIdx = 0;

    double gateEnv = 0.0, gateGainSmooth = 1.0, compEnvDb = 0.0, compAttackCoeff = 0.99, compReleaseCoeff = 0.999;
    double deEssEnv = 0.0, limiterEnv = 1.0, duckEnv = 0.0, subPhaseSign = 1.0, prevLowSample = 0.0;
    double plosiveEnv = 0.0, breathAirEnv = 0.0, breathVoiceEnv = 0.0, breathGainSmooth = 1.0;
    double deRevFastEnv = 0.0, deRevSlowEnv = 0.0, deRevGainSmooth = 1.0;
    double prevSample1 = 0.0, prevSample2 = 0.0, clickLocalEnv = 0.0;
    double levelerRms = 0.02, levelerGain = 1.0;
};
