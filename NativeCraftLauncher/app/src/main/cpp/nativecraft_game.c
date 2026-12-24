#include <SDL3/SDL.h>
#include <SDL3/SDL_main.h>
#include <SDL3/SDL_system.h>
#include <jni.h>
#include <stdint.h>
#include <android/log.h>
#include <dlfcn.h>
#include <stdio.h>
#include <stdbool.h>
#include <stdlib.h>
#include <sys/stat.h>

#define TAG "NativeCraftSDL"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, TAG, __VA_ARGS__)

/* LWJGL's FunctionProvider delegates every GL lookup to SDL, guaranteeing that
 * LWJGL and SDL use the exact same GL library and current context. */
JNIEXPORT jlong JNICALL
Java_com_nativecraft_launcher_LwjglGlesProbe_nativeGetProcAddress(
        JNIEnv *env, jclass clazz, jobject function_name) {
    (void) clazz;
    const char *name = (const char *)(*env)->GetDirectBufferAddress(env, function_name);
    if (name == NULL) return 0;
    return (jlong)(uintptr_t)SDL_GL_GetProcAddress(name);
}

static bool run_lwjgl_gl_probe(void) {
    JNIEnv *env = (JNIEnv *)SDL_GetAndroidJNIEnv();
    jobject activity = (jobject)SDL_GetAndroidActivity();
    if (env == NULL || activity == NULL) {
        LOGE("Cannot obtain Android JNI environment/activity for LWJGL probe");
        return false;
    }

    jclass activity_class = (*env)->GetObjectClass(env, activity);
    jmethodID get_loader = (*env)->GetMethodID(
        env, activity_class, "getClassLoader", "()Ljava/lang/ClassLoader;");
    jobject loader = get_loader ? (*env)->CallObjectMethod(env, activity, get_loader) : NULL;
    jclass loader_class = (*env)->FindClass(env, "java/lang/ClassLoader");
    jmethodID load_class = loader_class ? (*env)->GetMethodID(
        env, loader_class, "loadClass", "(Ljava/lang/String;)Ljava/lang/Class;") : NULL;
    jstring class_name = (*env)->NewStringUTF(env, "com.nativecraft.launcher.LwjglGlesProbe");
    jclass probe_class = (loader && load_class && class_name)
        ? (jclass)(*env)->CallObjectMethod(env, loader, load_class, class_name) : NULL;

    bool ok = false;
    if (!(*env)->ExceptionCheck(env) && probe_class != NULL) {
        jmethodID run = (*env)->GetStaticMethodID(
            env, probe_class, "runOnCurrentContext", "()Ljava/lang/String;");
        jstring result = run ? (jstring)(*env)->CallStaticObjectMethod(env, probe_class, run) : NULL;
        if (!(*env)->ExceptionCheck(env) && result != NULL) {
            const char *message = (*env)->GetStringUTFChars(env, result, NULL);
            if (message != NULL) {
                LOGI("LWJGL GLES probe: %s", message);
                ok = true;
                (*env)->ReleaseStringUTFChars(env, result, message);
            }
            (*env)->DeleteLocalRef(env, result);
        }
    }
    if ((*env)->ExceptionCheck(env)) {
        LOGE("LWJGL GLES Java probe threw an exception");
        (*env)->ExceptionDescribe(env);
        (*env)->ExceptionClear(env);
    }

    if (class_name) (*env)->DeleteLocalRef(env, class_name);
    if (probe_class) (*env)->DeleteLocalRef(env, probe_class);
    if (loader_class) (*env)->DeleteLocalRef(env, loader_class);
    if (loader) (*env)->DeleteLocalRef(env, loader);
    if (activity_class) (*env)->DeleteLocalRef(env, activity_class);
    (*env)->DeleteLocalRef(env, activity);
    return ok;
}

typedef const unsigned char *(*gl_get_string_fn)(unsigned int);
typedef void (*gl_viewport_fn)(int, int, int, int);
typedef void (*gl_clear_color_fn)(float, float, float, float);
typedef void (*gl_clear_fn)(unsigned int);
typedef void (*gl_get_integer_v_fn)(unsigned int, int *);

static void set_game_environment(const char *gl_library, const char *files_dir) {
    char state_dir[1024], status_path[1200], log_path[1200];
    setenv("SDL_OPENGL_LIBRARY", gl_library, 1);
    setenv("SDL_EGL_LIBRARY", "libEGL.so", 1);
    setenv("POJAVEXEC_EGL", "libEGL.so", 1);
    setenv("LIBGL_ES", "3", 1);
    setenv("POJAV_RENDERER", "opengles3", 1);
    snprintf(state_dir, sizeof(state_dir), "%s/glesmod", files_dir);
    mkdir(state_dir, 0700);
    snprintf(status_path, sizeof(status_path), "%s/status.json", state_dir);
    snprintf(log_path, sizeof(log_path), "%s/native.log", state_dir);
    setenv("GLESMOD_STATUS_FILE", status_path, 1);
    setenv("GLESMOD_LOG_FILE", log_path, 1);
    setenv("GLESMOD_TRACE", "1", 1);
}

int SDL_main(int argc, char **argv) {
    const char *gl_library = argc > 1 ? argv[1] : NULL;
    const char *files_dir = argc > 2 ? argv[2] : "/data/local/tmp";
    if (gl_library == NULL || gl_library[0] == '\0') {
        LOGE("Missing libgl_gles.so path from Android activity");
        return 10;
    }
    set_game_environment(gl_library, files_dir);
    SDL_SetHint(SDL_HINT_OPENGL_LIBRARY, gl_library);
    SDL_SetHint(SDL_HINT_EGL_LIBRARY, "libEGL.so");
    SDL_SetHint(SDL_HINT_OPENGL_ES_DRIVER, "1");

    if (!SDL_Init(SDL_INIT_VIDEO | SDL_INIT_EVENTS | SDL_INIT_GAMEPAD)) {
        LOGE("SDL_Init failed: %s", SDL_GetError());
        return 11;
    }

    SDL_GL_SetAttribute(SDL_GL_CONTEXT_PROFILE_MASK, SDL_GL_CONTEXT_PROFILE_ES);
    SDL_GL_SetAttribute(SDL_GL_CONTEXT_MAJOR_VERSION, 3);
    SDL_GL_SetAttribute(SDL_GL_CONTEXT_MINOR_VERSION, 2);
    SDL_GL_SetAttribute(SDL_GL_DOUBLEBUFFER, 1);
    SDL_GL_SetAttribute(SDL_GL_DEPTH_SIZE, 24);
    SDL_GL_SetAttribute(SDL_GL_STENCIL_SIZE, 8);

    if (!SDL_GL_LoadLibrary(gl_library)) {
        LOGE("SDL_GL_LoadLibrary(%s) failed: %s", gl_library, SDL_GetError());
        SDL_Quit();
        return 12;
    }

    SDL_Window *window = SDL_CreateWindow(
        "NativeCraft GLES 3.2 test", 1280, 720,
        SDL_WINDOW_OPENGL | SDL_WINDOW_FULLSCREEN | SDL_WINDOW_HIGH_PIXEL_DENSITY
    );
    if (window == NULL) {
        LOGE("SDL_CreateWindow failed: %s", SDL_GetError());
        SDL_Quit();
        return 13;
    }

    SDL_GLContext context = SDL_GL_CreateContext(window);
    if (context == NULL) {
        LOGE("SDL_GL_CreateContext failed: %s", SDL_GetError());
        SDL_DestroyWindow(window);
        SDL_Quit();
        return 14;
    }

    if (!run_lwjgl_gl_probe()) {
        LOGE("LWJGL GLES capability initialization failed; raw SDL GL probe will continue for diagnostics");
    }

    gl_get_string_fn get_string = (gl_get_string_fn)SDL_GL_GetProcAddress("glGetString");
    gl_viewport_fn viewport = (gl_viewport_fn)SDL_GL_GetProcAddress("glViewport");
    gl_clear_color_fn clear_color = (gl_clear_color_fn)SDL_GL_GetProcAddress("glClearColor");
    gl_clear_fn clear = (gl_clear_fn)SDL_GL_GetProcAddress("glClear");
    gl_get_integer_v_fn get_integer = (gl_get_integer_v_fn)SDL_GL_GetProcAddress("glGetIntegerv");
    if (get_string == NULL || viewport == NULL || clear_color == NULL || clear == NULL || get_integer == NULL) {
        LOGE("SDL could not resolve required GL shim exports: %s", SDL_GetError());
        SDL_GL_DestroyContext(context);
        SDL_DestroyWindow(window);
        SDL_Quit();
        return 15;
    }

    const char *version = (const char *)get_string(0x1F02u);
    const char *renderer = (const char *)get_string(0x1F01u);
    const char *vendor = (const char *)get_string(0x1F00u);
    LOGI("GL shim version=%s renderer=%s vendor=%s",
         version ? version : "(null)", renderer ? renderer : "(null)", vendor ? vendor : "(null)");

    int major = 0, minor = 0;
    get_integer(0x821Bu, &major); /* GL_MAJOR_VERSION */
    get_integer(0x821Cu, &minor); /* GL_MINOR_VERSION */
    LOGI("Actual GL context: %d.%d; SDL requested GLES 3.2", major, minor);
    if (major < 3 || (major == 3 && minor < 2)) {
        LOGE("Refusing to continue: driver returned a context below GLES 3.2");
        SDL_GL_DestroyContext(context);
        SDL_DestroyWindow(window);
        SDL_Quit();
        return 16;
    }

    bool running = true;
    while (running) {
        SDL_Event event;
        while (SDL_PollEvent(&event)) {
            if (event.type == SDL_EVENT_QUIT || event.type == SDL_EVENT_TERMINATING) {
                running = false;
            }
        }
        viewport(0, 0, 1280, 720);
        clear_color(0.025f, 0.045f, 0.075f, 1.0f);
        clear(0x00004000u | 0x00000100u);
        SDL_GL_SwapWindow(window);
        SDL_Delay(16);
    }

    SDL_GL_DestroyContext(context);
    SDL_DestroyWindow(window);
    SDL_Quit();
    return 0;
}
