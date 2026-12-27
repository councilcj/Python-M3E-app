# Building the pygame-ce Android wheel + libSDL2.so

**Status: authored, never executed.** The authoring sandbox could not reach the NDK, Maven, or
Gradle hosts, so every command here is unverified. Static checks (`bash -n`) only.

## Outputs
| Artifact | Lands at | Consumed by |
|---|---|---|
| `libSDL2.so` (arm64-v8a, SONAME `libSDL2.so`) | `app/src/main/jniLibs/arm64-v8a/` | SDLActivity (`System.loadLibrary("SDL2")`) and `libpymain.so` |
| `pygame_ce-2.5.2-*-android_*_arm64_v8a.whl` | `app/wheelhouse/` | Chaquopy `pip { options("--find-links", ...) }` |
| `wheel/SHA256SUMS` | `wheel/` | record of the wheel you built |

Both outputs are gitignored. One SDL2 copy only: the wheel must *not* bundle libSDL2, or SDLActivity
and pygame would load two different SDL instances and the Android video driver would not be shared.

## Versions (see `versions.lock`)
SDL2 `release-2.30.11` (sha256 in lock; Java glue vendored from the same tag), pygame-ce `2.5.2`,
CPython 3.12, Chaquopy 17.0.0, NDK r27d (`27.3.13750724`), platform `android-26`, ABI `arm64-v8a`.
SDL2 only: pygame-ce 2.5.x pairs with SDL2, not SDL3.

## Commands
```bash
sdkmanager "ndk;27.3.13750724" "cmake;3.22.1"
export ANDROID_NDK_HOME=$ANDROID_HOME/ndk/27.3.13750724
./wheel/build-wheel.sh            # preflight, sdl2, pygame, verify
```
The SDL2 stage is, in essence:
```bash
cmake -S SDL-release-2.30.11 -B sdl2-build -G Ninja \
  -DCMAKE_TOOLCHAIN_FILE=$ANDROID_NDK_HOME/build/cmake/android.toolchain.cmake \
  -DANDROID_ABI=arm64-v8a -DANDROID_PLATFORM=android-26 -DCMAKE_BUILD_TYPE=Release \
  -DSDL_SHARED=ON -DSDL_STATIC=OFF -DSDL_TESTS=OFF
cmake --build sdl2-build && cmake --install sdl2-build
```
(SDL's own `ndk-build` flow also works; the script uses cmake so the SONAME can be checked.)

## How the pygame-ce wheel is built (confirmed from source, not yet from a successful run)
- Chaquopy 17.0.0's `server/pypi/build-wheel.py` (tag `17.0.0`, no `v` prefix) pins **NDK r27d
  (`27.3.13750724`)** via `target/android-env.sh`, so SDL2 is built with that same NDK.
- It needs Chaquopy's target Python from Maven Central (`target/download-target.sh`), a matching
  host `python3.12`, `ANDROID_HOME`, `patch`, `patchelf`, `wget`, and its `requirements.txt`
  (`PyYAML` is relaxed because 6.0 doesn't build on 3.12). Wheels land in `server/pypi/dist/`.
- It always builds through PEP 517, and **pygame-ce 2.5.2's meson.build calls `error()` on
  Android**. The script therefore swaps `pyproject.toml` for a minimal setuptools-legacy backend
  and generates a `Setup` file from `buildconfig/Setup.Android.SDL2.in` (setup.py skips its
  auto-config when `Setup` exists), with `PYGAME_ANDROID=1`.

## Known unknowns
1. Whether legacy `setup.py` still builds pygame-ce 2.5.2 cleanly on Python 3.12 / arm64 (the
   template lists x86 SIMD sources).
2. Whether build-wheel's shared-library checks accept extension modules that need `libSDL2.so`
   (supplied by the app, not the wheel). If it rejects them, that needs a recipe/patch change.
3. Reduced module set: only SDL2-only modules are built. `pygame.font`, `mixer`, `imageext`,
   `freetype`, `midi` are absent.
4. Wheel tag must be `android_<api>_arm64_v8a` for Chaquopy to select it.
5. libSDL2.so SONAME must be exactly `libSDL2.so`; the script fails otherwise.

## If the wheel build fails
Stop and report which stage failed and its log; do not substitute a pure-Python pygame shim.
