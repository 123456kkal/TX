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

add_library(nativecraft_probe SHARED nativecraft_probe.c)
target_compile_features(nativecraft_probe PRIVATE c_std_11)
target_compile_options(nativecraft_probe PRIVATE -O2 -Wall -Wextra)
target_link_libraries(nativecraft_probe PRIVATE dl log)

add_library(nativecraft_game SHARED nativecraft_game.c)
target_compile_features(nativecraft_game PRIVATE c_std_11)
target_compile_options(nativecraft_game PRIVATE -O2 -Wall -Wextra)
target_link_libraries(nativecraft_game PRIVATE SDL3::SDL3-shared dl log android)
set_target_properties(nativecraft_game PROPERTIES OUTPUT_NAME "nativecraft_game")

# LWJGL 3.4.3 core JNI bridge. Java-side LWJGL modules are supplied by the
# official Minecraft 26.3 version manifest; this is the Android ARM64 native core.
set(LWJGL_CORE ${CMAKE_CURRENT_SOURCE_DIR}/../../../../external/lwjgl3/modules/lwjgl/core)
add_library(lwjgl SHARED
    ${LWJGL_CORE}/src/main/c/common_tools.c
    ${LWJGL_CORE}/src/main/c/org_lwjgl_system_MemoryUtil.c
    ${LWJGL_CORE}/src/main/c/org_lwjgl_system_SharedLibraryUtil.c
    ${LWJGL_CORE}/src/main/c/org_lwjgl_system_ThreadLocalUtil.c
    ${LWJGL_CORE}/src/generated/c/org_lwjgl_system_JNI.c
    ${LWJGL_CORE}/src/generated/c/org_lwjgl_system_MemoryAccessJNI.c
    ${LWJGL_CORE}/src/generated/c/org_lwjgl_system_jni_JNINativeInterface.c
    ${LWJGL_CORE}/src/generated/c/org_lwjgl_system_libc_LibCErrno.c
    ${LWJGL_CORE}/src/generated/c/org_lwjgl_system_libc_LibCLocale.c
    ${LWJGL_CORE}/src/generated/c/org_lwjgl_system_libc_LibCStdio.c
    ${LWJGL_CORE}/src/generated/c/org_lwjgl_system_libc_LibCStdlib.c
    ${LWJGL_CORE}/src/generated/c/org_lwjgl_system_libc_LibCString.c
    ${LWJGL_CORE}/src/generated/c/linux/org_lwjgl_system_linux_DynamicLinkLoader.c
)
target_include_directories(lwjgl PRIVATE
    ${LWJGL_CORE}/src/main/c
    ${LWJGL_CORE}/src/main/c/linux
)
target_compile_definitions(lwjgl PRIVATE LWJGL_LINUX)
target_compile_features(lwjgl PRIVATE c_std_11)
target_compile_options(lwjgl PRIVATE -O2 -fPIC -fno-strict-aliasing -Wno-unused-parameter)
target_link_libraries(lwjgl PRIVATE dl log m)
set_target_properties(lwjgl PROPERTIES OUTPUT_NAME "lwjgl" C_VISIBILITY_PRESET default)
