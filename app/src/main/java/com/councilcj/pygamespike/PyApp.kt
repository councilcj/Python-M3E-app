package com.councilcj.pygamespike

import android.app.Application
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform

class PyApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Console lessons may `import pygame` outside GameActivity, so make sure libSDL2 is already loaded.
        for (lib in listOf("SDL2", "SDL2_image", "SDL2_mixer", "SDL2_ttf")) { try { System.loadLibrary(lib) } catch (_: Throwable) {} }
        com.councilcj.pygamespike.data.Curriculum.load(this)
        if (!Python.isStarted()) Python.start(AndroidPlatform(this))
    }
}
