#ifndef WHISPER_CONTEXT_H
#define WHISPER_CONTEXT_H

#include <whisper.h>
#include <cstddef>
#include <cstdint>
#include <string>
#include <vector>
#include <memory>
#include <mutex>

class WhisperContext {
public:
    WhisperContext();
    ~WhisperContext();

    // Initialize with model file
    bool initialize(const std::string& modelPath, bool useGpu = false);

    // Full transcription
    std::string transcribe(
        const float* audioData,
        size_t length,
        const std::string& language = "",
        bool translate = false,
        int timeoutMs = 300000
    );

    // Streaming transcription
    std::string transcribeStreaming(
        const float* audioChunk,
        size_t length,
        bool isLast
    );

    // Reset streaming state
    void resetStreaming();

    // Get model info as JSON
    std::string getModelInfo();

    // Set inference parameters
    void setParams(
        int nThreads,
        float temperature,
        float temperatureInc,
        int maxTokens,
        bool noTimestamps
    );

    // Check if initialized
    bool isInitialized() const { return ctx_ != nullptr; }

private:
    // Track H2 (6 Dec 2026, Instinct): word-level alignment from token
    // timestamps. start/end use the same centisecond units as Segment;
    // confidence is the mean token probability of the word's tokens.
    struct Word {
        int64_t start;
        int64_t end;
        std::string text;
        float confidence;
    };

    struct Segment {
        int64_t start;
        int64_t end;
        std::string text;
        std::vector<Word> words;
    };

    struct whisper_context* ctx_ = nullptr;
    struct whisper_full_params wparams_;

    std::vector<float> streamingBuffer_;
    std::mutex streamingMutex_;
    bool streamingInitialized_ = false;
    size_t streamingOffsetSamples_ = 0;

    void setupDefaultParams();
    std::string transcribeSamples(const float* audioData, size_t length, size_t offsetSamples, int timeoutMs = 300000);
    std::string resultToJson(const std::vector<Segment>& segments, const std::string& language, size_t offsetSamples);
};

#endif // WHISPER_CONTEXT_H