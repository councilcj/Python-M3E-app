package com.councilcj.pygamespike

import android.app.Application
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import java.util.concurrent.CountDownLatch

class PyApp : Application() {
    override fun onCreate() {
        super.onCreate()
        com.councilcj.pygamespike.data.Curriculum.load(this)
        // Python takes a moment to start; do it off the main thread so the first screen appears right away.
        Thread({
            try {
                // Console lessons may `import pygame` outside GameActivity, so load the SDL libs first.
                for (lib in listOf("SDL2", "SDL2_image", "SDL2_mixer", "SDL2_ttf")) { try { System.loadLibrary(lib) } catch (_: Throwable) {} }
                if (!Python.isStarted()) Python.start(AndroidPlatform(this))
            } finally {
                ready.countDown()
            }
        }, "py-boot").start()
    }

    companion object {
        private val ready = CountDownLatch(1)

        /** Blocks (call from a background thread) until the Python runtime has finished starting. */
        fun awaitPython() { ready.await() }
    }
}
