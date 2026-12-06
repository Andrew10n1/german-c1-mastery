#include "WhisperContext.h"

#include <limits>
#include <chrono>
#include <algorithm>
#include <sstream>

namespace {

std::string escapeJson(const std::string& value) {
    std::ostringstream escaped;
    for (const unsigned char character : value) {
        switch (character) {
            case '"':
                escaped << "\\\"";
                break;
            case '\\':
                escaped << "\\\\";
                break;
            case '\b':
                escaped << "\\b";
                break;
            case '\f':
                escaped << "\\f";
                break;
            case '\n':
                escaped << "\\n";
                break;
            case '\r':
                escaped << "\\r";
                break;
            case '\t':
                escaped << "\\t";
                break;
            default:
                if (character < 0x20) {
                    escaped << "\\u"
                            << std::hex << std::uppercase
                            << static_cast<int>(character);
                } else {
                    escaped << static_cast<char>(character);
                }
        }
    }
    return escaped.str();
}

}  // namespace

WhisperContext::WhisperContext() {
    setupDefaultParams();
}

WhisperContext::~WhisperContext() {
    if (ctx_) {
        whisper_free(ctx_);
    }
}

void WhisperContext::setupDefaultParams() {
    wparams_ = whisper_full_default_params(WHISPER_SAMPLING_GREEDY);
    wparams_.print_realtime = false;
    wparams_.print_progress = false;
    wparams_.print_timestamps = false;
    wparams_.print_special = false;
    wparams_.translate = false;
    wparams_.language = "de";
    wparams_.no_timestamps = false;
    // Track H2 (6 Dec 2026, Instinct): word-level alignment for on-device
    // pronunciation feedback needs per-token timestamps and probabilities.
    wparams_.token_timestamps = true;
    wparams_.max_tokens = 0;
    wparams_.temperature = 0.0f;
    wparams_.temperature_inc = 0.2f;
    wparams_.n_threads = 4;
}

bool WhisperContext::initialize(const std::string& modelPath, bool useGpu) {
    if (ctx_) {
        whisper_free(ctx_);
        ctx_ = nullptr;
    }

    whisper_context_params params = whisper_context_default_params();
    params.use_gpu = useGpu;
    ctx_ = whisper_init_from_file_with_params(modelPath.c_str(), params);
    return ctx_ != nullptr;
}

std::string WhisperContext::transcribe(
    const float* audioData,
    size_t length,
    const std::string& language,
    bool translate,
    int timeoutMs
) {
    if (!ctx_) {
        return "{\"error\":\"Context not initialized\"}";
    }
    if (length == 0) {
        return "{\"error\":\"Audio is empty\"}";
    }

    wparams_.language = language.empty() ? nullptr : language.c_str();
    wparams_.translate = translate;
    return transcribeSamples(audioData, length, 0, timeoutMs);
}

std::string WhisperContext::transcribeStreaming(
    const float* audioChunk,
    size_t length,
    bool isLast
) {
    std::lock_guard<std::mutex> lock(streamingMutex_);
    if (!ctx_) {
        return "{\"error\":\"Context not initialized\"}";
    }

    if (length > 0) {
        streamingBuffer_.insert(streamingBuffer_.end(), audioChunk, audioChunk + length);
    }
    streamingInitialized_ = true;

    constexpr size_t kSamplesPerSecond = 16000;
    constexpr size_t kWindowSamples = kSamplesPerSecond * 5;
    if (!isLast && streamingBuffer_.size() < kWindowSamples) {
        return "{\"partial\":true,\"text\":\"\",\"segments\":[]}";
    }
    if (streamingBuffer_.empty()) {
        streamingInitialized_ = false;
        streamingOffsetSamples_ = 0;
        return "{\"partial\":false,\"text\":\"\",\"segments\":[]}";
    }

    const size_t samplesToProcess = isLast
        ? streamingBuffer_.size()
        : kWindowSamples;
    const std::string result = transcribeSamples(
        streamingBuffer_.data(),
        samplesToProcess,
        streamingOffsetSamples_
    );

    if (result.find("\"error\"") != std::string::npos) {
        return result;
    }

    streamingBuffer_.erase(
        streamingBuffer_.begin(),
        streamingBuffer_.begin() + static_cast<std::ptrdiff_t>(samplesToProcess)
    );
    streamingOffsetSamples_ += samplesToProcess;

    if (isLast) {
        streamingBuffer_.clear();
        streamingInitialized_ = false;
        streamingOffsetSamples_ = 0;
    }
    return result;
}

std::string WhisperContext::transcribeSamples(
    const float* audioData,
    size_t length,
    size_t offsetSamples,
    int timeoutMs
) {
    if (length > static_cast<size_t>(std::numeric_limits<int>::max())) {
        return "{\"error\":\"Audio window is too large\"}";
    }
    auto deadline = std::chrono::steady_clock::now() + std::chrono::milliseconds(std::clamp(timeoutMs, 1, 300000));
    auto bounded = wparams_;
    bounded.abort_callback_user_data = &deadline;
    bounded.abort_callback = [](void* data) {
        return std::chrono::steady_clock::now() >= *static_cast<std::chrono::steady_clock::time_point*>(data);
    };
    if (whisper_full(ctx_, bounded, audioData, static_cast<int>(length)) != 0) {
        return "{\"error\":\"Inference failed or deadline exceeded\"}";
    }

    std::vector<Segment> segments;
    const int segmentCount = whisper_full_n_segments(ctx_);
    const whisper_token eot = whisper_token_eot(ctx_);
    segments.reserve(static_cast<size_t>(segmentCount));
    for (int index = 0; index < segmentCount; ++index) {
        const int64_t segStart = whisper_full_get_segment_t0(ctx_, index);
        const int64_t segEnd = whisper_full_get_segment_t1(ctx_, index);
        Segment segment{segStart, segEnd, whisper_full_get_segment_text(ctx_, index), {}};

        // Group BPE tokens into words: a token whose text starts with a space
        // (or the first token) opens a new word. Confidence is the mean token
        // probability; tokens with no timestamp fall back to the segment span.
        const int tokenCount = whisper_full_n_tokens(ctx_, index);
        std::vector<int> wordTokenCounts;
        for (int tokenIndex = 0; tokenIndex < tokenCount; ++tokenIndex) {
            const whisper_token_data data = whisper_full_get_token_data(ctx_, index, tokenIndex);
            if (data.id >= eot) {
                continue;
            }
            const char* tokenText = whisper_full_get_token_text(ctx_, index, tokenIndex);
            if (tokenText == nullptr) {
                continue;
            }
            const std::string text(tokenText);
            const bool startsNewWord = segment.words.empty() ||
                (!text.empty() && text.front() == ' ');
            const int64_t tokenStart = data.t0 >= 0 ? data.t0 : segStart;
            const int64_t tokenEnd = data.t1 >= 0 ? std::max(data.t1, tokenStart) : std::max(tokenStart, segEnd);
            if (startsNewWord) {
                segment.words.push_back({tokenStart, tokenEnd, text, data.p});
                wordTokenCounts.push_back(1);
            } else {
                Word& word = segment.words.back();
                int& count = wordTokenCounts.back();
                word.text += text;
                word.end = tokenEnd;
                // Running mean of token probabilities.
                word.confidence = (word.confidence * count + data.p) / (count + 1);
                count += 1;
            }
        }
        for (Word& word : segment.words) {
            const size_t firstSpace = word.text.find_first_not_of(' ');
            if (firstSpace != std::string::npos && firstSpace > 0) {
                word.text = word.text.substr(firstSpace);
            }
        }
        segment.words.erase(
            std::remove_if(segment.words.begin(), segment.words.end(),
                [](const Word& word) { return word.text.empty(); }),
            segment.words.end());
        segments.push_back(std::move(segment));
    }

    const char* language = whisper_lang_str(whisper_full_lang_id(ctx_));
    return resultToJson(segments, language ? language : "unknown", offsetSamples);
}

void WhisperContext::resetStreaming() {
    std::lock_guard<std::mutex> lock(streamingMutex_);
    streamingBuffer_.clear();
    streamingInitialized_ = false;
    streamingOffsetSamples_ = 0;
}

std::string WhisperContext::getModelInfo() {
    if (!ctx_) {
        return "{\"error\":\"Context not initialized\"}";
    }
    const char* modelType = whisper_model_type_readable(ctx_);
    const char* systemInfo = whisper_print_system_info();
    return std::string("{\"initialized\":true,\"model_info\":\"")
        + escapeJson(modelType ? modelType : "unknown")
        + "\",\"system_info\":\""
        + escapeJson(systemInfo ? systemInfo : "unknown")
        + "\"}";
}

void WhisperContext::setParams(
    int nThreads,
    float temperature,
    float temperatureInc,
    int maxTokens,
    bool noTimestamps
) {
    if (nThreads > 0) {
        wparams_.n_threads = nThreads;
    }
    wparams_.temperature = temperature;
    wparams_.temperature_inc = temperatureInc;
    wparams_.max_tokens = maxTokens;
    wparams_.no_timestamps = noTimestamps;
}

std::string WhisperContext::resultToJson(
    const std::vector<Segment>& segments,
    const std::string& language,
    size_t offsetSamples
) {
    constexpr double kSamplesPerSecond = 16000.0;
    const double offsetSeconds = static_cast<double>(offsetSamples) / kSamplesPerSecond;
    std::ostringstream result;
    result << "{\"language\":\"" << escapeJson(language) << "\",\"segments\":[";

    std::string fullText;
    for (size_t index = 0; index < segments.size(); ++index) {
        const Segment& segment = segments[index];
        if (index > 0) {
            result << ',';
        }
        result << "{\"start\":" << offsetSeconds + static_cast<double>(segment.start) / 100.0
               << ",\"end\":" << offsetSeconds + static_cast<double>(segment.end) / 100.0
               << ",\"text\":\"" << escapeJson(segment.text) << "\"";
        if (!segment.words.empty()) {
            result << ",\"words\":[";
            for (size_t wordIndex = 0; wordIndex < segment.words.size(); ++wordIndex) {
                const Word& word = segment.words[wordIndex];
                if (wordIndex > 0) {
                    result << ',';
                }
                result << "{\"start\":" << offsetSeconds + static_cast<double>(word.start) / 100.0
                       << ",\"end\":" << offsetSeconds + static_cast<double>(word.end) / 100.0
                       << ",\"text\":\"" << escapeJson(word.text) << "\""
                       << ",\"confidence\":" << word.confidence << '}';
            }
            result << ']';
        }
        result << '}';
        if (!fullText.empty()) {
            fullText += ' ';
        }
        fullText += segment.text;
    }

    result << "],\"text\":\"" << escapeJson(fullText) << "\",\"partial\":false}";
    return result.str();
}
