#!/bin/bash
# UNVERIFIED. Runs inside the extracted pygame-ce 2.5.2 source tree, cross-compiling for Android.
#
# Why not the normal PEP 517 build: pygame-ce 2.5.2's meson.build calls error() for
# host_machine.system() == 'android'. The legacy setup.py path honours PYGAME_ANDROID and ships a
# buildconfig/Setup.Android.SDL2.in template, so we generate `Setup` ourselves and call setup.py.
#
# Spike scope: only modules that need SDL2 alone (display, event, surface, draw, time, rect, ...).
# SDL2_ttf / SDL2_image / SDL2_mixer / freetype / portmidi modules are deliberately dropped, so
# pygame.font / pygame.mixer / pygame.imageext are MissingModule placeholders in this wheel.
set -eu
: "${SDL2_PREFIX:?set by wheel/build-wheel.sh: install prefix of the NDK-built SDL2}"
export PYGAME_ANDROID=1

sed -e "s|{sdl_includes}|-I${SDL2_PREFIX}/include/SDL2 -L${SDL2_PREFIX}/lib|g" \
    buildconfig/Setup.Android.SDL2.in \
  | grep -vE '\$\((FONT|IMAGE|MIXER|FREETYPE|PORTMIDI|PORTTIME)\)' \
  | grep -vE '^(FONT|IMAGE|MIXER|FREETYPE)[[:space:]]*=' \
  > Setup
if grep -q '{' Setup; then echo "unresolved placeholder in generated Setup" >&2; exit 1; fi

# Dynamic link against -lSDL2 only: libSDL2.so is NOT bundled in the wheel. The app ships exactly
# one copy in jniLibs/, loaded by SDLActivity, and the extension modules resolve it by SONAME.
python setup.py -stripped bdist_wheel
