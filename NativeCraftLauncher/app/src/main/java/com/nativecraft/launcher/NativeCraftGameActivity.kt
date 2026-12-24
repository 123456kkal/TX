package com.nativecraft.launcher

import org.libsdl.app.SDLActivity

class NativeCraftGameActivity : SDLActivity() {
    override fun getLibraries(): Array<String> = arrayOf("SDL3", "nativecraft_game")

    override fun getArguments(): Array<String> = arrayOf(
        applicationInfo.nativeLibraryDir + "/libgl_gles.so",
        filesDir.absolutePath
    )
}
