#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
WHISPER_VERSION="v1.5.4"
WHISPER_DIR="${SCRIPT_DIR}/whisper.cpp"
BUILD_DIR="${SCRIPT_DIR}/whisper_build"

if [[ -z "${ANDROID_NDK_HOME:-}" ]]; then
    echo "Set ANDROID_NDK_HOME to the installed Android NDK directory." >&2
    exit 1
fi

if ! command -v cmake >/dev/null 2>&1 || ! command -v ninja >/dev/null 2>&1; then
    echo "CMake 3.22.1 and Ninja must be available on PATH." >&2
    exit 1
fi

if [[ ! -d "${WHISPER_DIR}/.git" ]]; then
    git clone --branch "${WHISPER_VERSION}" --depth 1 \
        https://github.com/ggerganov/whisper.cpp.git "${WHISPER_DIR}"
fi

cmake -S "${WHISPER_DIR}" -B "${BUILD_DIR}" -G Ninja \
    -DCMAKE_TOOLCHAIN_FILE="${ANDROID_NDK_HOME}/build/cmake/android.toolchain.cmake" \
    -DANDROID_ABI=arm64-v8a \
    -DANDROID_PLATFORM=android-24 \
    -DWHISPER_BUILD_TESTS=OFF \
    -DWHISPER_BUILD_EXAMPLES=OFF \
    -DBUILD_SHARED_LIBS=OFF \
    -DGGML_OPENMP=OFF \
    -DGGML_CUDA=OFF \
    -DGGML_METAL=OFF \
    -DGGML_VULKAN=OFF \
    -DCMAKE_BUILD_TYPE=Release

cmake --build "${BUILD_DIR}" --parallel
