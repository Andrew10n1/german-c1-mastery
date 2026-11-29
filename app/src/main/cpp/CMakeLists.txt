cmake_minimum_required(VERSION 3.22.1)
project("whisper_jni" LANGUAGES C CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_CXX_EXTENSIONS OFF)

# 16-KB page-size support (Play requirement for targetSdk 35+; this app
# targets 36). Android 15+ devices can use a 16-KB kernel page size, and
# native libraries whose ELF LOAD segments are not 16-KB aligned fail to
# load there. Force 16-KB segment alignment for every native target in this
# build, regardless of the NDK version in use (NDK r27+ already defaults to
# this; the flag makes it explicit and covers older NDKs). Must stay before
# add_subdirectory so the whisper subproject inherits it.
# 29 Nov 2026 (gap S6 — Play launch requirements).
add_link_options("-Wl,-z,max-page-size=16384")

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
