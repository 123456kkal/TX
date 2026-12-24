package com.nativecraft.launcher

import org.lwjgl.opengl.GL
import org.lwjgl.opengl.GL11
import org.lwjgl.system.FunctionProvider
import java.nio.ByteBuffer

/**
 * Must run on SDL's render thread after SDL_GL_CreateContext made the GLES context current.
 * All LWJGL GL symbols are resolved through SDL_GL_GetProcAddress, not a second GL loader.
 */
object LwjglGlesProbe {
    @JvmStatic
    external fun nativeGetProcAddress(functionName: ByteBuffer): Long

    @JvmStatic
    fun runOnCurrentContext(): String {
        System.setProperty("org.lwjgl.opengl.explicitInit", "true")
        System.loadLibrary("lwjgl")
        System.loadLibrary("lwjgl_opengl")

        GL.create(FunctionProvider { name -> nativeGetProcAddress(name) })
        try {
            val caps = GL.createCapabilities()
            val version = GL11.glGetString(GL11.GL_VERSION) ?: "unknown"
            val renderer = GL11.glGetString(GL11.GL_RENDERER) ?: "unknown"
            val vendor = GL11.glGetString(GL11.GL_VENDOR) ?: "unknown"

            // Exercise an actual LWJGL -> SDL -> GLES function-pointer call path.
            GL11.glClearColor(0.06f, 0.09f, 0.14f, 1.0f)
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT)

            return "LWJGL OpenGL capabilities created\nVersion: $version\nRenderer: $renderer\nVendor: $vendor\nOpenGL 3.2 capability: ${caps.OpenGL32}"
        } finally {
            GL.setCapabilities(null)
            GL.destroy()
        }
    }
}
