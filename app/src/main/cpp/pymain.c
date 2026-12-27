// Entry point SDLActivity calls (on its Java-created "SDLThread") instead of a normal SDL_main.
// It does not embed Python itself: it calls back into Kotlin (MainActivity.runPython), which
// runs main.py through Chaquopy on this same thread, so SDL/pygame calls happen on SDLThread.
#include <jni.h>
#include <android/log.h>

#define TAG "pymain"

// Declared by hand to avoid needing SDL headers; resolved from libSDL2.so at link time.
extern void *SDL_AndroidGetJNIEnv(void);
extern void *SDL_AndroidGetActivity(void);
extern void SDL_SetMainReady(void);

__attribute__((visibility("default")))
int SDL_main(int argc, char *argv[]) {
    (void)argc; (void)argv;
    SDL_SetMainReady();

    JNIEnv *env = (JNIEnv *)SDL_AndroidGetJNIEnv();
    jobject activity = (jobject)SDL_AndroidGetActivity();
    if (!env || !activity) {
        __android_log_print(ANDROID_LOG_ERROR, TAG, "no JNIEnv/activity");
        return 1;
    }
    // GetObjectClass avoids FindClass classloader pitfalls: we get the app's own MainActivity class.
    jclass cls = (*env)->GetObjectClass(env, activity);
    jmethodID mid = (*env)->GetStaticMethodID(env, cls, "runPython", "()V");
    if (!mid) {
        __android_log_print(ANDROID_LOG_ERROR, TAG, "MainActivity.runPython not found");
        (*env)->ExceptionClear(env);
        return 2;
    }
    (*env)->CallStaticVoidMethod(env, cls, mid);
    if ((*env)->ExceptionCheck(env)) {
        (*env)->ExceptionDescribe(env);
        (*env)->ExceptionClear(env);
        return 3;
    }
    return 0;
}
