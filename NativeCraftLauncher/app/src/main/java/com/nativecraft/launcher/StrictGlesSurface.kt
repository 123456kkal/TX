package com.nativecraft.launcher

import android.content.Context
import android.opengl.GLSurfaceView
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.GLES32
import android.util.Log
import javax.microedition.khronos.egl.EGLConfig as LegacyEglConfig
import javax.microedition.khronos.opengles.GL10

/** Requests an actual EGL OpenGL ES 3.2 context. No fallback context is accepted. */
class StrictGlesSurface(context: Context, private val report: (String) -> Unit) : GLSurfaceView(context) {
    init {
        setEGLConfigChooser(8, 8, 8, 8, 24, 8)
        setEGLContextFactory(StrictContextFactory())
        setRenderer(object : Renderer {
            override fun onSurfaceCreated(gl: GL10?, config: LegacyEglConfig?) {
                val version = GLES32.glGetString(GLES32.GL_VERSION) ?: "unknown"
                val renderer = GLES32.glGetString(GLES32.GL_RENDERER) ?: "unknown"
                val vendor = GLES32.glGetString(GLES32.GL_VENDOR) ?: "unknown"
                val major = IntArray(1)
                val minor = IntArray(1)
                GLES32.glGetIntegerv(GLES32.GL_MAJOR_VERSION, major, 0)
                GLES32.glGetIntegerv(GLES32.GL_MINOR_VERSION, minor, 0)
                val ok = major[0] > 3 || (major[0] == 3 && minor[0] >= 2)
                val message = if (ok) {
                    "原生 GLES ${major[0]}.${minor[0]} 已创建\n$renderer\n$vendor\n$version"
                } else {
                    "拒绝启动：实际上下文低于 GLES 3.2\n$version"
                }
                Log.i("NativeCraftGLES", message)
                report(message)
            }
            override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
                GLES32.glViewport(0, 0, width, height)
            }
            override fun onDrawFrame(gl: GL10?) {
                GLES32.glClearColor(0.035f, 0.055f, 0.09f, 1f)
                GLES32.glClear(GLES32.GL_COLOR_BUFFER_BIT or GLES32.GL_DEPTH_BUFFER_BIT)
            }
        })
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    private class StrictContextFactory : EGLContextFactory {
        override fun createContext(display: EGLDisplay?, config: EGLConfig?): EGLContext {
            require(display != null && config != null) { "EGL display/config unavailable" }
            val extensions = EGL14.eglQueryString(display, EGL14.EGL_EXTENSIONS) ?: ""
            check(extensions.split(' ').contains("EGL_KHR_create_context")) {
                "Driver lacks EGL_KHR_create_context; cannot request exact ES 3.2"
            }
            val attrs = intArrayOf(
                EGL_CONTEXT_MAJOR_VERSION_KHR, 3,
                EGL_CONTEXT_MINOR_VERSION_KHR, 2,
                EGL14.EGL_NONE
            )
            val ctx = EGL14.eglCreateContext(display, config, EGL14.EGL_NO_CONTEXT, attrs, 0)
            check(ctx != null && ctx != EGL14.EGL_NO_CONTEXT) {
                "eglCreateContext(ES 3.2) failed: 0x${Integer.toHexString(EGL14.eglGetError())}"
            }
            return ctx
        }
        override fun destroyContext(display: EGLDisplay?, context: EGLContext?) {
            if (display != null && context != null) EGL14.eglDestroyContext(display, context)
        }
        companion object {
            private const val EGL_CONTEXT_MAJOR_VERSION_KHR = 0x3098
            private const val EGL_CONTEXT_MINOR_VERSION_KHR = 0x30FB
        }
    }
}
