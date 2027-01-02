package com.councilcj.pygamespike

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.councilcj.pygamespike.data.Curriculum
import com.councilcj.pygamespike.data.Lesson
import com.councilcj.pygamespike.data.Prefs
import com.councilcj.pygamespike.data.PyRunner
import com.councilcj.pygamespike.data.Rank
import com.councilcj.pygamespike.data.Ranks
import com.councilcj.pygamespike.data.UserState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

data class Award(val gained: Int, val before: Rank, val after: Rank, val firstTime: Boolean)

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = Prefs(app)
    val runner = PyRunner()
    val projects = com.councilcj.pygamespike.data.ProjectStore(app)
    val secrets = com.councilcj.pygamespike.data.Secrets(app)
    /** Root stays locked until the user unlocks it again after every app start. */
    var rootUnlocked by androidx.compose.runtime.mutableStateOf(false)

    val state: StateFlow<UserState?> =
        prefs.state.map<UserState, UserState?> { it }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun setSeed(c: Color) = viewModelScope.launch { prefs.setSeed(c.toArgb()) }
    fun setDynamic(v: Boolean) = viewModelScope.launch { prefs.setDynamic(v) }
    fun setGoal(g: String) = viewModelScope.launch { prefs.setGoal(g) }
    fun setMinutes(m: Int) = viewModelScope.launch { prefs.setMinutes(m) }
    fun setHaptics(v: Boolean) = viewModelScope.launch { prefs.setHaptics(v) }
    fun setProject(v: String) = viewModelScope.launch { prefs.setProject(v) }
    fun setBuild(repo: String, name: String, tool: String, mode: String, targets: Set<String>) =
        viewModelScope.launch { prefs.setBuild(repo, name, tool, mode, targets) }
    suspend fun exportProgress(): String = prefs.exportJson()
    suspend fun importProgress(text: String): String? = prefs.importJson(text)
    fun setLayout(v: String) = viewModelScope.launch { prefs.setLayout(v) }
    fun setPerf(v: String) = viewModelScope.launch { prefs.setPerf(v) }
    fun setSound(v: Boolean) = viewModelScope.launch { prefs.setSound(v) }
    fun saveIde(code: String) = viewModelScope.launch { prefs.saveIde(code) }
    fun finishOnboarding() = viewModelScope.launch { prefs.finishOnboarding() }
    fun reset() = viewModelScope.launch { prefs.reset() }

    fun award(id: String, xp: Int, onResult: (Award) -> Unit) {
        viewModelScope.launch {
            val st = state.value ?: UserState()
            val first = id !in st.done
            val gained = if (first) xp else 5
            prefs.award(id, gained)
            onResult(Award(gained, Ranks.of(st.xp), Ranks.of(st.xp + gained), first))
        }
    }

    fun awardLesson(lesson: Lesson, bonus: Int, onResult: (Award) -> Unit) {
        award(lesson.id, lesson.xp + bonus, onResult)
        viewModelScope.launch { prefs.enqueueCards(lesson.drills.indices.map { "${lesson.id}#$it" }) }
    }

    /** XP with no "done" tracking (drill sessions can be repeated). */
    fun addXp(xp: Int, onResult: (Award) -> Unit) {
        viewModelScope.launch {
            val st = state.value ?: UserState()
            prefs.addXp(xp)
            onResult(Award(xp, Ranks.of(st.xp), Ranks.of(st.xp + xp), true))
        }
    }

    fun gradeCards(results: Map<String, Boolean>) = viewModelScope.launch { prefs.gradeCards(results) }

    /** Runs any script file in the SDL activity. */
    fun launchFile(ctx: Context, file: File) {
        ctx.startActivity(Intent(ctx, GameActivity::class.java).putExtra(GameActivity.EXTRA_SCRIPT, file.absolutePath))
    }

    /** Runs an existing project's main.py in the SDL activity (assets/ is reachable by relative path). */
    fun launchProject(ctx: Context, name: String) {
        val file = File(projects.dir(name), "main.py")
        ctx.startActivity(Intent(ctx, GameActivity::class.java).putExtra(GameActivity.EXTRA_SCRIPT, file.absolutePath))
    }

    /** A fresh, private folder for one lesson run (console lessons can safely read and write files here). */
    fun sandbox(key: String, files: Map<String, String>): File {
        val d = File(getApplication<Application>().filesDir, "sandbox/${key.hashCode()}")
        d.deleteRecursively(); d.mkdirs()
        files.forEach { (n, t) -> File(d, n).apply { parentFile?.mkdirs() }.writeText(t) }
        return d
    }

    /** Writes the script to app storage and starts the SDL-powered GameActivity. */
    fun launchGame(ctx: Context, name: String, code: String, files: Map<String, String> = emptyMap()) {
        val dir = File(ctx.filesDir, "projects/$name").apply { mkdirs() }
        files.forEach { (n, t) -> File(dir, n).apply { parentFile?.mkdirs() }.writeText(t) }
        val file = File(dir, "main.py").apply { writeText(code) }
        ctx.startActivity(Intent(ctx, GameActivity::class.java).putExtra(GameActivity.EXTRA_SCRIPT, file.absolutePath))
    }

}
