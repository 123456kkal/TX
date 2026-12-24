# NativeCraft Launcher

Independent Android launcher and Minecraft Java runtime for ARM64 devices.

## Target
- Minecraft Java Edition 26.3, vanilla first (Fabric is deliberately deferred).
- Android ARM64 / Mali devices.
- SDL 3.4.14, LWJGL 3.4.3, EGL and a strict OpenGL ES 3.2 context.
- No GL4ES or MobileGlues fallback. If exact ES 3.2 cannot be created, report failure.

## Implemented source milestones
1. Independent Android application shell and strict EGL ES 3.2 context request.
2. GLES-Mod native GL compatibility backend imported under LGPL-3.0-or-later.
3. SDL 3.4.14 Android source integration and SDL game-surface test host.
4. Version-checked SDL Android hidden-context/visible-window sharing patch.
5. LWJGL 3.4.3 Android ARM64 native build definitions for core, STB, OpenGL and VMA.
6. LWJGL Java bindings for core, SDL, OpenGL, STB and VMA.
7. Static ARM64 libffi 3.8.0 build for LWJGL 3.4.3 callbacks.
8. SDL-to-LWJGL FunctionProvider bridge: on the SDL render thread, LWJGL resolves GL symbols through SDL_GL_GetProcAddress and attempts GL capability initialization against the current GLES context.
9. JNI memory allocation smoke test and APK library-presence verification.

## Not yet complete
This is not yet a playable Minecraft build. The OpenJDK 25 Android runtime, Minecraft 26.3 version/library/asset installer, exact Minecraft LWJGL Java artifact integration, runtime GL function-provider handshake, RenderPearl compatibility validation, authentication, and multitouch virtual-control overlay remain to be completed and tested.

The SDL/GLES activity is an integration test, not a claim that Minecraft has launched. A successful native library build does not prove RenderPearl compatibility or a successful game session.

## Build
Requires JDK 17, Android SDK 35, NDK 27.2.12479018 and CMake 3.22.1. CI builds libffi for Android ARM64 before CMake.

The Git submodules must be checked out recursively. CI uploads an ARM64 debug APK only after all expected native libraries are present.

## Source layout
- `app`: Android shell, EGL probe, SDL activity and status UI.
- `native/`: GLES compatibility backend.
- `app/src/main/cpp/`: Android NDK build, LWJGL modules and SDL test host.
- `external/SDL`: SDL 3.4.14.
- `external/lwjgl3`: LWJGL 3.4.3.

## Third-party licensing
- GLES-Mod: LGPL-3.0-or-later; see `THIRD-PARTY/GLES-Mod-LICENSE`.
- SDL: zlib license; see the pinned SDL submodule.
- LWJGL: BSD 3-Clause; see `THIRD-PARTY/LWJGL-LICENSE.md`.
