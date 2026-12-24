#include <jni.h>
#include <dlfcn.h>
#include <errno.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/stat.h>

typedef const unsigned char *(*gl_get_string_fn)(unsigned int);

JNIEXPORT jstring JNICALL
Java_com_nativecraft_launcher_NativeGlesProbe_probe(
        JNIEnv *env, jobject thiz, jstring library_path, jstring files_dir) {
    (void) thiz;
    const char *lib = (*env)->GetStringUTFChars(env, library_path, NULL);
    const char *dir = (*env)->GetStringUTFChars(env, files_dir, NULL);
    if (lib == NULL || dir == NULL) {
        if (lib) (*env)->ReleaseStringUTFChars(env, library_path, lib);
        if (dir) (*env)->ReleaseStringUTFChars(env, files_dir, dir);
        return (*env)->NewStringUTF(env, "JNI string conversion failed");
    }

    char state_dir[1024], status_path[1200], log_path[1200];
    snprintf(state_dir, sizeof(state_dir), "%s/glesmod", dir);
    mkdir(state_dir, 0700);
    snprintf(status_path, sizeof(status_path), "%s/status.json", state_dir);
    snprintf(log_path, sizeof(log_path), "%s/native.log", state_dir);
    setenv("POJAVEXEC_EGL", "libEGL.so", 0);
    setenv("GLESMOD_ENABLE", "1", 1);
    setenv("GLESMOD_STATUS_FILE", status_path, 1);
    setenv("GLESMOD_LOG_FILE", log_path, 1);
    setenv("GLESMOD_TRACE", "1", 1);

    dlerror();
    void *handle = dlopen(lib, RTLD_NOW | RTLD_LOCAL);
    const char *err = dlerror();
    char result[2048];
    if (handle == NULL) {
        snprintf(result, sizeof(result), "dlopen failed: %s", err ? err : "unknown");
    } else {
        gl_get_string_fn get_string = (gl_get_string_fn)dlsym(handle, "glGetString");
        if (get_string == NULL) {
            snprintf(result, sizeof(result), "libgl_gles loaded, but glGetString export is missing");
        } else {
            const char *version = (const char *)get_string(0x1F02u);
            const char *renderer = (const char *)get_string(0x1F01u);
            const char *vendor = (const char *)get_string(0x1F00u);
            snprintf(result, sizeof(result),
                     "Native GL shim loaded and called\nGL_VERSION: %s\nGL_RENDERER: %s\nGL_VENDOR: %s\nDiagnostics: %s",
                     version ? version : "(null)",
                     renderer ? renderer : "(null)",
                     vendor ? vendor : "(null)", state_dir);
        }
    }
    (*env)->ReleaseStringUTFChars(env, library_path, lib);
    (*env)->ReleaseStringUTFChars(env, files_dir, dir);
    return (*env)->NewStringUTF(env, result);
}
