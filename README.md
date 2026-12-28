# PyDopamine (Python-M3E-App)

A gamified Android app that teaches Python to ADHD brains, ending in real Pygame games.
Kotlin + Jetpack Compose (Material 3, springy/high-saturation styling), Python via Chaquopy,
real pygame-ce rendered through SDL2.

> **Status: v0.1.0 builds in CI. The Milestone 0 spike (pygame renders on device) was confirmed by
> screenshot. The v0.1.0 app UI has NOT been run on a device yet by the author; expect rough edges.**

## What works in v0.1.0
- 4-step onboarding: colours, goal, time, then an instant "Hello, World!" win (confetti, haptics, Initiate rank).
- Rank/XP/streak system (Initiate to Mythic), stored in DataStore.
- Lesson player: info cards, flip cards, quizzes, run-the-code steps; levels 1-6 (12 micro-lessons).
- Code lab: syntax highlighting, auto-indent, symbol row, Run, and Friendly Errors with a Fix it button.
- Pygame lessons launch real games in a separate SDL activity (`GameActivity`).

## Not built yet
Room database, file manager and asset import, Sound/Sprite studio, full terminal, root mode, levels 7+,
sound effects, M3 Expressive-specific components (stable Material 3 is used with custom spring motion).

## Build
CI (`.github/workflows/m0-build.yml`) builds the SDL2 library, the pygame-ce wheel, and the APK;
download the `m0-debug-apk` artifact from the latest run. Local build: see `wheel/README.md`, then
`./gradlew assembleDebug -PbuildPython="$(command -v python3.12)"`.

```bash
adb install -r app-debug.apk
adb logcat -s python.stdout:I python.stderr:W SDL:V pymain:E GameActivity:E AndroidRuntime:E
```

## How it is put together
- `MainActivity` (Compose, navigation) hosts onboarding, home, and lessons.
- `GameActivity` subclasses the vendored SDL2 2.30.11 `SDLActivity`; `libpymain.so` calls back into
  Kotlin, which runs `game_runner.py` on SDL's thread.
- `runner.py` runs lesson code in-process with a timeout, fake `input()`, and `friendly.py` errors.
- One `libSDL2.so` in `jniLibs/`; the wheel does not bundle it (see `wheel/README.md`).
