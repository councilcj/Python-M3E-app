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
import kotlinx.coroutines.flow.map
import java.time.LocalDate

private val Context.store by preferencesDataStore(name = "pydopamine")

const val DEFAULT_IDE_CODE =
    "# Your sandbox. Change me and press Run!\nname = \"Hero\"\nfor i in range(3):\n    print(f\"{name} jumps {i + 1}!\")\n"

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
    val ideCode: String = DEFAULT_IDE_CODE,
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
            ideCode = p[kIde] ?: d.ideCode,
        )
    }

    suspend fun setSeed(c: Int) { ctx.store.edit { it[kSeed] = c; it[kDynamic] = false } }
    suspend fun setDynamic(v: Boolean) { ctx.store.edit { it[kDynamic] = v } }
    suspend fun setGoal(g: String) { ctx.store.edit { it[kGoal] = g } }
    suspend fun setMinutes(m: Int) { ctx.store.edit { it[kMinutes] = m } }
    suspend fun setHaptics(v: Boolean) { ctx.store.edit { it[kHaptics] = v } }
    suspend fun saveIde(code: String) { ctx.store.edit { it[kIde] = code } }
    suspend fun finishOnboarding() { ctx.store.edit { it[kOnboarded] = true } }
    suspend fun reset() { ctx.store.edit { it.clear() } }

    /** Adds XP once per lesson (replays give a small bonus) and updates the streak. */
    suspend fun award(lessonId: String, gained: Int) {
        ctx.store.edit { p ->
            p[kXp] = (p[kXp] ?: 0) + gained
            p[kDone] = (p[kDone] ?: emptySet()) + lessonId
            val today = LocalDate.now().toEpochDay()
            val last = p[kLastDay] ?: -1L
            p[kStreak] = when {
                last == today -> p[kStreak] ?: 1
                last == today - 1 -> (p[kStreak] ?: 0) + 1
                else -> 1
            }
            p[kLastDay] = today
        }
    }
}
