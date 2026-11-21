#include <jni.h>
#include <memory>
#include <string>

#include <android/log.h>

#include "WhisperContext.h"

#define LOG_TAG "WhisperJNI"
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

namespace {

std::unique_ptr<WhisperContext> g_whisperContext;

std::string toString(JNIEnv* env, jstring value) {
    if (value == nullptr) {
        return {};
    }
    const char* chars = env->GetStringUTFChars(value, nullptr);
    if (chars == nullptr) {
        return {};
    }
    std::string result(chars);
    env->ReleaseStringUTFChars(value, chars);
    return result;
}

jstring newString(JNIEnv* env, const std::string& value) {
    return env->NewStringUTF(value.c_str());
}

}  // namespace

extern "C" {

JNIEXPORT jboolean JNICALL
Java_com_example_audio_WhisperRecognizer_nativeInitialize(
    JNIEnv* env,
    jobject,
    jstring modelPath,
    jboolean useGpu
) {
    const std::string path = toString(env, modelPath);
    if (path.empty()) {
        return JNI_FALSE;
    }

    try {
        auto context = std::make_unique<WhisperContext>();
        if (!context->initialize(path, useGpu == JNI_TRUE)) {
            return JNI_FALSE;
        }
        g_whisperContext = std::move(context);
        return JNI_TRUE;
    } catch (const std::exception& exception) {
        LOGE("Whisper initialization failed: %s", exception.what());
        g_whisperContext.reset();
        return JNI_FALSE;
    }
}

JNIEXPORT jstring JNICALL
Java_com_example_audio_WhisperRecognizer_nativeTranscribe(
    JNIEnv* env,
    jobject,
    jfloatArray audioData,
    jstring language,
    jboolean translate,
    jint timeoutMs
) {
    if (!g_whisperContext) {
        return newString(env, "{\"error\":\"Whisper not initialized\"}");
    }

    const jsize length = env->GetArrayLength(audioData);
    jfloat* samples = env->GetFloatArrayElements(audioData, nullptr);
    if (samples == nullptr) {
        return newString(env, "{\"error\":\"Unable to read audio data\"}");
    }

    const std::string languageCode = toString(env, language);
    const std::string result = g_whisperContext->transcribe(
        samples,
        static_cast<size_t>(length),
        languageCode,
        translate == JNI_TRUE,
        timeoutMs
    );
    env->ReleaseFloatArrayElements(audioData, samples, JNI_ABORT);
    return newString(env, result);
}

JNIEXPORT jstring JNICALL
Java_com_example_audio_WhisperRecognizer_nativeTranscribeStreaming(
    JNIEnv* env,
    jobject,
    jfloatArray audioChunk,
    jboolean isLast
) {
    if (!g_whisperContext) {
        return newString(env, "{\"error\":\"Whisper not initialized\"}");
    }

    const jsize length = env->GetArrayLength(audioChunk);
    jfloat* samples = env->GetFloatArrayElements(audioChunk, nullptr);
    if (samples == nullptr && length > 0) {
        return newString(env, "{\"error\":\"Unable to read audio chunk\"}");
    }

    const std::string result = g_whisperContext->transcribeStreaming(
        samples,
        static_cast<size_t>(length),
        isLast == JNI_TRUE
    );
    if (samples != nullptr) {
        env->ReleaseFloatArrayElements(audioChunk, samples, JNI_ABORT);
    }
    return newString(env, result);
}

JNIEXPORT void JNICALL
Java_com_example_audio_WhisperRecognizer_nativeResetStreaming(JNIEnv*, jobject) {
    if (g_whisperContext) {
        g_whisperContext->resetStreaming();
    }
}

JNIEXPORT jstring JNICALL
Java_com_example_audio_WhisperRecognizer_nativeGetModelInfo(JNIEnv* env, jobject) {
    if (!g_whisperContext) {
        return newString(env, "{\"error\":\"Whisper not initialized\"}");
    }
    return newString(env, g_whisperContext->getModelInfo());
}

JNIEXPORT void JNICALL
Java_com_example_audio_WhisperRecognizer_nativeRelease(JNIEnv*, jobject) {
    g_whisperContext.reset();
}

JNIEXPORT void JNICALL
Java_com_example_audio_WhisperRecognizer_nativeSetParams(
    JNIEnv*,
    jobject,
    jint nThreads,
    jfloat temperature,
    jfloat temperatureInc,
    jint maxTokens,
    jboolean noTimestamps
) {
    if (g_whisperContext) {
        g_whisperContext->setParams(
            nThreads,
            temperature,
            temperatureInc,
            maxTokens,
            noTimestamps == JNI_TRUE
        );
    }
}

}  // extern "C"
