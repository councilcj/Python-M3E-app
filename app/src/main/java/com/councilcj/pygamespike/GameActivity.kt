package com.councilcj.pygamespike

import android.os.Bundle
import android.util.Log
import android.view.ViewGroup
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalSavedStateRegistryOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.chaquo.python.Python
import org.libsdl.app.SDLActivity

/**
 * Path A: SDLActivity (a plain android.app.Activity) owns SDL init and the SDLSurface; we then
 * re-parent SDL's own layout (the RelativeLayout containing the SDLSurface SurfaceView) into a
 * Compose AndroidView. SDLActivity is not a ComponentActivity, so we implement the three owners
 * Compose needs and publish them both as view-tree owners and as CompositionLocals.
 */
class GameActivity : SDLActivity(), LifecycleOwner, SavedStateRegistryOwner, ViewModelStoreOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateController = SavedStateRegistryController.create(this)
    private val store = ViewModelStore()

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry
    override val viewModelStore: ViewModelStore get() = store

    // SDL2 and its add-ons first, then libpymain.so (last entry is what SDLMain dlopen()s for SDL_main).
    override fun getLibraries(): Array<String> = arrayOf("SDL2", "SDL2_image", "SDL2_mixer", "SDL2_ttf", "pymain")

    override fun onCreate(savedInstanceState: Bundle?) {
        savedStateController.performAttach()
        savedStateController.performRestore(savedInstanceState)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)

        scriptPath = intent?.getStringExtra(EXTRA_SCRIPT) ?: bundledGame()
        super.onCreate(savedInstanceState) // SDL: loads libs, creates mSurface + mLayout, setContentView(mLayout)
        if (mBrokenLibraries) {
            Log.e(TAG, "SDL libraries failed to load; see SDL's own dialog / logcat. Not hosting in Compose.")
            return
        }

        val sdlRoot: ViewGroup = mLayout
        (sdlRoot.parent as? ViewGroup)?.removeView(sdlRoot)

        val decor = window.decorView
        decor.setViewTreeLifecycleOwner(this)
        decor.setViewTreeSavedStateRegistryOwner(this)
        decor.setViewTreeViewModelStoreOwner(this)

        val owner = this
        setContentView(ComposeView(this).apply {
            setContent {
                CompositionLocalProvider(
                    LocalLifecycleOwner provides owner,
                    LocalSavedStateRegistryOwner provides owner,
                    LocalViewModelStoreOwner provides owner,
                ) {
                    AndroidView(factory = { sdlRoot }, modifier = Modifier.fillMaxSize())
                }
            }
        })
    }

    /** Standalone builds ship the user's project in assets/game; unpack it and run its main.py. */
    private fun bundledGame(): String? = try {
        if (assets.list("game").isNullOrEmpty()) null
        else {
            val dst = java.io.File(filesDir, "bundled_game").apply { deleteRecursively() }
            copyAssets("game", dst)
            java.io.File(dst, "main.py").absolutePath
        }
    } catch (t: Throwable) { Log.e(TAG, "bundled game failed", t); null }

    private fun copyAssets(path: String, dst: java.io.File) {
        val kids = assets.list(path) ?: emptyArray()
        if (kids.isNotEmpty()) {
            dst.mkdirs()
            kids.forEach { copyAssets("$path/$it", java.io.File(dst, it)) }
        } else try {
            dst.parentFile?.mkdirs()
            assets.open(path).use { i -> dst.outputStream().use { o -> i.copyTo(o) } }
        } catch (_: java.io.FileNotFoundException) { dst.mkdirs() }
    }

    override fun onStart() { super.onStart(); lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START) }
    override fun onResume() { super.onResume(); lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME) }
    override fun onPause() { lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE); super.onPause() }
    override fun onStop() { lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP); super.onStop() }
    override fun onDestroy() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        if (isFinishing) store.clear()
        super.onDestroy()
    }
    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        savedStateController.performSave(outState)
    }

    companion object {
        private const val TAG = "GameActivity"

        const val EXTRA_SCRIPT = "script"
        @Volatile var scriptPath: String? = null

        /** Called from native SDL_main (pymain.c) on SDLThread. Output goes to logcat tag python.stdout. */
        @JvmStatic
        fun runPython() {
            try {
                PyApp.awaitPython()
                Python.getInstance().getModule("game_runner").callAttr("run", scriptPath ?: "")
            } catch (t: Throwable) {
                Log.e(TAG, "game_runner.run() failed", t)
            }
        }
    }
}
