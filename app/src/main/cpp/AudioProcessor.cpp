#include "AudioProcessor.h"
#include <android/log.h>
#include <aaudio/AAudio.h>
#include <cmath>

#define LOG_TAG "AudioProcessor"
#define LOGD(...) __android_log_print(ANDROID_LOG_DEBUG, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

AudioProcessor::AudioProcessor() {}

AudioProcessor::~AudioProcessor() {
    stopRecording();
}

bool AudioProcessor::startRecording(int sampleRate, int bufferSize) {
    if (recording_) {
        LOGD("Already recording");
        return true;
    }

    sampleRate_ = sampleRate;
    bufferSize_ = bufferSize;
    recording_ = true;

    recordingThread_ = std::thread(&AudioProcessor::recordingLoop, this);
    return true;
}

void AudioProcessor::stopRecording() {
    if (!recording_) {
        return;
    }

    recording_ = false;

    if (recordingThread_.joinable()) {
        recordingThread_.join();
    }
}

void AudioProcessor::setAudioCallback(AudioCallback callback) {
    std::lock_guard<std::mutex> lock(callbackMutex_);
    audioCallback_ = callback;
}

float AudioProcessor::getAudioLevel() const {
    return currentLevel_;
}

void AudioProcessor::recordingLoop() {
    // AAudio stream configuration
    AAudioStreamBuilder* builder = nullptr;
    AAudioStream* stream = nullptr;

    aaudio_result_t result = AAudio_createStreamBuilder(&builder);
    if (result != AAUDIO_OK) {
        LOGE("Failed to create stream builder: %s", AAudio_convertResultToText(result));
        recording_ = false;
        return;
    }

    AAudioStreamBuilder_setDeviceId(builder, AAUDIO_UNSPECIFIED);
    AAudioStreamBuilder_setDirection(builder, AAUDIO_DIRECTION_INPUT);
    AAudioStreamBuilder_setSharingMode(builder, AAUDIO_SHARING_MODE_SHARED);
    AAudioStreamBuilder_setSampleRate(builder, sampleRate_);
    AAudioStreamBuilder_setChannelCount(builder, 1);  // Mono
    AAudioStreamBuilder_setFormat(builder, AAUDIO_FORMAT_PCM_I16);
    AAudioStreamBuilder_setBufferCapacityInFrames(builder, bufferSize_ * 4);
    AAudioStreamBuilder_setPerformanceMode(builder, AAUDIO_PERFORMANCE_MODE_LOW_LATENCY);
    AAudioStreamBuilder_setPrivacySensitive(builder, true);

    // Data callback
    AAudioStreamBuilder_setDataCallback(builder, [](AAudioStream* stream, void* userData, void* audioData, int32_t numFrames) -> aaudio_data_callback_result_t {
        AudioProcessor* processor = static_cast<AudioProcessor*>(userData);
        if (processor && processor->recording_) {
            processor->processAudioBuffer(static_cast<const int16_t*>(audioData), static_cast<size_t>(numFrames));
        }
        return AAUDIO_CALLBACK_RESULT_CONTINUE;
    }, this);

    // Error callback
    AAudioStreamBuilder_setErrorCallback(builder, [](AAudioStream* stream, void* userData, aaudio_result_t error) {
        LOGE("Audio stream error: %s", AAudio_convertResultToText(error));
    }, this);

    result = AAudioStreamBuilder_openStream(builder, &stream);
    AAudioStreamBuilder_delete(builder);

    if (result != AAUDIO_OK) {
        LOGE("Failed to open audio stream: %s", AAudio_convertResultToText(result));
        recording_ = false;
        return;
    }

    result = AAudioStream_requestStart(stream);
    if (result != AAUDIO_OK) {
        LOGE("Failed to start audio stream: %s", AAudio_convertResultToText(result));
        AAudioStream_close(stream);
        recording_ = false;
        return;
    }

    LOGD("Audio recording started: %d Hz, %d frames", sampleRate_, bufferSize_);

    // Keep thread alive while recording
    while (recording_) {
        std::this_thread::sleep_for(std::chrono::milliseconds(100));
    }

    // Cleanup
    AAudioStream_requestStop(stream);
    AAudioStream_close(stream);
    LOGD("Audio recording stopped");
}

void AudioProcessor::processAudioBuffer(const int16_t* buffer, size_t frames) {
    if (!recording_) return;

    // Convert int16 to float (-1.0 to 1.0) and calculate level
    std::vector<float> floatBuffer(frames);
    float sumSquares = 0.0f;

    for (size_t i = 0; i < frames; ++i) {
        float sample = static_cast<float>(buffer[i]) / 32768.0f;
        floatBuffer[i] = sample;
        sumSquares += sample * sample;
    }

    // RMS level
    float rms = std::sqrt(sumSquares / frames);
    currentLevel_ = std::min(rms * 10.0f, 1.0f);  // Scale for UI

    // Callback with float buffer
    AudioCallback callback;
    {
        std::lock_guard<std::mutex> lock(callbackMutex_);
        callback = audioCallback_;
    }

    if (callback) {
        callback(floatBuffer.data(), floatBuffer.size());
    }
}