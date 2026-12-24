package com.nativecraft.launcher

import android.content.Context
import org.lwjgl.system.MemoryUtil

/** Loads the Android ARM64 LWJGL JNI modules and exercises a real core JNI allocation. */
object LwjglNativeSmoke {
    fun verify(context: Context): String {
        val nativeDir = context.applicationInfo.nativeLibraryDir
        System.setProperty("org.lwjgl.librarypath", nativeDir)
        val libraries = listOf(
            "SDL3",
            "lwjgl", "lwjgl_opengl", "lwjgl_stb", "lwjgl_vma", "lwjgl_spng",
            "freetype", "openal", "shaderc", "spirv-cross"
        )
        for (library in libraries) {
            System.load("$nativeDir/lib$library.so")
        }
        val bindingClasses = listOf(
            "org.lwjgl.sdl.SDL",
            "org.lwjgl.util.freetype.FreeType",
            "org.lwjgl.openal.AL",
            "org.lwjgl.util.shaderc.Shaderc",
            "org.lwjgl.util.spvc.Spvc",
            "org.lwjgl.util.spng.SPNG",
            "org.lwjgl.stb.STBImage"
        )
        for (className in bindingClasses) Class.forName(className)
        val memory = MemoryUtil.memAlloc(64)
        try {
            memory.putInt(0x4E43544C)
            memory.flip()
            check(memory.int == 0x4E43544C) { "LWJGL native memory round-trip failed" }
        } finally {
            MemoryUtil.memFree(memory)
        }
        return "LWJGL 3.4.3 JNI OK\nLoaded: ${libraries.joinToString()}\nLWJGL bindings initialized; MemoryUtil allocate/free passed"
    }
}
