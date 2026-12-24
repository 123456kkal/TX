package com.nativecraft.launcher

object NativeGlesProbe {
    init { System.loadLibrary("nativecraft_probe") }
    external fun probe(libraryPath: String, filesDirectory: String): String
}
