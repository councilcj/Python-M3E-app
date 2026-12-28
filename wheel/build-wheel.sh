#!/usr/bin/env bash
# Milestone 0 wheel build: SDL2 (NDK, cmake) -> libSDL2.so into jniLibs, then a pygame-ce wheel
# into app/wheelhouse. UNVERIFIED: authored in a sandbox with no NDK access; never executed.
# Run on Linux x86_64. Needs: git curl cmake ninja python3.12 and an NDK (see versions.lock).
#
#   export ANDROID_NDK_HOME=$HOME/Android/Sdk/ndk/27.3.13750724
#   ./wheel/build-wheel.sh            # all stages
#   STAGE=sdl2 ./wheel/build-wheel.sh # one of: preflight sdl2 pygame verify
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
WORK="$ROOT/wheel/build"
# shellcheck disable=SC1091
source "$ROOT/wheel/versions.lock"
STAGE="${STAGE:-all}"
want() { [[ "$STAGE" == all || "$STAGE" == "$1" ]]; }
die() { echo "ERROR: $*" >&2; exit 1; }

NDK="${ANDROID_NDK_HOME:-}"
LLVM_BIN="$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin"

preflight() {
  for t in git curl cmake ninja python3.12 sha256sum unzip wget patch patchelf; do
    command -v "$t" >/dev/null || die "missing tool: $t"
  done
  [[ -d "$NDK" ]] || die "set ANDROID_NDK_HOME to an NDK install (want $NDK_REVISION)"
  have="$(sed -n 's/^Pkg.Revision *= *//p' "$NDK/source.properties")"
  [[ "$have" == "$NDK_REVISION" ]] || [[ "${ALLOW_NDK_MISMATCH:-0}" == 1 ]] \
    || die "NDK is $have, versions.lock wants $NDK_REVISION (ALLOW_NDK_MISMATCH=1 to override; also update app/build.gradle.kts ndkVersion)"
  mkdir -p "$WORK"
  echo "preflight ok (NDK $have)"
}

fetch() {
  cd "$WORK"
  if [[ ! -d "SDL-$SDL2_TAG" ]]; then
    curl -fsSL -o sdl.tgz "https://github.com/libsdl-org/SDL/archive/refs/tags/$SDL2_TAG.tar.gz"
    echo "$SDL2_TARBALL_SHA256  sdl.tgz" | sha256sum -c -
    tar xzf sdl.tgz
  fi
  if [[ ! -d chaquopy ]]; then
    git clone --depth 1 --branch "$CHAQUOPY_TAG" https://github.com/chaquo/chaquopy.git chaquopy
  fi
}

build_sdl2() {
  fetch
  cd "$WORK"
  cmake -S "SDL-$SDL2_TAG" -B sdl2-build -G Ninja \
    -DCMAKE_TOOLCHAIN_FILE="$NDK/build/cmake/android.toolchain.cmake" \
    -DANDROID_ABI="$ANDROID_ABI" -DANDROID_PLATFORM="$ANDROID_PLATFORM" \
    -DCMAKE_BUILD_TYPE=Release \
    -DSDL_SHARED=ON -DSDL_STATIC=OFF -DSDL_TESTS=OFF \
    -DCMAKE_INSTALL_PREFIX="$WORK/sdl2-install" \
    -DCMAKE_SHARED_LINKER_FLAGS="-Wl,-z,max-page-size=16384"
  cmake --build sdl2-build
  cmake --install sdl2-build

  so="$(find "$WORK/sdl2-install" "$WORK/sdl2-build" -name 'libSDL2.so' | head -1)"
  [[ -n "$so" ]] || die "libSDL2.so not produced (look in $WORK/sdl2-build)"
  soname="$("$LLVM_BIN/llvm-readelf" -d "$so" | sed -n 's/.*SONAME.*\[\(.*\)\]/\1/p')"
  [[ "$soname" == libSDL2.so ]] || die "SONAME is '$soname', expected libSDL2.so (the loader and pygame must agree)"
  mkdir -p "$ROOT/app/src/main/jniLibs/$ANDROID_ABI"
  cp "$so" "$ROOT/app/src/main/jniLibs/$ANDROID_ABI/libSDL2.so"
  echo "libSDL2.so -> app/src/main/jniLibs/$ANDROID_ABI/"
}

build_extras() {
  cd "$WORK"
  dl() { [[ -f "$2" ]] || curl -fsSL -o "$2" "$1"; echo "$3  $2" | sha256sum -c -; }
  dl "https://github.com/libsdl-org/SDL_image/releases/download/release-$SDL2_IMAGE_VERSION/SDL2_image-$SDL2_IMAGE_VERSION.tar.gz" image.tgz "$SDL2_IMAGE_SHA256"
  dl "https://github.com/libsdl-org/SDL_mixer/releases/download/release-$SDL2_MIXER_VERSION/SDL2_mixer-$SDL2_MIXER_VERSION.tar.gz" mixer.tgz "$SDL2_MIXER_SHA256"
  dl "https://github.com/libsdl-org/SDL_ttf/releases/download/release-$SDL2_TTF_VERSION/SDL2_ttf-$SDL2_TTF_VERSION.tar.gz" ttf.tgz "$SDL2_TTF_SHA256"
  for t in image mixer ttf; do [[ -d "src-$t" ]] || { mkdir "src-$t"; tar xzf "$t.tgz" -C "src-$t" --strip-components=1; }; done

  extra() { # name, then cmake flags
    local n="$1"; shift
    cmake -S "src-$n" -B "build-$n" -G Ninja \
      -DCMAKE_TOOLCHAIN_FILE="$NDK/build/cmake/android.toolchain.cmake" \
      -DANDROID_ABI="$ANDROID_ABI" -DANDROID_PLATFORM="$ANDROID_PLATFORM" -DCMAKE_BUILD_TYPE=Release \
      -DBUILD_SHARED_LIBS=ON -DCMAKE_PREFIX_PATH="$WORK/sdl2-install" -DSDL2_DIR="$WORK/sdl2-install/lib/cmake/SDL2" \
      -DCMAKE_INSTALL_PREFIX="$WORK/sdl2-install" -DCMAKE_SHARED_LINKER_FLAGS="-Wl,-z,max-page-size=16384" "$@"
    cmake --build "build-$n"
    cmake --install "build-$n"
  }
  # Self-contained decoders only (stb_image, dr_wav/dr_mp3/stb_vorbis, vendored FreeType): no extra system libs.
  extra image -DSDL2IMAGE_VENDORED=OFF -DSDL2IMAGE_DEPS_SHARED=OFF -DSDL2IMAGE_AVIF=OFF -DSDL2IMAGE_JXL=OFF \
    -DSDL2IMAGE_TIF=OFF -DSDL2IMAGE_WEBP=OFF -DSDL2IMAGE_SVG=OFF -DSDL2IMAGE_SAMPLES=OFF -DSDL2IMAGE_TESTS=OFF
  extra mixer -DSDL2MIXER_VENDORED=OFF -DSDL2MIXER_DEPS_SHARED=OFF -DSDL2MIXER_SAMPLES=OFF -DSDL2MIXER_VORBIS=STB \
    -DSDL2MIXER_FLAC=OFF -DSDL2MIXER_MOD=OFF -DSDL2MIXER_MIDI=OFF -DSDL2MIXER_OPUS=OFF -DSDL2MIXER_WAVPACK=OFF \
    -DSDL2MIXER_GME=OFF -DSDL2MIXER_MP3_MPG123=OFF -DSDL2MIXER_CMD=OFF
  extra ttf -DSDL2TTF_VENDORED=ON -DSDL2TTF_HARFBUZZ=OFF -DSDL2TTF_SAMPLES=OFF

  for l in libSDL2_image.so libSDL2_mixer.so libSDL2_ttf.so; do
    so="$(find "$WORK/sdl2-install" -name "$l" | head -1)"
    [[ -n "$so" ]] || die "$l not produced"
    soname="$("$LLVM_BIN/llvm-readelf" -d "$so" | sed -n 's/.*SONAME.*\[\(.*\)\]/\1/p')"
    [[ "$soname" == "$l" ]] || die "$l has SONAME '$soname'"
    cp "$so" "$ROOT/app/src/main/jniLibs/$ANDROID_ABI/$l"
    echo "$l -> jniLibs"
  done
}

build_pygame() {
  fetch
  [[ -d "$WORK/sdl2-install/include/SDL2" ]] || die "run the sdl2 stage first"
  [[ -n "${ANDROID_HOME:-}" ]] || die "set ANDROID_HOME (Chaquopy's tool installs/uses its pinned NDK there)"
  SDL="$WORK/sdl2-install"

  # 1. pygame-ce source, patched for a legacy (non-meson) build. pygame-ce 2.5.2's meson.build
  #    calls error() on Android, and Chaquopy's build-wheel always goes through PEP 517.
  cd "$WORK"
  [[ -f pygame-ce.tgz ]] || curl -fsSL -o pygame-ce.tgz \
      "https://github.com/pygame-community/pygame-ce/archive/refs/tags/$PYGAME_CE_VERSION.tar.gz"
  echo "$PYGAME_CE_TARBALL_SHA256  pygame-ce.tgz" | sha256sum -c -
  rm -rf pygame-ce-src && mkdir pygame-ce-src && tar xzf pygame-ce.tgz -C pygame-ce-src --strip-components=1
  cd pygame-ce-src
  # Keep [project] (buildconfig/get_version.py reads its version); replace only [build-system].
  python3.12 - <<'PY'
import re
s = open("pyproject.toml").read()
block = ('[build-system]\n'
         'requires = ["setuptools==69.1.1", "wheel", "cython<=3.0.11"]\n'
         'build-backend = "setuptools.build_meta:__legacy__"\n')
s2, n = re.subn(r"\[build-system\].*?(?=\n\[)", block, s, count=1, flags=re.S)
assert n == 1, "pyproject.toml [build-system] not found"
open("pyproject.toml", "w").write(s2)
PY
  # setup.py picks -mavx2 from the build HOST's platform.machine() (x86_64 here), which clang
  # rejects for aarch64. The *_avx2.c files must still be compiled (they become stubs without
  # __AVX2__ and define _pg_has_avx2() == 0), so only switch the flag off.
  grep -q 'should_use_avx2 = True' setup.py || die "setup.py layout changed; update AVX2 patch"
  sed -i 's/should_use_avx2 = True/should_use_avx2 = False/' setup.py
  # setup.py skips auto-config when a `Setup` file exists. SDL2-only modules; no font/mixer/image.
  # Chaquopy's compiler wrapper drops -I/-L dirs outside the build tree, so stage SDL2 inside the
  # source tree (copied into the build dir) and refer to it by relative path.
  mkdir -p sdl2/include sdl2/lib
  cp -r "$SDL/include/SDL2" sdl2/include/
  for l in libSDL2.so libSDL2_image.so libSDL2_mixer.so libSDL2_ttf.so; do cp "$(find "$SDL" -name "$l" | head -1)" sdl2/lib/; done
  INC="-Isdl2/include/SDL2 -Lsdl2/lib"
  sed -e "s|{sdl_includes}|$INC|g" -e "s|{sdl_ttf_includes}|$INC|g" -e "s|{sdl_image_includes}|$INC|g" -e "s|{sdl_mixer_includes}|$INC|g" buildconfig/Setup.Android.SDL2.in \
    | grep -vE '\$\((FREETYPE|PORTMIDI|PORTTIME)\)' \
    | grep -vE '^FREETYPE[[:space:]]*=' > Setup
  ! grep -q '{' Setup || die "unresolved placeholder in generated Setup"

  # 2. Chaquopy recipe (local source path, explicit python host requirement).
  # Must live inside the Chaquopy checkout: its compiler wrapper only trusts paths under it.
  R="$WORK/chaquopy/server/pypi/packages/pygame-ce"; rm -rf "$R"; mkdir -p "$R"
  cat > "$R/meta.yaml" <<YML
package:
  name: pygame-ce
  version: "$PYGAME_CE_VERSION"
source:
  path: $WORK/pygame-ce-src
build:
  number: 0
  script_env:
    - PYGAME_ANDROID=1
about:
  license_file: docs/LGPL.txt
requirements:
  host:
    - python
YML

  # 3. Chaquopy's target Python (from Maven Central) and build-tool deps.
  cd "$WORK/chaquopy"
  if [[ ! -d maven/com/chaquo/python/target ]]; then
    ver="$(python3.12 - <<'PY'
import re, urllib.request
req = urllib.request.Request("https://repo.maven.apache.org/maven2/com/chaquo/python/target/maven-metadata.xml",
                             headers={"User-Agent": "Mozilla/5.0"})
vs = re.findall(r"<version>(3\.12\.[^<]+)</version>", urllib.request.urlopen(req).read().decode())
print(vs[-1])
PY
)"
    echo "target Python: $ver"
    target/download-target.sh "maven/com/chaquo/python/target/$ver"
  fi
  # Chaquopy 17.0.0's tool vs. the newest 3.12 target (3.12.15): the target ships both
  # libpython3.12.so and libpython3.so, and build-wheel's SONAME-link loop maps both to
  # libpython.so and dies on "File exists". Skip links that already exist (asserted patch).
  python3.12 - <<'PY'
p = "server/pypi/build-wheel.py"
s = open(p).read()
old = "                if link_filename != filename:\n                    run(f\"ln -s"
new = "                if link_filename != filename and not os.path.lexists(f\"{reqs_lib_dir}/{link_filename}\"):\n                    run(f\"ln -s"
if new not in s:
    assert old in s, "build-wheel.py layout changed; update the patch"
    open(p, "w").write(s.replace(old, new, 1))
PY
  # Second asserted patch: build-wheel refuses native modules linked against a library it doesn't
  # know ("linked against unknown library 'libSDL2.so'"). libSDL2.so is supplied by the app
  # (jniLibs, loaded by SDLActivity), deliberately NOT bundled, so let an env var declare it.
  python3.12 - <<'PY'
p = "server/pypi/build-wheel.py"
s = open(p).read()
old = "        available_libs = set(self.standard_libs)\n"
new = old + "        available_libs.update(os.environ.get('EXTRA_AVAILABLE_LIBS', '').split())\n"
if new not in s:
    assert old in s, "build-wheel.py layout changed; update the patch"
    open(p, "w").write(s.replace(old, new, 1))
PY
  python3.12 -m venv "$WORK/venv"
  # shellcheck disable=SC1091
  source "$WORK/venv/bin/activate"
  # PyYAML 6.0 (pinned upstream) does not build on 3.12; relax only that pin.
  sed 's/^PyYAML==.*/PyYAML>=6.0.1/' server/pypi/requirements.txt > "$WORK/chaquopy-requirements.txt"
  pip install -q -r "$WORK/chaquopy-requirements.txt"

  # 4. Build. Output: server/pypi/dist/pygame-ce/*.whl
  cd server/pypi
  export EXTRA_AVAILABLE_LIBS="libSDL2.so libSDL2_image.so libSDL2_mixer.so libSDL2_ttf.so"
  ./build-wheel.py --python "$PYTHON_VERSION" --abi "$ANDROID_ABI" "$R"
  whl="$(ls -t dist/pygame-ce/pygame_ce-*.whl 2>/dev/null | head -1)"
  [[ -n "$whl" ]] || die "no wheel found under server/pypi/dist/pygame-ce"
  mkdir -p "$ROOT/app/wheelhouse"
  cp "$whl" "$ROOT/app/wheelhouse/"
  ( cd "$ROOT/app/wheelhouse" && sha256sum ./*.whl > "$ROOT/wheel/SHA256SUMS" )
  echo "wheel -> app/wheelhouse/$(basename "$whl")"
}

verify() {
  whl="$(ls "$ROOT"/app/wheelhouse/pygame_ce-*.whl | head -1)"
  [[ -f "$whl" ]] || die "no wheel in app/wheelhouse"
  echo "== wheel tag / contents"; echo "$whl"; unzip -l "$whl" | grep -E 'pygame/(display|surface|draw)\.' || die "core modules missing"
  if unzip -l "$whl" | grep -q 'libSDL2'; then die "wheel bundles libSDL2 -- must be shared with jniLibs"; fi
  tmp="$(mktemp -d)"; unzip -q -o "$whl" 'pygame/display*.so' -d "$tmp"
  echo "== NEEDED of pygame/display"; "$LLVM_BIN/llvm-readelf" -d "$tmp"/pygame/display*.so | grep NEEDED
  "$LLVM_BIN/llvm-readelf" -d "$tmp"/pygame/display*.so | grep -q 'libSDL2.so' || die "display module is not linked to libSDL2.so"
  echo "verify ok (static checks only; real proof is on-device, see README)"
}

want preflight && preflight
want sdl2      && { build_sdl2; build_extras; }
want pygame    && build_pygame
want verify    && verify
echo "done. Nothing here proves it runs; run the on-device test in README.md."
