# Python-M3E-App: Milestone 0 (Pygame-on-Android spike)

> **Status: UNVERIFIED: wheel build pending local run.**
> Authored in a sandbox with no access to the Android NDK/SDK, Maven, or Gradle hosts. Nothing here
> has been compiled, installed, or run. This milestone has **not** passed. It passes only when the
> success criterion below is observed on a physical device.

## Scope
Prove that `import pygame` works inside the app and that SDL's Android video path renders one
coloured rectangle on a `SurfaceView` for 3 seconds. Nothing else (no onboarding, curriculum,
Room, error parser, CI).

## How it works (Path A)
- `MainActivity` subclasses the vendored SDL2 2.30.11 `SDLActivity` and re-parents SDL's layout
  (which contains the `SDLSurface` SurfaceView) into a Compose `AndroidView`. Because SDLActivity is
  not a `ComponentActivity`, `MainActivity` implements the lifecycle/saved-state/view-model owners
  and provides them as view-tree owners and via `CompositionLocalProvider`.
- `libpymain.so` (`app/src/main/cpp`) exports `SDL_main`; SDL calls it on its own thread and it calls
  back into `MainActivity.runPython()`, which runs `main.py` via Chaquopy on that thread.
- One `libSDL2.so` in `jniLibs/`, shared by SDLActivity and the pygame extension modules.
- No fallback: if SDL's Android path doesn't work here, the milestone fails.

## Prerequisites
Linux x86_64 host, JDK 17, Android SDK with NDK `27.3.13750724` (r27d) and CMake `3.22.1`,
`python3.12` (Chaquopy needs the build Python to match the app's 3.12), `cmake`, `ninja`, `git`,
and a physical arm64 device with USB debugging.

## Build and install
```bash
export ANDROID_HOME=$HOME/Android/Sdk
export ANDROID_NDK_HOME=$ANDROID_HOME/ndk/27.3.13750724

./wheel/build-wheel.sh          # libSDL2.so -> jniLibs, wheel -> app/wheelhouse (see wheel/README.md)
./gradlew assembleDebug -PbuildPython="$(command -v python3.12)"
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Run and observe
```bash
adb logcat -c
adb shell am start -n com.councilcj.pygamespike/.MainActivity
adb logcat -s python.stdout:I python.stderr:W SDL:V pymain:E MainActivity:E AndroidRuntime:E
```

## Success criterion (all must hold)
1. A solid magenta rectangle on a dark background is visibly drawn on the device screen for about
   3 seconds.
2. Logcat shows, in order: `M0: pygame 2.5.2, SDL 2.30.x`, then `M0: SDL video driver = android`,
   then `M0_RESULT: OK frames=... size=WxH driver=android`.
3. No crash (`AndroidRuntime` FATAL) and no `M0_RESULT: FAIL`. The activity closes by itself shortly
   after (SDL finishes the activity when `SDL_main` returns); that is expected.

Record device, Android version, and the three log lines when you report the result.

## Version lock
See `wheel/versions.lock`. Candidates, none resolved by me: AGP 8.7.3, Kotlin 2.0.21, Gradle 8.9,
Compose BOM 2024.10.01, Chaquopy 17.0.0 (release notes confirm Python 3.12 support), Python 3.12,
NDK r27c, SDL2 2.30.11, pygame-ce 2.5.2. Gradle wrapper files were copied from the Gradle v8.9.0 tag;
the wrapper jar sha256 is `498495120a03b9a6ab5d155f5de3c8f0d986a449153702fb80fc80e134484f17`; verify
it against Gradle's published checksum.

## What is most likely to break first (not tested)
1. **pygame-ce wheel** (`wheel/README.md`, known unknown #1): 2.5.2's meson build rejects Android, so
   the recipe uses the legacy `setup.py` path.
2. **Compile errors in `MainActivity.kt`:** owner interface signatures differ across
   lifecycle/savedstate versions (`override val` vs `override fun getX()`), and `LocalLifecycleOwner`
   import locations moved between Compose releases.
3. **Runtime:** Chaquopy loading wheel `.so` files that link `libSDL2.so`, resolved by SONAME against
   the copy SDLActivity already loaded. Check with `adb logcat` for `dlopen failed`.
4. `build-wheel.py` flags/recipe schema (written from memory).

## Layout
`app/` Android app, `app/src/main/python/main.py` the smoke test, `app/src/main/cpp/` the SDL_main
shim, `app/src/main/java/org/libsdl/app/` vendored SDL glue (unmodified), `wheel/` native build
scripts.
