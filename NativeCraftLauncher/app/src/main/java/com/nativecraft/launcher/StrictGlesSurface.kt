package com.nativecraft.launcher

import android.content.Context
import android.opengl.GLES32
import android.opengl.GLSurfaceView
import android.util.Log
import javax.microedition.khronos.egl.EGL10
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.egl.EGLContext
import javax.microedition.khronos.egl.EGLDisplay
import javax.microedition.khronos.opengles.GL10

/** Requests an actual EGL OpenGL ES 3.2 context. No fallback context is accepted. */
class StrictGlesSurface(context: Context, private val report: (String) -> Unit) : GLSurfaceView(context) {
    private val appContext = context.applicationContext
    init {
        setEGLConfigChooser(StrictConfigChooser())
        setEGLContextFactory(StrictContextFactory())
        setRenderer(object : Renderer {
            override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
                val version = GLES32.glGetString(GLES32.GL_VERSION) ?: "unknown"
                val renderer = GLES32.glGetString(GLES32.GL_RENDERER) ?: "unknown"
                val vendor = GLES32.glGetString(GLES32.GL_VENDOR) ?: "unknown"
                val major = IntArray(1)
                val minor = IntArray(1)
                GLES32.glGetIntegerv(GLES32.GL_MAJOR_VERSION, major, 0)
                GLES32.glGetIntegerv(GLES32.GL_MINOR_VERSION, minor, 0)
                val ok = major[0] > 3 || (major[0] == 3 && minor[0] >= 2)
                val message = if (ok) {
                    "Native GLES ${major[0]}.${minor[0]} ready\n$renderer\n$vendor\n$version"
                } else {
                    "Rejected: actual context is below GLES 3.2\n$version"
                }
                val shimResult = try {
                    NativeGlesProbe.probe(
                        appContext.applicationInfo.nativeLibraryDir + "/libgl_gles.so",
                        appContext.filesDir.absolutePath
                    )
                } catch (t: Throwable) {
                    "Native GL shim probe failed: ${t.javaClass.simpleName}: ${t.message}"
                }
                val combined = "$message\\n\\n$shimResult"
                Log.i("NativeCraftGLES", combined)
                report(combined)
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

    private class StrictConfigChooser : EGLConfigChooser {
        override fun chooseConfig(egl: EGL10, display: EGLDisplay): EGLConfig {
            val attrs = intArrayOf(
                EGL10.EGL_RED_SIZE, 8,
                EGL10.EGL_GREEN_SIZE, 8,
                EGL10.EGL_BLUE_SIZE, 8,
                EGL10.EGL_ALPHA_SIZE, 8,
                EGL10.EGL_DEPTH_SIZE, 16,
                EGL10.EGL_STENCIL_SIZE, 8,
                EGL10.EGL_RENDERABLE_TYPE, EGL_OPENGL_ES3_BIT_KHR,
                EGL10.EGL_SURFACE_TYPE, EGL10.EGL_WINDOW_BIT,
                EGL10.EGL_NONE
            )
            val count = IntArray(1)
            check(egl.eglChooseConfig(display, attrs, null, 0, count) && count[0] > 0) {
                "No EGL config supports the OpenGL ES 3.x renderable bit"
            }
            val configs = arrayOfNulls<EGLConfig>(count[0])
            check(egl.eglChooseConfig(display, attrs, configs, configs.size, count)) {
                "eglChooseConfig failed: 0x${Integer.toHexString(egl.eglGetError())}"
            }
            return configs.firstOrNull { it != null }
                ?: error("EGL returned no usable ES 3 config")
        }
        companion object { private const val EGL_OPENGL_ES3_BIT_KHR = 0x0040 }
    }

    private class StrictContextFactory : EGLContextFactory {
        override fun createContext(egl: EGL10, display: EGLDisplay, config: EGLConfig): EGLContext {
            val extensions = egl.eglQueryString(display, EGL10.EGL_EXTENSIONS) ?: ""
            check(extensions.split(' ').contains("EGL_KHR_create_context")) {
                "Driver lacks EGL_KHR_create_context; exact ES 3.2 request unavailable"
            }
            val attrs = intArrayOf(
                EGL_CONTEXT_MAJOR_VERSION_KHR, 3,
                EGL_CONTEXT_MINOR_VERSION_KHR, 2,
                EGL10.EGL_NONE
            )
            val ctx = egl.eglCreateContext(display, config, EGL10.EGL_NO_CONTEXT, attrs)
            check(ctx != null && ctx != EGL10.EGL_NO_CONTEXT) {
                "eglCreateContext(ES 3.2) failed: 0x${Integer.toHexString(egl.eglGetError())}"
            }
            return ctx
        }
        override fun destroyContext(egl: EGL10, display: EGLDisplay, context: EGLContext) {
            egl.eglDestroyContext(display, context)
        }
        companion object {
            private const val EGL_CONTEXT_MAJOR_VERSION_KHR = 0x3098
            private const val EGL_CONTEXT_MINOR_VERSION_KHR = 0x30FB
        }
    }
}
