# PyDopamine (Python-M3E-App)

A gamified Android app that teaches Python to ADHD brains, ending in real Pygame games.
Kotlin + Jetpack Compose (Material 3, springy/high-saturation styling), Python via Chaquopy,
real pygame-ce rendered through SDL2.

> **Status: v0.2.0 builds in CI. Pygame rendering and the v0.1.0 onboarding were confirmed on a device by screenshot.
> The v0.2.0 lessons, drills, bosses and sound have not been run on a device yet; expect rough edges.**

## What works in v0.2.0
- Onboarding with an instant "Hello, World!" win; ranks, XP, streak, combos, confetti, haptics and synthesized sound.
- **15 levels, 46 micro-lessons, 111 drills, 15 boss fights** (variables to classes, sprites and a full game engine).
- Learning that sticks: predict-the-output, fill-the-blank, put-lines-in-order, bug hunts, type-it-from-memory,
  a daily **spaced-repetition drill** (Leitner boxes) and boss fights with 3 lives.
- Code lab: highlighting, auto-indent, symbol row, Friendly Errors with a Fix it button, "show me the answer" after 2 misses.
- Pygame lessons launch real games in a separate SDL activity.

## Content pipeline
Lessons live in `tools/content/*.py` and compile to `app/src/main/assets/curriculum.json`.
`python tools/build_curriculum.py` (needs `pip install pygame-ce`) validates everything: solutions pass, starters do not,
predict answers are computed from real output, bug lines really fail, and every pygame game runs headless.
CI re-runs it and fails if the JSON is stale.

## Not built yet
Room database, file manager and asset import, Sound/Sprite studio, full terminal, root mode, pygame text rendering
(the wheel has no SDL_ttf yet, so games show scores as pips), M3 Expressive-specific components.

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
