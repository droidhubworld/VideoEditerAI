cmake_minimum_required(VERSION 3.18)
project(whisper_jni C CXX)

set(CMAKE_C_STANDARD 11)
set(CMAKE_CXX_STANDARD 17)
set(WH ${CMAKE_CURRENT_SOURCE_DIR}/third_party/whisper.cpp)

# Sirf CPU backend (phone par GPU backend nahi); sab static lib me
set(BUILD_SHARED_LIBS OFF CACHE BOOL "" FORCE)
set(GGML_OPENMP OFF CACHE BOOL "" FORCE)
set(GGML_NATIVE OFF CACHE BOOL "" FORCE)
set(GGML_BUILD_TESTS OFF CACHE BOOL "" FORCE)
set(GGML_BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)
add_subdirectory(${WH}/ggml ggml)

file(GLOB WHISPER_EXTRA ${WH}/src/aneforge/*.cpp)
add_library(whisper_jni SHARED ${WH}/src/whisper.cpp ${WHISPER_EXTRA} whisper_jni.c)
target_include_directories(whisper_jni PRIVATE ${WH}/include ${WH}/src ${WH}/ggml/include)
target_compile_definitions(whisper_jni PRIVATE GGML_USE_CPU WHISPER_VERSION="1.9.6")
target_compile_options(whisper_jni PRIVATE -O3 -ffunction-sections -fdata-sections -fvisibility=hidden)
target_link_options(whisper_jni PRIVATE -Wl,--gc-sections -Wl,--exclude-libs,ALL)
find_library(LOG_LIB log)
target_link_libraries(whisper_jni ${LOG_LIB} android ggml)
