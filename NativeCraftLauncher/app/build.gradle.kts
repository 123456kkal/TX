plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.nativecraft.launcher"
    compileSdk = 35
    ndkVersion = "27.2.12479018"
    defaultConfig {
        applicationId = "com.nativecraft.launcher"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.5.0-lwjgl-full"
        ndk { abiFilters += listOf("arm64-v8a") }
    }
    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
            arguments += listOf("-DANDROID_STL=c++_shared")
        }
    }
    buildTypes { release { isMinifyEnabled = false } }
    packaging { jniLibs { useLegacyPackaging = true } }
    sourceSets {
        getByName("main") {
            java.srcDir("../external/SDL/android-project/app/src/main/java")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation("org.lwjgl:lwjgl:3.4.3")
    implementation("org.lwjgl:lwjgl-sdl:3.4.3")
    implementation("org.lwjgl:lwjgl-opengl:3.4.3")
    implementation("org.lwjgl:lwjgl-stb:3.4.3")
    implementation("org.lwjgl:lwjgl-vma:3.4.3")
    implementation("org.lwjgl:lwjgl-freetype:3.4.3")
    implementation("org.lwjgl:lwjgl-jemalloc:3.4.3")
    implementation("org.lwjgl:lwjgl-openal:3.4.3")
    implementation("org.lwjgl:lwjgl-shaderc:3.4.3")
    implementation("org.lwjgl:lwjgl-spng:3.4.3")
    implementation("org.lwjgl:lwjgl-spvc:3.4.3")
    implementation("org.lwjgl:lwjgl-vulkan:3.4.3")
}
