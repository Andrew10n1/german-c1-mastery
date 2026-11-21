#!/bin/bash
# Download and build whisper.cpp for Android
# Run this script from the app/src/main/cpp directory

set -e

WHISPER_VERSION="v1.5.4"
WHISPER_DIR="whisper.cpp"
BUILD_DIR="whisper_build"

echo "=== Downloading whisper.cpp ${WHISPER_VERSION} ==="

# Download whisper.cpp
if [ ! -d "${WHISPER_DIR}" ]; then
    git clone --branch ${WHISPER_VERSION} --depth 1 https://github.com/ggerganov/whisper.cpp.git ${WHISPER_DIR}
else
    echo "whisper.cpp already exists, skipping clone"
fi

cd ${WHISPER_DIR}

# Apply Android-specific patches if needed
echo "=== Configuring whisper.cpp for Android ==="

# Create build directory
mkdir -p ../${BUILD_DIR}
cd ../${BUILD_DIR}

# Configure with CMake for Android
# Note: This assumes you have Android NDK in PATH or ANDROID_NDK_HOME set
cmake ../${WHISPER_DIR} \
    -DCMAKE_TOOLCHAIN_FILE=${ANDROID_NDK_HOME}/build/cmake/android.toolchain.cmake \
    -DANDROID_ABI=arm64-v8a \
    -DANDROID_PLATFORM=android-24 \
    -DWHISPER_BUILD_TESTS=OFF \
    -DWHISPER_BUILD_EXAMPLES=OFF \
    -DGGML_OPENMP=OFF \
    -DGGML_CUDA=OFF \
    -DGGML_METAL=OFF \
    -DGGML_VULKAN=OFF \
    -DCMAKE_BUILD_TYPE=Release

# Build
echo "=== Building whisper.cpp ==="
cmake --build . --config Release --parallel $(nproc)

echo "=== Build complete ==="
echo "Libraries built in: $(pwd)"
ls -la src/libwhisper.a ggml/src/libggml*.a 2>/dev/null || true

# Copy libraries to jniLibs for easy access
mkdir -p ../../jniLibs/arm64-v8a
cp src/libwhisper.a ../../jniLibs/arm64-v8a/ 2>/dev/null || true
cp ggml/src/libggml.a ../../jniLibs/arm64-v8a/ 2>/dev/null || true
cp ggml/src/libggml-base.a ../../jniLibs/arm64-v8a/ 2>/dev/null || true
cp ggml/src/libggml-cpu.a ../../jniLibs/arm64-v8a/ 2>/dev/null || true

echo "=== Done ==="