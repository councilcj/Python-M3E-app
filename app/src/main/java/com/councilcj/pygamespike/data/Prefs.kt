package com.councilcj.pygamespike.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

private val Context.store by preferencesDataStore(name = "pydopamine")

const val DEFAULT_IDE_CODE =
    "# Your sandbox. Change me and press Run!\nname = \"Hero\"\nfor i in range(3):\n    print(f\"{name} jumps {i + 1}!\")\n"

data class SrsCard(val box: Int, val due: Long)

private val INTERVALS = intArrayOf(0, 1, 3, 7, 14, 30)

private fun parseSrs(s: String?): Map<String, SrsCard> = try {
    val o = JSONObject(s ?: "{}")
    o.keys().asSequence().associateWith { k -> o.getJSONArray(k).let { SrsCard(it.getInt(0), it.getLong(1)) } }
} catch (_: Throwable) { emptyMap() }

private fun srsJson(m: Map<String, SrsCard>): String =
    JSONObject().also { o -> m.forEach { (k, v) -> o.put(k, JSONArray().put(v.box).put(v.due)) } }.toString()

data class UserState(
    val onboarded: Boolean = false,
    val seedColor: Int = 0xFFFF4081.toInt(),
    val useDynamic: Boolean = false,
    val goal: String = "games",
    val minutes: Int = 5,
    val xp: Int = 0,
    val done: Set<String> = emptySet(),
    val streak: Int = 0,
    val lastDay: Long = -1L,
    val haptics: Boolean = true,
    val sound: Boolean = true,
    val perf: String = "auto", // auto | full | low
    val layout: String = "auto", // auto | phone | tablet
    val srs: Map<String, SrsCard> = emptyMap(),
    val ideCode: String = DEFAULT_IDE_CODE,
    val project: String = "",
    val bRepo: String = "",
    val bName: String = "",
    val bTool: String = "pyinstaller",
    val bMode: String = "onefile",
    val bTargets: Set<String> = setOf("windows", "linux", "macos"),
)

class Prefs(private val ctx: Context) {
    private val kOnboarded = booleanPreferencesKey("onboarded")
    private val kSeed = intPreferencesKey("seed")
    private val kDynamic = booleanPreferencesKey("dynamic")
    private val kGoal = stringPreferencesKey("goal")
    private val kMinutes = intPreferencesKey("minutes")
    private val kXp = intPreferencesKey("xp")
    private val kDone = stringSetPreferencesKey("done")
    private val kStreak = intPreferencesKey("streak")
    private val kLastDay = longPreferencesKey("last_day")
    private val kHaptics = booleanPreferencesKey("haptics")
    private val kIde = stringPreferencesKey("ide_code")
    private val kSound = booleanPreferencesKey("sound")
    private val kPerf = stringPreferencesKey("perf")
    private val kLayout = stringPreferencesKey("layout")
    private val kSrs = stringPreferencesKey("srs")
    private val kProject = stringPreferencesKey("project")
    private val kBRepo = stringPreferencesKey("b_repo")
    private val kBName = stringPreferencesKey("b_name")
    private val kBTool = stringPreferencesKey("b_tool")
    private val kBMode = stringPreferencesKey("b_mode")
    private val kBTargets = stringSetPreferencesKey("b_targets")

    val state: Flow<UserState> = ctx.store.data.map { p ->
        val d = UserState()
        UserState(
            onboarded = p[kOnboarded] ?: d.onboarded,
            seedColor = p[kSeed] ?: d.seedColor,
            useDynamic = p[kDynamic] ?: d.useDynamic,
            goal = p[kGoal] ?: d.goal,
            minutes = p[kMinutes] ?: d.minutes,
            xp = p[kXp] ?: d.xp,
            done = p[kDone] ?: d.done,
            streak = p[kStreak] ?: d.streak,
            lastDay = p[kLastDay] ?: d.lastDay,
            haptics = p[kHaptics] ?: d.haptics,
            sound = p[kSound] ?: d.sound,
            perf = p[kPerf] ?: d.perf,
            layout = p[kLayout] ?: d.layout,
            srs = parseSrs(p[kSrs]),
            ideCode = p[kIde] ?: d.ideCode,
            project = p[kProject] ?: d.project,
            bRepo = p[kBRepo] ?: d.bRepo,
            bName = p[kBName] ?: d.bName,
            bTool = p[kBTool] ?: d.bTool,
            bMode = p[kBMode] ?: d.bMode,
            bTargets = p[kBTargets] ?: d.bTargets,
        )
    }

    suspend fun setSeed(c: Int) { ctx.store.edit { it[kSeed] = c; it[kDynamic] = false } }
    suspend fun setDynamic(v: Boolean) { ctx.store.edit { it[kDynamic] = v } }
    suspend fun setGoal(g: String) { ctx.store.edit { it[kGoal] = g } }
    suspend fun setMinutes(m: Int) { ctx.store.edit { it[kMinutes] = m } }
    suspend fun setHaptics(v: Boolean) { ctx.store.edit { it[kHaptics] = v } }
    /** Everything saved in the app's preferences as one JSON text (no secrets: the GitHub token lives elsewhere). */
    suspend fun exportJson(): String {
        val out = JSONObject()
        ctx.store.data.first().asMap().forEach { (k, v) ->
            val e = JSONObject()
            when (v) {
                is Boolean -> e.put("t", "b").put("v", v)
                is Int -> e.put("t", "i").put("v", v)
                is Long -> e.put("t", "l").put("v", v)
                is String -> e.put("t", "s").put("v", v)
                is Set<*> -> e.put("t", "ss").put("v", JSONArray(v.map { it.toString() }))
                else -> return@forEach
            }
            out.put(k.name, e)
        }
        return JSONObject().put("app", "PyDopamine").put("format", 1).put("exported", System.currentTimeMillis()).put("prefs", out).toString(2)
    }

    /** Replaces the saved progress with a file made by [exportJson]. Returns an error message, or null on success. */
    suspend fun importJson(text: String): String? {
        val root = try { JSONObject(text) } catch (_: Exception) { return "That file isn't a PyDopamine progress file." }
        if (root.optString("app") != "PyDopamine" || root.optJSONObject("prefs") == null) return "That file isn't a PyDopamine progress file."
        val o = root.getJSONObject("prefs")
        ctx.store.edit { p ->
            p.clear()
            o.keys().forEach { name ->
                val e = o.getJSONObject(name)
                when (e.getString("t")) {
                    "b" -> p[booleanPreferencesKey(name)] = e.getBoolean("v")
                    "i" -> p[intPreferencesKey(name)] = e.getInt("v")
                    "l" -> p[longPreferencesKey(name)] = e.getLong("v")
                    "s" -> p[stringPreferencesKey(name)] = e.getString("v")
                    "ss" -> p[stringSetPreferencesKey(name)] = e.getJSONArray("v").let { a -> List(a.length()) { a.getString(it) }.toSet() }
                }
            }
        }
        return null
    }

    suspend fun setProject(v: String) { ctx.store.edit { it[kProject] = v } }
    suspend fun setBuild(repo: String, name: String, tool: String, mode: String, targets: Set<String>) {
        ctx.store.edit { it[kBRepo] = repo; it[kBName] = name; it[kBTool] = tool; it[kBMode] = mode; it[kBTargets] = targets }
    }
    suspend fun setLayout(v: String) { ctx.store.edit { it[kLayout] = v } }
    suspend fun setPerf(v: String) { ctx.store.edit { it[kPerf] = v } }
    suspend fun setSound(v: Boolean) { ctx.store.edit { it[kSound] = v } }
    suspend fun saveIde(code: String) { ctx.store.edit { it[kIde] = code } }
    suspend fun finishOnboarding() { ctx.store.edit { it[kOnboarded] = true } }
    suspend fun reset() { ctx.store.edit { it.clear() } }

    private fun touchStreak(p: androidx.datastore.preferences.core.MutablePreferences) {
        val today = LocalDate.now().toEpochDay()
        val last = p[kLastDay] ?: -1L
        p[kStreak] = when {
            last == today -> p[kStreak] ?: 1
            last == today - 1 -> (p[kStreak] ?: 0) + 1
            else -> 1
        }
        p[kLastDay] = today
    }

    /** Adds XP and records the lesson/boss id as done. */
    suspend fun award(id: String, gained: Int) {
        ctx.store.edit { p ->
            p[kXp] = (p[kXp] ?: 0) + gained
            p[kDone] = (p[kDone] ?: emptySet()) + id
            touchStreak(p)
        }
    }

    suspend fun addXp(gained: Int) {
        ctx.store.edit { p -> p[kXp] = (p[kXp] ?: 0) + gained; touchStreak(p) }
    }

    /** New lesson drills become due today (Leitner box 0). */
    suspend fun enqueueCards(ids: List<String>) {
        ctx.store.edit { p ->
            val m = parseSrs(p[kSrs]).toMutableMap()
            val today = LocalDate.now().toEpochDay()
            ids.forEach { if (it !in m) m[it] = SrsCard(0, today) }
            p[kSrs] = srsJson(m)
        }
    }

    /** Right first try: climb a box and wait longer. Wrong: back to box 0. */
    suspend fun gradeCards(results: Map<String, Boolean>) {
        ctx.store.edit { p ->
            val m = parseSrs(p[kSrs]).toMutableMap()
            val today = LocalDate.now().toEpochDay()
            results.forEach { (id, ok) ->
                val c = m[id] ?: SrsCard(0, today)
                val box = if (ok) (c.box + 1).coerceAtMost(INTERVALS.size - 1) else 0
                m[id] = SrsCard(box, today + INTERVALS[box])
            }
            p[kSrs] = srsJson(m)
        }
    }
}
