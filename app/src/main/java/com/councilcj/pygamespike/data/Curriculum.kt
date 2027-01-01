package com.councilcj.pygamespike.data

import android.content.Context
import androidx.compose.ui.graphics.Color
import org.json.JSONArray
import org.json.JSONObject

data class Rank(val name: String, val minXp: Int, val color: Color, val emoji: String)

object Ranks {
    val all = listOf(
        Rank("Initiate", 0, Color(0xFF9AA0A6), "🌱"),
        Rank("Bronze", 150, Color(0xFFCD7F32), "🥉"),
        Rank("Silver", 600, Color(0xFFC0C7D1), "🥈"),
        Rank("Gold", 1500, Color(0xFFFFC83D), "🥇"),
        Rank("Platinum", 3000, Color(0xFF5CE1E6), "💠"),
        Rank("Diamond", 5200, Color(0xFF7AB8FF), "💎"),
        Rank("Mythic", 8000, Color(0xFFFF4DFF), "🔮"),
    )

    fun of(xp: Int): Rank = all.last { xp >= it.minXp }
    fun next(xp: Int): Rank? = all.firstOrNull { it.minXp > xp }
    fun progress(xp: Int): Float {
        val cur = of(xp)
        val nxt = next(xp) ?: return 1f
        return (xp - cur.minXp).toFloat() / (nxt.minXp - cur.minXp)
    }
}

sealed interface Step
data class Info(val title: String, val body: String, val emoji: String = "✨") : Step
data class Flip(val front: String, val back: String) : Step
data class Quiz(val question: String, val options: List<String>, val answer: Int, val why: String) : Step
data class CodeStep(
    val prompt: String,
    val starter: String,
    val expect: String? = null,
    val exact: String? = null,
    val forbid: String? = null,
    val hint: String = "",
    val inputs: List<String> = emptyList(),
    val game: Boolean = false,
    val solution: String? = null,
    val files: Map<String, String> = emptyMap(),
) : Step
data class Predict(val code: String, val options: List<String>, val answer: Int, val why: String, val files: Map<String, String> = emptyMap()) : Step
data class Fill(val prompt: String, val code: String, val blanks: List<String>, val extra: List<String>) : Step
data class Order(val prompt: String, val lines: List<String>) : Step
data class Bug(val prompt: String, val lines: List<String>, val bad: Int, val why: String) : Step
data class Recall(val prompt: String, val code: String) : Step

data class Lesson(
    val id: String, val title: String, val xp: Int, val steps: List<Step>,
    val drills: List<Step>, val project: Boolean, val seconds: Int,
)
data class Level(val n: Int, val name: String, val blurb: String, val lessons: List<Lesson>, val bossXp: Int)

object Curriculum {
    var levels: List<Level> = emptyList(); private set
    var flat: List<Lesson> = emptyList(); private set

    /** Content lives in assets/curriculum.json (generated + tested by tools/build_curriculum.py). */
    fun load(ctx: Context) {
        if (levels.isNotEmpty()) return
        val txt = ctx.assets.open("curriculum.json").bufferedReader().use { it.readText() }
        levels = JSONObject(txt).getJSONArray("levels").objs().map { lv ->
            Level(
                lv.getInt("n"), lv.getString("name"), lv.getString("blurb"),
                lv.getJSONArray("lessons").objs().map { ls ->
                    Lesson(
                        ls.getString("id"), ls.getString("title"), ls.getInt("xp"),
                        ls.getJSONArray("steps").objs().map(::step),
                        ls.getJSONArray("drills").objs().map(::step),
                        ls.optBoolean("project"), ls.optInt("seconds", 90),
                    )
                },
                lv.optInt("bossXp", 60),
            )
        }
        flat = levels.flatMap { it.lessons }
    }

    private fun JSONArray.strings(): List<String> = List(length()) { getString(it) }
    private fun JSONArray.objs(): List<JSONObject> = List(length()) { getJSONObject(it) }
    private fun JSONObject.optStr(k: String): String? = optString(k, "").takeIf { it.isNotEmpty() }

    private fun extraFiles(o: JSONObject): Map<String, String> =
        o.optJSONObject("files")?.let { f -> f.keys().asSequence().associateWith { f.getString(it) } } ?: emptyMap()

    private fun step(o: JSONObject): Step = when (val t = o.getString("t")) {
        "info" -> Info(o.getString("title"), o.getString("body"), o.optString("emoji", "✨"))
        "flip" -> Flip(o.getString("front"), o.getString("back"))
        "quiz" -> Quiz(o.getString("q"), o.getJSONArray("opts").strings(), o.getInt("ans"), o.getString("why"))
        "code" -> CodeStep(
            o.getString("prompt"), o.getString("starter"), o.optStr("expect"), o.optStr("exact"), o.optStr("forbid"),
            o.optString("hint", ""), o.optJSONArray("inputs")?.strings() ?: emptyList(), o.optBoolean("game"), o.optStr("solution"), extraFiles(o),
        )
        "predict" -> Predict(o.getString("code"), o.getJSONArray("opts").strings(), o.getInt("ans"), o.optString("why", ""), extraFiles(o))
        "fill" -> Fill(o.getString("prompt"), o.getString("code"), o.getJSONArray("blanks").strings(), o.getJSONArray("extra").strings())
        "order" -> Order(o.getString("prompt"), o.getJSONArray("lines").strings())
        "bug" -> Bug(o.getString("prompt"), o.getJSONArray("lines").strings(), o.getInt("bad"), o.getString("why"))
        "recall" -> Recall(o.getString("prompt"), o.getString("code"))
        else -> error("unknown step type $t")
    }

    fun lesson(id: String): Lesson? = flat.firstOrNull { it.id == id }
    fun level(n: Int): Level? = levels.firstOrNull { it.n == n }
    fun nextUp(done: Set<String>): Lesson? = flat.firstOrNull { it.id !in done }
    fun unlocked(done: Set<String>, id: String): Boolean {
        val i = flat.indexOfFirst { it.id == id }
        return i == 0 || (i > 0 && flat[i - 1].id in done) || id in done
    }
    fun bossUnlocked(level: Level, done: Set<String>) = level.lessons.all { it.id in done }

    fun drillsOf(level: Level): List<Pair<String, Step>> =
        level.lessons.flatMap { l -> l.drills.mapIndexed { i, s -> "${l.id}#$i" to s } }

    fun cardStep(id: String): Step? {
        val (lid, idx) = id.split("#").let { it[0] to it.getOrNull(1)?.toIntOrNull() }
        return idx?.let { lesson(lid)?.drills?.getOrNull(it) }
    }
}
