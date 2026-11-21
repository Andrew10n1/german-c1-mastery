cmake_minimum_required(VERSION 3.22.1)
project("whisper_jni" LANGUAGES C CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_CXX_EXTENSIONS OFF)

# Build whisper.cpp as a subproject
set(WHISPER_BUILD_TESTS OFF CACHE BOOL "" FORCE)
set(WHISPER_BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)
set(BUILD_SHARED_LIBS ON CACHE BOOL "" FORCE)

add_subdirectory(
    "${CMAKE_CURRENT_SOURCE_DIR}/whisper.cpp"
    "${CMAKE_CURRENT_BINARY_DIR}/whisper"
)

find_library(log-lib log)

# The whisper library target is created by the subproject
# It's called "whisper" and produces libwhisper.so
add_library(whisper_jni SHARED
    whisper_jni.cpp
    WhisperContext.cpp
)

target_include_directories(whisper_jni PRIVATE
    "${CMAKE_CURRENT_SOURCE_DIR}/include"
    "${CMAKE_CURRENT_SOURCE_DIR}/whisper.cpp/include"
)

target_link_libraries(whisper_jni PRIVATE
    whisper
    ${log-lib}
    android
)

target_compile_options(whisper_jni PRIVATE
    -Wall
    -Wextra
    -Wno-unused-parameter
    -fexceptions
    -frtti
)
