#ifndef AUDIO_PROCESSOR_H
#define AUDIO_PROCESSOR_H

#include <vector>
#include <mutex>
#include <thread>
#include <atomic>
#include <functional>

class AudioProcessor {
public:
    using AudioCallback = std::function<void(const float*, size_t)>;

    AudioProcessor();
    ~AudioProcessor();

    // Start recording from microphone
    bool startRecording(int sampleRate = 16000, int bufferSize = 1600);

    // Stop recording
    void stopRecording();

    // Set callback for audio chunks
    void setAudioCallback(AudioCallback callback);

    // Check if recording
    bool isRecording() const { return recording_; }

    // Get audio level (0.0 - 1.0) for UI visualization
    float getAudioLevel() const;

private:
    std::atomic<bool> recording_{false};
    std::thread recordingThread_;
    AudioCallback audioCallback_;
    std::mutex callbackMutex_;

    int sampleRate_ = 16000;
    int bufferSize_ = 1600;
    float currentLevel_ = 0.0f;

    void recordingLoop();
    void processAudioBuffer(const int16_t* buffer, size_t frames);
};

#endif // AUDIO_PROCESSOR_H