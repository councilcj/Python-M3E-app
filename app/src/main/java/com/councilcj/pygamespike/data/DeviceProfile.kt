package com.councilcj.pygamespike.data

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import java.io.File

data class DeviceInfo(
    val ramGb: Float, val cores: Int, val sdk: Int, val maxMhz: Int?, val memClassMb: Int,
    val signs: List<String>, val lowEnd: Boolean,
) {
    fun describe(): String = buildString {
        append("%.1f GB RAM · %d cores · Android SDK %d".format(ramGb, cores, sdk))
        maxMhz?.let { append(" · $it MHz max") }
    }
}

/** Decides whether this phone should get the lightweight UI. */
object DeviceProfile {
    private const val GIB = 1024L * 1024L * 1024L
    // Phones sold as "3 GB" report about 2.7-3.0 GiB; "4 GB" phones report about 3.5+ GiB.
    private val RAM_LIMIT = (3.3 * GIB).toLong()
    private val RAM_VERY_LOW = (2.2 * GIB).toLong()

    /**
     * Low-end when: Android flags it low-RAM, OR RAM is about 2 GB or less,
     * OR RAM is about 3 GB or less AND at least one other sign of a weak device is present.
     */
    fun decide(totalMem: Long, lowRamFlag: Boolean, cores: Int, maxKhz: Int?, sdk: Int, memClassMb: Int): Pair<Boolean, List<String>> {
        val signs = mutableListOf<String>()
        if (lowRamFlag) signs += "Android marks it as a low-RAM device"
        if (cores <= 4) signs += "only $cores CPU cores"
        if (maxKhz != null && maxKhz <= 2_000_000) signs += "slow CPU (${maxKhz / 1000} MHz max)"
        if (sdk <= 29) signs += "older Android (SDK $sdk)"
        if (memClassMb <= 192) signs += "small per-app memory limit ($memClassMb MB)"
        val low = lowRamFlag || totalMem <= RAM_VERY_LOW || (totalMem <= RAM_LIMIT && signs.isNotEmpty())
        return low to signs
    }

    fun detect(ctx: Context): DeviceInfo {
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        val cores = Runtime.getRuntime().availableProcessors()
        val maxKhz = try {
            (0 until cores).mapNotNull { i ->
                File("/sys/devices/system/cpu/cpu$i/cpufreq/cpuinfo_max_freq").takeIf { it.canRead() }?.readText()?.trim()?.toIntOrNull()
            }.maxOrNull()
        } catch (_: Throwable) { null }
        val (low, signs) = decide(mi.totalMem, am.isLowRamDevice, cores, maxKhz, Build.VERSION.SDK_INT, am.memoryClass)
        return DeviceInfo(mi.totalMem.toFloat() / GIB, cores, Build.VERSION.SDK_INT, maxKhz?.div(1000), am.memoryClass, signs, low)
    }
}
