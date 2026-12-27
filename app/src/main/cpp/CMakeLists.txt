cmake_minimum_required(VERSION 3.22.1)
project(pymain C)

# libSDL2.so is produced by wheel/build-wheel.sh and copied into jniLibs (gitignored).
set(SDL2_SO "${CMAKE_CURRENT_SOURCE_DIR}/../jniLibs/${ANDROID_ABI}/libSDL2.so")
if(NOT EXISTS "${SDL2_SO}")
  message(FATAL_ERROR "Missing ${SDL2_SO}. Run wheel/build-wheel.sh first (see README).")
endif()

add_library(SDL2 SHARED IMPORTED)
set_target_properties(SDL2 PROPERTIES IMPORTED_LOCATION "${SDL2_SO}")

# Becomes libpymain.so: SDLActivity dlopen()s it and calls SDL_main on its SDLThread.
add_library(pymain SHARED pymain.c)
target_link_libraries(pymain SDL2 log)
# 16 KB page-size compatibility
target_link_options(pymain PRIVATE "-Wl,-z,max-page-size=16384")
