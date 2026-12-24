# NativeCraft Launcher

Independent Android launcher and Minecraft Java runtime for ARM64 devices.

## Target
- Minecraft Java Edition 26.3, vanilla first (Fabric is deliberately deferred).
- Android ARM64 / Mali devices.
- SDL 3.4.14, LWJGL 3.4.3, EGL and a strict OpenGL ES 3.2 context.
- No GL4ES or MobileGlues fallback. If exact ES 3.2 cannot be created, report failure.

## Implemented source milestones
1. Independent Android application shell and strict EGL ES 3.2 context request.
2. GLES-Mod native GL compatibility backend imported under LGPL-3.0-or-later. It exports the desktop GL entrypoints expected by LWJGL and converts desktop GLSL toward GLSL ES 3.20.
3. JNI smoke-test bridge that loads `libgl_gles.so` while an EGL context is current and queries GL strings through the shim.
4. SDL 3.4.14 pinned as a source submodule, with official SDL Android Java glue compiled into the app.
5. SDL game-surface test activity. It requests an ES 3.2 context, sets `SDL_OPENGL_LIBRARY` to the GLES shim and resolves GL calls through SDL's GL function provider.\n6. Version-checked SDL Android patch: RenderPearl's hidden GL context window and visible game window share Android's single native Surface/EGLSurface with reference-counted lifetime.
7. LWJGL 3.4.3 source pinned as a submodule; CMake now builds an Android ARM64 `liblwjgl.so` core JNI library.

## Not yet complete
This is not yet a playable Minecraft build. The OpenJDK 25 Android runtime, Minecraft 26.3 version/library/asset installer, LWJGL Java classpath integration, full LWJGL native coverage, RenderPearl compatibility validation, authentication, and multitouch virtual-control overlay remain to be completed and tested.

The SDL/GLES activity is an integration test, not a claim that Minecraft has launched. It now exercises the Android single-Surface window-sharing path needed by RenderPearl. CI validates the ARM64 native libraries before packaging the debug APK. A successful GL shim call does not prove RenderPearl compatibility.

## Build
Requires JDK 17, Android SDK 35, NDK 27.2.12479018 and CMake 3.22.1.

```bash
gradle :app:assembleDebug
```

The Git submodules must be checked out recursively. CI builds an ARM64 debug APK and checks that SDL3, LWJGL core, the GLES shim, and the SDL test host are packaged.

## Source layout
- `app`: Android shell, EGL probe, SDL activity and status UI.
- `native/`: GLES compatibility backend.
- `app/src/main/cpp/`: Android NDK build, LWJGL core and SDL test host.
- `external/SDL`: SDL 3.4.14.
- `external/lwjgl3`: LWJGL 3.4.3.

## Third-party licensing
- GLES-Mod: LGPL-3.0-or-later; see `THIRD-PARTY/GLES-Mod-LICENSE`.
- SDL: zlib license; see the pinned SDL submodule.
- LWJGL: BSD 3-Clause; see `THIRD-PARTY/LWJGL-LICENSE.md`.
