# PyDopamine (Python-M3E-App)

A gamified Android app that teaches Python to ADHD brains, ending in real Pygame games.
Kotlin + Jetpack Compose (Material 3, springy/high-saturation styling), Python via Chaquopy,
real pygame-ce rendered through SDL2.

> **Status: v0.3.0 builds in CI. Pygame rendering and the v0.1.0 onboarding were confirmed on a device by screenshot.
> Everything added since (lessons, Workshop tools, new pygame media modules) has not been run on a device yet.**

## What works in v0.3.0
**Learning:** onboarding win, ranks/XP/streak/combos, **16 levels, 49 lessons, 118 drills, 16 boss fights**, spaced-repetition
daily drill, predict/fill/order/bug-hunt/recall exercises, friendly errors, haptics, synthesized sound.

**Workshop** (new tab):
- **Code lab:** real projects (`main.py`, extra `.py` files, `assets/`), run as a script or launch as a game.
- **Studio:** import PNG/WAV/OGG, an sfxr-style **sound generator** (saves WAV), a **pixel sprite editor** (saves PNG), and
  "test in a game" previews.
- **Terminal:** a persistent Python console and a real `sh` shell (no TTY, so no full-screen programs).
- **Root:** locked behind a warning, typed word and 2-second hold; root shell with a block/confirm guard, ADB over Wi-Fi,
  System Python via Termux, and a `rootlib` Python module. Locks again on every app start.
- **Compiler:** pushes your project to a GitHub repo you own and builds in GitHub Actions. Targets: **Windows, macOS, Linux**
  (PyInstaller or Nuitka, single file or folder) and **Android** (a standalone APK from this app's SDL stack).
  **iOS is not supported** (needs Xcode and Apple signing; pygame does not run on iOS).

**Pygame on device now has `image` (PNG/JPG), `mixer` (WAV/OGG/MP3), `font` and the core modules** (SDL2_image/mixer/ttf are built in CI).

## Content pipeline
Lessons live in `tools/content/*.py` and compile to `app/src/main/assets/curriculum.json`.
`python tools/build_curriculum.py` (needs `pip install pygame-ce`) validates everything: solutions pass, starters do not,
predict answers are computed from real output, bug lines really fail, and every pygame game runs headless.
CI re-runs it and fails if the JSON is stale.

## Cloud compiler from a computer
`GITHUB_TOKEN=... python3 tools/push_build_branch.py --repo me/mygame --project ./mygame --name MyGame --targets windows,linux,macos,android --wait`
does exactly what the app does (token needs Contents, Workflows and Actions permissions).

## Not built yet
Room database, ads-free cloud sync, full-screen terminal programs, signing for release builds, iOS, `pygame.freetype`/MIDI.

## Build
CI (`.github/workflows/m0-build.yml`) builds the SDL2 library, the pygame-ce wheel, and the APKs. Download
**`m0-release-apk`** (R8-shrunk, non-debuggable, much faster and ~40% smaller); `m0-debug-apk` is for troubleshooting.
Release builds are signed with your private key if the repo has `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`
secrets, otherwise with a shared public test key. R8 keep rules for SDL/JNI live in `app/proguard-rules.pro`. Local build: see `wheel/README.md`, then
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
