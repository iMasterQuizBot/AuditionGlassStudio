#include <jni.h>
#include <oboe/Oboe.h>
#include <vector>
#include <mutex>
#include <atomic>
#include <algorithm>
#include "WavesPluginsSuite.h"

class NativeStudioEngine : public oboe::AudioStreamDataCallback {
public:
    NativeStudioEngine() {
        dspChain.prepare(48000.0);
        dspChain.updateParameters(currentParams);
    }

    ~NativeStudioEngine() { stopPlayback(); }

    void setVocalBuffer(const float* data, size_t length, int sr) {
        stopPlayback();
        std::lock_guard<std::mutex> lock(bufferMutex);
        vocalTrack.assign(data, data + length);
        sampleRate = sr > 0 ? sr : 48000;
        playhead.store(0);
        dspChain.prepare(static_cast<double>(sampleRate));
        dspChain.updateParameters(currentParams);
        meters.reset();
    }

    void setBgmBuffer(const float* data, size_t length) {
        std::lock_guard<std::mutex> lock(bufferMutex);
        bgmTrack.assign(data, data + length);
    }

    void clearBgm() {
        std::lock_guard<std::mutex> lock(bufferMutex);
        bgmTrack.clear();
    }

    void setLooping(bool loop) { isLooping.store(loop); }

    void updateParams(const StudioDspParams& newParams) {
        std::lock_guard<std::mutex> lock(paramMutex);
        currentParams = newParams;
        paramsDirty.store(true);
    }

    bool startPlayback() {
        stopPlayback();
        dspChain.resetState();
        {
            std::lock_guard<std::mutex> pLock(paramMutex);
            dspChain.updateParameters(currentParams);
        }
        oboe::AudioStreamBuilder builder;
        builder.setDirection(oboe::Direction::Output)
               ->setPerformanceMode(oboe::PerformanceMode::LowLatency)
               ->setSharingMode(oboe::SharingMode::Shared)
               ->setFormat(oboe::AudioFormat::Float)
               ->setChannelCount(oboe::ChannelCount::Stereo)
               ->setSampleRate(sampleRate)
               ->setDataCallback(this);

        if (builder.openStream(outputStream) != oboe::Result::OK) return false;
        isPlaying.store(true);
        return outputStream->requestStart() == oboe::Result::OK;
    }

    void stopPlayback() {
        isPlaying.store(false);
        if (outputStream) {
            outputStream->stop();
            outputStream->close();
            outputStream.reset();
        }
        meters.reset();
    }

    void seekTo(size_t sampleIndex) {
        std::lock_guard<std::mutex> lock(bufferMutex);
        if (!vocalTrack.empty()) {
            playhead.store(std::min(sampleIndex, vocalTrack.size() - 1));
            dspChain.resetState();
        }
    }

    float getProgress() const {
        size_t total = vocalTrack.size();
        return total == 0 ? 0.0f : static_cast<float>(playhead.load()) / static_cast<float>(total);
    }

    bool getIsPlaying() const { return isPlaying.load(); }

    std::vector<float> renderOffline() {
        std::lock_guard<std::mutex> lock(bufferMutex);
        if (vocalTrack.empty()) return {};

        WavesStudioChain offlineChain;
        offlineChain.prepare(static_cast<double>(sampleRate));
        {
            std::lock_guard<std::mutex> pLock(paramMutex);
            offlineChain.updateParameters(currentParams);
        }

        std::vector<float> rendered(vocalTrack.size(), 0.0f);
        bool hasBgm = !bgmTrack.empty();
        for (size_t i = 0; i < vocalTrack.size(); ++i) {
            float processed = offlineChain.processVocalSample(vocalTrack[i], nullptr);
            rendered[i] = hasBgm ? offlineChain.mixWithBgm(processed, bgmTrack[i % bgmTrack.size()]) : processed;
        }
        return rendered;
    }

    oboe::DataCallbackResult onAudioReady(oboe::AudioStream*, void* audioData, int32_t numFrames) override {
        auto* out = static_cast<float*>(audioData);
        if (paramsDirty.exchange(false)) {
            std::lock_guard<std::mutex> pLock(paramMutex);
            dspChain.updateParameters(currentParams);
        }

        std::unique_lock<std::mutex> lock(bufferMutex, std::try_to_lock);
        if (!lock.owns_lock() || vocalTrack.empty() || !isPlaying.load()) {
            std::fill(out, out + numFrames * 2, 0.0f);
            return oboe::DataCallbackResult::Continue;
        }

        size_t pos = playhead.load();
        size_t total = vocalTrack.size();
        bool hasBgm = !bgmTrack.empty();
        bool loop = isLooping.load();

        for (int32_t i = 0; i < numFrames; ++i) {
            if (pos >= total) {
                if (loop) pos = 0;
                else {
                    pos = 0;
                    isPlaying.store(false);
                    std::fill(out + i * 2, out + numFrames * 2, 0.0f);
                    break;
                }
            }
            float vocalL = dspChain.processVocalSample(vocalTrack[pos], &meters);
            float vocalR = dspChain.getRightChannel(vocalL);

            if (hasBgm) {
                float bgm = bgmTrack[pos % bgmTrack.size()];
                out[i * 2]     = dspChain.mixWithBgm(vocalL, bgm);
                out[i * 2 + 1] = dspChain.mixWithBgm(vocalR, bgm);
            } else {
                out[i * 2]     = vocalL;
                out[i * 2 + 1] = vocalR;
            }
            pos++;
        }
        playhead.store(pos);
        return oboe::DataCallbackResult::Continue;
    }

    LiveMeters meters;

private:
    std::shared_ptr<oboe::AudioStream> outputStream;
    WavesStudioChain dspChain;
    StudioDspParams currentParams;
    std::atomic<bool> paramsDirty{false}, isPlaying{false}, isLooping{false};
    std::atomic<size_t> playhead{0};
    int sampleRate = 48000;
    std::vector<float> vocalTrack, bgmTrack;
    std::mutex bufferMutex, paramMutex;
};

static NativeStudioEngine* gEngine = nullptr;

extern "C" {

JNIEXPORT void JNICALL Java_com_studio_auditionglass_NativeAudioEngine_initEngine(JNIEnv*, jobject) {
    if (!gEngine) gEngine = new NativeStudioEngine();
}

JNIEXPORT void JNICALL Java_com_studio_auditionglass_NativeAudioEngine_loadVocalPcm(JNIEnv* env, jobject, jfloatArray pcm, jint sampleRate) {
    if (!gEngine) gEngine = new NativeStudioEngine();
    jsize len = env->GetArrayLength(pcm);
    jfloat* elems = env->GetFloatArrayElements(pcm, nullptr);
    gEngine->setVocalBuffer(elems, static_cast<size_t>(len), sampleRate);
    env->ReleaseFloatArrayElements(pcm, elems, JNI_ABORT);
}

JNIEXPORT void JNICALL Java_com_studio_auditionglass_NativeAudioEngine_loadBgmPcm(JNIEnv* env, jobject, jfloatArray pcm) {
    if (!gEngine) return;
    jsize len = env->GetArrayLength(pcm);
    jfloat* elems = env->GetFloatArrayElements(pcm, nullptr);
    gEngine->setBgmBuffer(elems, static_cast<size_t>(len));
    env->ReleaseFloatArrayElements(pcm, elems, JNI_ABORT);
}

JNIEXPORT void JNICALL Java_com_studio_auditionglass_NativeAudioEngine_clearBgm(JNIEnv*, jobject) { if (gEngine) gEngine->clearBgm(); }
JNIEXPORT void JNICALL Java_com_studio_auditionglass_NativeAudioEngine_setLooping(JNIEnv*, jobject, jboolean loop) { if (gEngine) gEngine->setLooping(loop == JNI_TRUE); }
JNIEXPORT jboolean JNICALL Java_com_studio_auditionglass_NativeAudioEngine_play(JNIEnv*, jobject) { return gEngine ? gEngine->startPlayback() : JNI_FALSE; }
JNIEXPORT void JNICALL Java_com_studio_auditionglass_NativeAudioEngine_stop(JNIEnv*, jobject) { if (gEngine) gEngine->stopPlayback(); }
JNIEXPORT void JNICALL Java_com_studio_auditionglass_NativeAudioEngine_seek(JNIEnv*, jobject, jint sampleIdx) { if (gEngine) gEngine->seekTo(static_cast<size_t>(std::max(0, sampleIdx))); }
JNIEXPORT jfloat JNICALL Java_com_studio_auditionglass_NativeAudioEngine_getProgress(JNIEnv*, jobject) { return gEngine ? gEngine->getProgress() : 0.0f; }
JNIEXPORT jboolean JNICALL Java_com_studio_auditionglass_NativeAudioEngine_isPlaying(JNIEnv*, jobject) { return (gEngine && gEngine->getIsPlaying()) ? JNI_TRUE : JNI_FALSE; }

JNIEXPORT jfloatArray JNICALL Java_com_studio_auditionglass_NativeAudioEngine_getLiveMeters(JNIEnv* env, jobject) {
    jfloatArray arr = env->NewFloatArray(3);
    float vals[3] = {0.0f, 0.0f, 0.0f};
    if (gEngine) {
        vals[0] = gEngine->meters.inputPeak.load(std::memory_order_relaxed);
        vals[1] = gEngine->meters.outputPeak.load(std::memory_order_relaxed);
        vals[2] = gEngine->meters.gainReductionDb.load(std::memory_order_relaxed);
    }
    env->SetFloatArrayRegion(arr, 0, 3, vals);
    return arr;
}

JNIEXPORT void JNICALL Java_com_studio_auditionglass_NativeAudioEngine_updateAllParams(
    JNIEnv* env, jobject,
    jboolean noiseEn, jfloat hpfHz, jfloat noiseThresh, jfloat noiseAmt,
    jboolean eqEn, jfloatArray eqGains,
    jboolean deEssEn, jfloat deEssFreq, jfloat deEssAmt,
    jboolean compEn, jfloat compThresh, jfloat compRatio, jfloat compMakeup,
    jboolean exciterEn, jfloat airAmt, jfloat warmthAmt,
    jboolean deepEn, jfloat deepSubAmt, jfloat deepChestDb,
    jboolean crispEn, jfloat crispPres, jfloat crispAir,
    jboolean tapeEn, jfloat tapeDrive, jfloat stereoWidth,
    jboolean reverbEn, jfloat reverbMix, jfloat reverbDecay, jfloat delayMix, jfloat delayTimeMs,
    jboolean limiterEn, jfloat masterGainDb,
    jboolean deBreathEn, jfloat deBreathAmt, jfloat deBreathSens,
    jboolean dePlosiveEn, jfloat dePlosiveAmt,
    jboolean deReverbEn, jfloat deReverbAmt,
    jboolean deClickEn, jfloat deClickAmt,
    jboolean levelerEn, jfloat levelerTargetDb, jfloat levelerStrength,
    jboolean ultraEn, jfloat ultraStr, jfloat ultraFloorDb, jfloat ultraVoicePres, jfloat ultraHumHiss,
    jboolean eq10En, jfloatArray eq10Gains,
    jboolean eq20En, jfloatArray eq20Gains,
    jintArray extraBehaviors, jfloatArray extraP1, jfloatArray extraP2, jfloatArray extraP3,
    jfloat vocalVol, jfloat bgmVol, jboolean autoDuck, jfloat duckAmt,
    jboolean masterBypass
) {
    if (!gEngine) return;
    StudioDspParams p;
    p.noiseGateEnabled = noiseEn; p.hpfFreqHz = hpfHz; p.noiseThresholdDb = noiseThresh; p.noiseReductionAmt = noiseAmt;

    p.eqEnabled = eqEn;
    if (eqGains && env->GetArrayLength(eqGains) >= 8) {
        jfloat* g = env->GetFloatArrayElements(eqGains, nullptr);
        for (int i = 0; i < 8; ++i) p.eqGainDb[i] = g[i];
        env->ReleaseFloatArrayElements(eqGains, g, JNI_ABORT);
    }

    p.deEsserEnabled = deEssEn; p.deEsserFreqHz = deEssFreq; p.deEsserAmount = deEssAmt;
    p.compEnabled = compEn; p.compThresholdDb = compThresh; p.compRatio = compRatio; p.compMakeupDb = compMakeup;
    p.exciterEnabled = exciterEn; p.airAmount = airAmt; p.tubeWarmth = warmthAmt;
    p.deepVoiceEnabled = deepEn; p.deepSubAmount = deepSubAmt; p.deepChestDb = deepChestDb;
    p.crispAirEnabled = crispEn; p.crispPresence = crispPres; p.crispAir = crispAir;
    p.tapeEnabled = tapeEn; p.tapeDrive = tapeDrive; p.stereoWidth = stereoWidth;
    p.reverbEnabled = reverbEn; p.reverbMix = reverbMix; p.reverbDecay = reverbDecay; p.delayMix = delayMix; p.delayTimeMs = delayTimeMs;
    p.limiterEnabled = limiterEn; p.masterGainDb = masterGainDb;

    p.deBreathEnabled = deBreathEn; p.deBreathAmount = deBreathAmt; p.deBreathSensitivity = deBreathSens;
    p.dePlosiveEnabled = dePlosiveEn; p.dePlosiveAmount = dePlosiveAmt;
    p.deReverbEnabled = deReverbEn; p.deReverbAmount = deReverbAmt;
    p.deClickEnabled = deClickEn; p.deClickAmount = deClickAmt;
    p.speechLevelerEnabled = levelerEn; p.speechLevelerTargetDb = levelerTargetDb; p.speechLevelerStrength = levelerStrength;

    p.ultraDenoiseEnabled = ultraEn; p.ultraDenoiseStrength = ultraStr;
    p.ultraDenoiseFloorDb = ultraFloorDb; p.ultraDenoiseVoicePreserve = ultraVoicePres; p.ultraDenoiseHumHiss = ultraHumHiss;

    p.eq10Enabled = eq10En;
    if (eq10Gains && env->GetArrayLength(eq10Gains) >= 10) {
        jfloat* g = env->GetFloatArrayElements(eq10Gains, nullptr);
        for (int i = 0; i < 10; ++i) p.eq10GainDb[i] = g[i];
        env->ReleaseFloatArrayElements(eq10Gains, g, JNI_ABORT);
    }

    p.eq20Enabled = eq20En;
    if (eq20Gains && env->GetArrayLength(eq20Gains) >= 20) {
        jfloat* g = env->GetFloatArrayElements(eq20Gains, nullptr);
        for (int i = 0; i < 20; ++i) p.eq20GainDb[i] = g[i];
        env->ReleaseFloatArrayElements(eq20Gains, g, JNI_ABORT);
    }

    if (extraBehaviors && extraP1 && extraP2 && extraP3) {
        int n = std::min(static_cast<int>(env->GetArrayLength(extraBehaviors)), StudioDspParams::MAX_EXTRA_SLOTS);
        p.extraSlotCount = n;
        jint* b = env->GetIntArrayElements(extraBehaviors, nullptr);
        jfloat* a1 = env->GetFloatArrayElements(extraP1, nullptr);
        jfloat* a2 = env->GetFloatArrayElements(extraP2, nullptr);
        jfloat* a3 = env->GetFloatArrayElements(extraP3, nullptr);
        for (int i = 0; i < n; ++i) {
            p.extraSlotBehavior[i] = b[i];
            p.extraSlotP1[i] = a1[i];
            p.extraSlotP2[i] = a2[i];
            p.extraSlotP3[i] = a3[i];
        }
        env->ReleaseIntArrayElements(extraBehaviors, b, JNI_ABORT);
        env->ReleaseFloatArrayElements(extraP1, a1, JNI_ABORT);
        env->ReleaseFloatArrayElements(extraP2, a2, JNI_ABORT);
        env->ReleaseFloatArrayElements(extraP3, a3, JNI_ABORT);
    }

    p.vocalVolume = vocalVol; p.bgmVolume = bgmVol; p.autoDuckEnabled = autoDuck; p.duckAmount = duckAmt;
    p.masterBypass = masterBypass;
    gEngine->updateParams(p);
}

JNIEXPORT jfloatArray JNICALL Java_com_studio_auditionglass_NativeAudioEngine_renderOfflineAudio(JNIEnv* env, jobject) {
    if (!gEngine) return env->NewFloatArray(0);
    std::vector<float> out = gEngine->renderOffline();
    jfloatArray res = env->NewFloatArray(static_cast<jsize>(out.size()));
    if (!out.empty()) env->SetFloatArrayRegion(res, 0, static_cast<jsize>(out.size()), out.data());
    return res;
}

} // extern "C"
