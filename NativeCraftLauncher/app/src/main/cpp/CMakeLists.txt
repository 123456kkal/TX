cmake_minimum_required(VERSION 3.22.1)
project(nativecraft_runtime C CXX)

# SDL 3.4.14 is pinned as a git submodule under external/SDL.
set(SDL_SHARED ON CACHE BOOL "" FORCE)
set(SDL_STATIC OFF CACHE BOOL "" FORCE)
set(SDL_TESTS OFF CACHE BOOL "" FORCE)
set(SDL_TEST_LIBRARY OFF CACHE BOOL "" FORCE)
set(SDL_EXAMPLES OFF CACHE BOOL "" FORCE)
set(SDL_INSTALL OFF CACHE BOOL "" FORCE)
set(SDL_VIDEO ON CACHE BOOL "" FORCE)
set(SDL_OPENGLES ON CACHE BOOL "" FORCE)
set(SDL_OPENGL OFF CACHE BOOL "" FORCE)
set(SDL_AUDIO ON CACHE BOOL "" FORCE)
set(SDL_JOYSTICK ON CACHE BOOL "" FORCE)
set(SDL_HAPTIC ON CACHE BOOL "" FORCE)
set(SDL_HIDAPI OFF CACHE BOOL "" FORCE)
add_subdirectory(../../../../external/SDL SDL-build)

add_library(gl_gles SHARED
    ../../../../native/src/core.c
    ../../../../native/src/custom.c
    ../../../../native/src/enum.c
    ../../../../native/src/generated_forwarders.c
    ../../../../native/src/probe.c
    ../../../../native/src/shader.c
)
target_include_directories(gl_gles PRIVATE
    ../../../../native/include
    ../../../../native/src
)
target_compile_features(gl_gles PRIVATE c_std_11)
target_compile_definitions(gl_gles PRIVATE _GNU_SOURCE)
target_compile_options(gl_gles PRIVATE -O2 -fno-strict-aliasing -fPIC -Wall -Wextra -Wno-unused-parameter)
target_link_libraries(gl_gles PRIVATE dl log m)
set_target_properties(gl_gles PROPERTIES OUTPUT_NAME "gl_gles" C_VISIBILITY_PRESET default)

add_library(nativecraft_game SHARED nativecraft_game.c)
target_compile_features(nativecraft_game PRIVATE c_std_11)
target_compile_options(nativecraft_game PRIVATE -O2 -Wall -Wextra)
target_link_libraries(nativecraft_game PRIVATE SDL3::SDL3-shared dl log android)
set_target_properties(nativecraft_game PROPERTIES OUTPUT_NAME "nativecraft_game")

# LWJGL 3.4.3 Android ARM64 native modules. LWJGL 3.4.x Upcalls require libffi;
# CI builds the static Android libffi and passes its exact path to CMake.
set(LWJGL_ROOT ${CMAKE_CURRENT_SOURCE_DIR}/../../../../external/lwjgl3/modules/lwjgl)
set(LWJGL_CORE ${LWJGL_ROOT}/core)
set(LWJGL_FFI_LIB "$ENV{NATIVECRAFT_FFI_LIB}")
if(NOT EXISTS "${LWJGL_FFI_LIB}")
    message(FATAL_ERROR "NATIVECRAFT_FFI_LIB must point to the Android ARM64 static libffi.a")
endif()

set(LWJGL_COMMON_INCLUDES
    ${LWJGL_CORE}/src/main/c
    ${LWJGL_CORE}/src/main/c/libffi
    ${LWJGL_CORE}/src/main/c/libffi/aarch64
    ${LWJGL_CORE}/src/main/c/linux
)

# Core: use the upstream generated source set, excluding liburing (not available on Android).
file(GLOB LWJGL_CORE_SOURCES CONFIGURE_DEPENDS
    ${LWJGL_CORE}/src/main/c/*.c
    ${LWJGL_CORE}/src/generated/c/*.c
    ${LWJGL_CORE}/src/generated/c/linux/*.c
)
list(FILTER LWJGL_CORE_SOURCES EXCLUDE REGEX "liburing")
add_library(lwjgl SHARED ${LWJGL_CORE_SOURCES})
target_include_directories(lwjgl PRIVATE ${LWJGL_COMMON_INCLUDES})
target_compile_definitions(lwjgl PRIVATE LWJGL_LINUX LWJGL_arm64)
target_compile_features(lwjgl PRIVATE c_std_11)
target_compile_options(lwjgl PRIVATE -O2 -fPIC -fno-strict-aliasing -Wno-unused-parameter)
target_link_libraries(lwjgl PRIVATE ${LWJGL_FFI_LIB} dl log m)
set_target_properties(lwjgl PROPERTIES OUTPUT_NAME "lwjgl" C_VISIBILITY_PRESET default)

# STB image/font helpers used by Minecraft and its resource pipeline.
set(LWJGL_STB ${LWJGL_ROOT}/stb)
file(GLOB LWJGL_STB_SOURCES CONFIGURE_DEPENDS ${LWJGL_STB}/src/generated/c/*.c)
add_library(lwjgl_stb SHARED ${LWJGL_STB_SOURCES})
target_include_directories(lwjgl_stb PRIVATE ${LWJGL_STB}/src/main/c ${LWJGL_COMMON_INCLUDES})
target_compile_definitions(lwjgl_stb PRIVATE LWJGL_LINUX LWJGL_arm64)
target_compile_features(lwjgl_stb PRIVATE c_std_11)
target_compile_options(lwjgl_stb PRIVATE -O2 -fPIC -Wno-unused-parameter)
target_link_libraries(lwjgl_stb PRIVATE dl log m)
set_target_properties(lwjgl_stb PROPERTIES OUTPUT_NAME "lwjgl_stb" C_VISIBILITY_PRESET default)

# OpenGL JNI module: omit platform-specific WGL/GLX entrypoints; GLES symbols are
# resolved dynamically by SDL/our GL compatibility shim at runtime.
set(LWJGL_OPENGL ${LWJGL_ROOT}/opengl)
file(GLOB LWJGL_OPENGL_SOURCES CONFIGURE_DEPENDS ${LWJGL_OPENGL}/src/generated/c/*.c)
list(FILTER LWJGL_OPENGL_SOURCES EXCLUDE REGEX "(_WGL|_GLX)[A-Za-z0-9_]*\\.c$|_opengl_(WGL|GLX)\\.c$")
add_library(lwjgl_opengl SHARED ${LWJGL_OPENGL_SOURCES})
target_include_directories(lwjgl_opengl PRIVATE ${LWJGL_OPENGL}/src/main/c ${LWJGL_COMMON_INCLUDES})
target_compile_definitions(lwjgl_opengl PRIVATE LWJGL_LINUX LWJGL_arm64)
target_compile_features(lwjgl_opengl PRIVATE c_std_11)
target_compile_options(lwjgl_opengl PRIVATE -O2 -fPIC -Wno-unused-parameter)
target_link_libraries(lwjgl_opengl PRIVATE dl log m)
set_target_properties(lwjgl_opengl PROPERTIES OUTPUT_NAME "lwjgl_opengl" C_VISIBILITY_PRESET default)

# Vulkan Memory Allocator binding is packaged because the 26.3 runtime metadata
# may reference it even when NativeCraft selects the OpenGL backend.
set(LWJGL_VMA ${LWJGL_ROOT}/vma)
set(LWJGL_VULKAN ${LWJGL_ROOT}/vulkan)
file(GLOB LWJGL_VMA_SOURCES CONFIGURE_DEPENDS ${LWJGL_VMA}/src/generated/c/*.cpp)
add_library(lwjgl_vma SHARED ${LWJGL_VMA_SOURCES})
target_include_directories(lwjgl_vma PRIVATE
    ${LWJGL_VMA}/src/main/c
    ${LWJGL_VULKAN}/src/main/c
    ${LWJGL_COMMON_INCLUDES}
)
target_compile_definitions(lwjgl_vma PRIVATE LWJGL_LINUX LWJGL_arm64)
target_compile_features(lwjgl_vma PRIVATE cxx_std_17)
target_compile_options(lwjgl_vma PRIVATE -O2 -fPIC -Wno-unused-parameter)
target_link_libraries(lwjgl_vma PRIVATE dl log m)
set_target_properties(lwjgl_vma PROPERTIES OUTPUT_NAME "lwjgl_vma" CXX_VISIBILITY_PRESET default)

# SPNG is the PNG codec used by LWJGL 3.4.3; source and JNI glue are in LWJGL.
set(LWJGL_SPNG ${LWJGL_ROOT}/spng)
add_library(lwjgl_spng SHARED
    ${LWJGL_SPNG}/src/main/c/spng.c
    ${LWJGL_SPNG}/src/generated/c/org_lwjgl_util_spng_LibSPNG.c
    ${LWJGL_SPNG}/src/generated/c/org_lwjgl_util_spng_SPNG.c
)
target_include_directories(lwjgl_spng PRIVATE ${LWJGL_SPNG}/src/main/c ${LWJGL_COMMON_INCLUDES})
target_compile_definitions(lwjgl_spng PRIVATE LWJGL_LINUX LWJGL_arm64)
target_compile_features(lwjgl_spng PRIVATE c_std_11)
target_compile_options(lwjgl_spng PRIVATE -O2 -fPIC -Wno-unused-parameter)
target_link_libraries(lwjgl_spng PRIVATE z dl log m)
set_target_properties(lwjgl_spng PROPERTIES OUTPUT_NAME "lwjgl_spng" C_VISIBILITY_PRESET default)
