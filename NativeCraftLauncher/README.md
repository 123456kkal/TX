# NativeCraft Launcher

Independent Android launcher and Minecraft Java GLES runtime project.

**Priority:** make Minecraft 26.3 rendering work on ARM64 Android with a real OpenGL ES 3.2 context first; build the launcher UI and installation workflow around that runtime second.

## Current state
This source milestone contains an independently buildable Android application skeleton and a strict EGL ES 3.2 context probe. It does **not** yet launch Minecraft. Java runtime, LWJGL GLES bindings, Minecraft renderer adaptation, Fabric installation, authentication, game downloads and virtual-control injection remain subsequent implementation work.

The app deliberately fails the graphics probe if the driver cannot provide ES 3.2. It does not silently downgrade to ES 3.0, GL4ES or MobileGlues.

## Build
Open this directory in Android Studio or run `gradle :app:assembleDebug`.

Requires JDK 17 and Android SDK 35. CI builds the debug APK and uploads it as an artifact.

## Architecture targets
- `app`: Android shell, EGL surface and diagnostics.
- `runtime`: ARM64 Java runtime lifecycle and process environment (planned).
- `lwjgl-gles`: GLES function provider / LWJGL bridge (planned).
- `minecraft-bridge`: Minecraft 26.3 renderer adaptation (planned).
- `controls`: multitouch virtual keyboard/mouse/controller injection (planned).

An ES 3.2 EGL context and successful clear call prove only that the device can create and use that context. They do not prove Minecraft, LWJGL or Fabric compatibility.
