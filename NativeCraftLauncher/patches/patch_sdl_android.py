#!/usr/bin/env python3
"""Patch SDL 3.4.14 Android's single-window backend for RenderPearl.

RenderPearl creates a hidden SDL GL window first, then the visible game window.
Android has one ANativeWindow, so both logical SDL windows share one EGLSurface.
The patch is intentionally version-specific and fails loudly if upstream drifts.
"""
from pathlib import Path
import sys

root = Path(sys.argv[1] if len(sys.argv) > 1 else "external/SDL")
header = root / "src/video/android/SDL_androidwindow.h"
source = root / "src/video/android/SDL_androidwindow.c"

h = header.read_text(encoding="utf-8")
old_h = "    bool backup_done;\n    ANativeWindow *native_window;\n"
new_h = "    bool backup_done;\n    ANativeWindow *native_window;\n    int refcount;\n"
if new_h not in h:
    if old_h not in h:
        raise SystemExit("SDL Android window data layout changed; refusing unsafe patch")
    header.write_text(h.replace(old_h, new_h, 1), encoding="utf-8")

c = source.read_text(encoding="utf-8")
old_globals = "SDL_Window *Android_Window = NULL;\n"
new_globals = """SDL_Window *Android_Window = NULL;
static SDL_Window *Android_HiddenWindow = NULL;
static SDL_Window *Android_VisibleWindow = NULL;
"""
if new_globals not in c:
    if old_globals not in c:
        raise SystemExit("SDL Android window globals changed; refusing unsafe patch")
    c = c.replace(old_globals, new_globals, 1)

old_single_check = """    if (Android_Window) {
        result = SDL_SetError("Android only supports one window");
        goto endfunction;
    }

"""
if old_single_check in c:
    c = c.replace(old_single_check, "", 1)

anchor = """    // One window, it always has focus
    SDL_SetMouseFocus(window);
    SDL_SetKeyboardFocus(window);

"""
shared = """    // Android has one native Surface. RenderPearl first creates a hidden
    // context window and then a visible window; share the same EGL surface.
    SDL_SetMouseFocus(window);
    SDL_SetKeyboardFocus(window);

    if (Android_Window) {
        if ((Android_Window->flags & SDL_WINDOW_HIDDEN) && !(window->flags & SDL_WINDOW_HIDDEN)) {
            data = (SDL_WindowData *)Android_Window->internal;
            if (!data) {
                result = SDL_SetError("Hidden Android context window has no window data");
                goto endfunction;
            }
#ifdef SDL_VIDEO_OPENGL_EGL
            if ((window->flags & SDL_WINDOW_OPENGL) && data->egl_surface == EGL_NO_SURFACE) {
                result = SDL_SetError("Hidden Android context window has no EGL surface to share");
                goto endfunction;
            }
            SDL_SetPointerProperty(SDL_GetWindowProperties(window), SDL_PROP_WINDOW_ANDROID_SURFACE_POINTER, data->egl_surface);
#endif
            data->refcount++;
            window->internal = data;
            SDL_SetPointerProperty(SDL_GetWindowProperties(window), SDL_PROP_WINDOW_ANDROID_WINDOW_POINTER, data->native_window);
            SDL_SetWindowSafeAreaInsets(window, Android_SafeInsetLeft, Android_SafeInsetRight, Android_SafeInsetTop, Android_SafeInsetBottom);
            Android_VisibleWindow = window;
            Android_Window = window;
            goto endfunction;
        }
        result = SDL_SetError("Android supports one visible window and one hidden GL context window");
        goto endfunction;
    }

"""
if shared not in c:
    if anchor not in c:
        raise SystemExit("SDL Android window creation anchor changed; refusing unsafe patch")
    c = c.replace(anchor, shared, 1)

old_assign = """    window->internal = data;
    Android_Window = window;
"""
new_assign = """    window->internal = data;
    data->refcount = 1;
    if (window->flags & SDL_WINDOW_HIDDEN) {
        Android_HiddenWindow = window;
    } else {
        Android_VisibleWindow = window;
    }
    Android_Window = window;
"""
if new_assign not in c:
    if old_assign not in c:
        raise SystemExit("SDL Android window assignment changed; refusing unsafe patch")
    c = c.replace(old_assign, new_assign, 1)

old_destroy = """void Android_DestroyWindow(SDL_VideoDevice *_this, SDL_Window *window)
{
    Android_LockActivityMutex();

    if (window == Android_Window) {
        Android_Window = NULL;

        if (window->internal) {
            SDL_WindowData *data = window->internal;

#ifdef SDL_VIDEO_OPENGL_EGL
            if (data->egl_surface != EGL_NO_SURFACE) {
                SDL_EGL_DestroySurface(_this, data->egl_surface);
            }
#endif

            if (data->native_window) {
                ANativeWindow_release(data->native_window);
            }
            SDL_free(window->internal);
            window->internal = NULL;
        }
    }

    Android_UnlockActivityMutex();
}
"""
new_destroy = """void Android_DestroyWindow(SDL_VideoDevice *_this, SDL_Window *window)
{
    Android_LockActivityMutex();

    if (window == Android_Window) {
        Android_Window = (window == Android_VisibleWindow) ? Android_HiddenWindow : Android_VisibleWindow;
    }
    if (window == Android_VisibleWindow) {
        Android_VisibleWindow = NULL;
    }
    if (window == Android_HiddenWindow) {
        Android_HiddenWindow = NULL;
    }

    if (window->internal) {
        SDL_WindowData *data = window->internal;
        window->internal = NULL;
        if (data->refcount > 0) {
            data->refcount--;
        }
        if (data->refcount == 0) {
#ifdef SDL_VIDEO_OPENGL_EGL
            if (data->egl_surface != EGL_NO_SURFACE) {
                SDL_EGL_DestroySurface(_this, data->egl_surface);
            }
#endif
            if (data->native_window) {
                ANativeWindow_release(data->native_window);
            }
            SDL_free(data);
        }
    }

    Android_UnlockActivityMutex();
}
"""
if new_destroy not in c:
    if old_destroy not in c:
        raise SystemExit("SDL Android destroy function changed; refusing unsafe patch")
    c = c.replace(old_destroy, new_destroy, 1)

source.write_text(c, encoding="utf-8")
print("Applied NativeCraft SDL Android shared hidden-context window patch.")
