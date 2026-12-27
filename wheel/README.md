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
CPython 3.12, Chaquopy 17.0.0, NDK r27c (`27.2.12479018`), platform `android-26`, ABI `arm64-v8a`.
SDL2 only: pygame-ce 2.5.x pairs with SDL2, not SDL3.

## Commands
```bash
sdkmanager "ndk;27.2.12479018" "cmake;3.22.1"
export ANDROID_NDK_HOME=$ANDROID_HOME/ndk/27.2.12479018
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

## Known unknowns (highest risk first)
1. **pygame-ce cannot be built the normal way for Android.** In 2.5.2, `meson.build` calls
   `error()` when `host_machine.system() == 'android'`. I confirmed this in the source. The recipe
   therefore generates a `Setup` file from `buildconfig/Setup.Android.SDL2.in` and runs legacy
   `setup.py bdist_wheel` with `PYGAME_ANDROID=1`. Whether this still builds cleanly with
   Python 3.12 (setuptools/distutils changes) and on arm64 (the template lists x86 SIMD sources)
   is untested. This is the likeliest place the milestone stalls.
2. **Chaquopy's `build-wheel.py` interface and recipe schema** (`meta.yaml`) are written from
   memory. Compare with an existing recipe under `server/pypi/packages/` at tag `v17.0.0`.
   The tool may pin a different NDK than r27c; keep `ndkVersion` in `app/build.gradle.kts`,
   `versions.lock`, and the NDK used for SDL2 identical.
3. **Reduced module set.** Only modules needing SDL2 alone are built. `pygame.font`, `mixer`,
   `imageext`, `freetype`, `midi` are absent (placeholders). Fine for M0, not for later milestones.
4. **Wheel tag.** Chaquopy expects `android_<api>_arm64_v8a`. If pip ignores the wheel, check the tag.
5. **SDL2 on Android needs `libSDL2.so` SONAME exactly `libSDL2.so`.** The script fails if not.

## If the wheel build fails
Stop and report which stage failed and its log; do not substitute a pure-Python pygame shim.
