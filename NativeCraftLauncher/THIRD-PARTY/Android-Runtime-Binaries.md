# Android runtime binary provenance

NativeCraft's ARM64 debug build temporarily reuses two Android ARM64 runtime binaries from PojavLauncher so the vanilla Minecraft 26.3 runtime can resolve its standard LWJGL library names while NativeCraft's own replacements are developed.

Source repository: https://github.com/PojavLauncherTeam/PojavLauncher
Pinned revision: `b12ad048157b3aa255d078c235dd4571e1900309`

| Packaged file | Upstream path | Git blob SHA-1 |
|---|---|---|
| `libfreetype.so` | `app_pojavlauncher/src/main/jniLibs/arm64-v8a/libfreetype.so` | `4b463d9f4e1604d2f8207ca13f2736f0afdaa379` |
| `libopenal.so` | `app_pojavlauncher/src/main/jniLibs/arm64-v8a/libopenal.so` | `f66c4ff7ba68608473caf12a88689fe989e6716c` |

CI verifies these blob hashes after download. The files are not copied from Pojav's application code; only the Android shared libraries are reused.

Relevant component license texts are included alongside this notice:
- FreeType: `FreeType-FTL.txt`
- OpenAL Soft: `OpenAL-Soft-LGPL.txt`

These are provisional runtime dependencies. Replacing them with reproducible NativeCraft-owned Android builds remains planned work.
