cmake_minimum_required(VERSION 3.22.1)

project(notifyfilter_llama)

if (CMAKE_BUILD_TYPE STREQUAL "Debug")
    add_compile_options(-O3 -DNDEBUG)
endif()

if (ANDROID)
    # Android 15+ devices may use 16 KB memory pages.
    # Ensure all generated native shared libraries are link-compatible.
    add_link_options(
            "LINKER:-z,max-page-size=16384"
            "LINKER:-z,common-page-size=16384"
    )
endif()

set(LLAMA_BUILD_TESTS OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_TOOLS OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_SERVER OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_COMMON OFF CACHE BOOL "" FORCE)
set(GGML_OPENMP OFF CACHE BOOL "" FORCE)

add_subdirectory(
        ${CMAKE_CURRENT_LIST_DIR}/../../../../third_party/llama.cpp
        ${CMAKE_CURRENT_BINARY_DIR}/llama_build
)

add_library(
        notifyfilter_llama
        SHARED
        notifyfilter_llama_jni.cpp
)

target_include_directories(
        notifyfilter_llama
        PRIVATE
        ${CMAKE_CURRENT_LIST_DIR}/../../../../third_party/llama.cpp/include
)

find_library(
        log-lib
        log
)

target_link_libraries(
        notifyfilter_llama
        llama
        ${log-lib}
)
