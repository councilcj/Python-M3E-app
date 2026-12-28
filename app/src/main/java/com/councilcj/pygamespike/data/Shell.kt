package com.councilcj.pygamespike.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedWriter
import java.io.File
import java.util.concurrent.TimeUnit

/** A persistent shell process (no TTY): `sh` for the normal terminal, `su` for the root terminal. */
class ShellSession(private val cmd: List<String>, private val cwd: File?) {
    private var proc: Process? = null
    private var writer: BufferedWriter? = null
    val output = MutableSharedFlow<String>(extraBufferCapacity = 512)

    /** Returns an error message, or null when the session started. */
    fun start(scope: CoroutineScope): String? {
        try {
            proc = ProcessBuilder(cmd).directory(cwd).redirectErrorStream(true).start()
        } catch (e: Exception) {
            return e.message ?: "could not start ${cmd.first()}"
        }
        writer = proc!!.outputStream.bufferedWriter()
        scope.launch(Dispatchers.IO) {
            try { proc!!.inputStream.bufferedReader().forEachLine { output.tryEmit(it) } } catch (_: Exception) {}
            output.tryEmit("[session ended]")
        }
        return null
    }

    fun send(line: String) {
        try { writer?.apply { write(line); newLine(); flush() } } catch (_: Exception) { output.tryEmit("[session closed]") }
    }

    fun stop() { try { proc?.destroy() } catch (_: Exception) {} }
}

object Root {
    /** null = root works; otherwise a human-readable reason it doesn't. */
    suspend fun probe(): String? = withContext(Dispatchers.IO) {
        try {
            val p = ProcessBuilder("su", "-c", "id").redirectErrorStream(true).start()
            val out = p.inputStream.bufferedReader().readText()
            if (!p.waitFor(20, TimeUnit.SECONDS)) { p.destroy(); return@withContext "Root request timed out. Did you tap Deny or ignore the prompt?" }
            if ("uid=0" in out) null else "su ran but didn't grant root: ${out.take(120)}"
        } catch (e: Exception) {
            "No root found (${e.message}). Install Magisk or KernelSU and allow PyDopamine."
        }
    }

    /** One-shot root command, output merged. */
    suspend fun exec(cmd: String, timeoutSec: Long = 20): String = withContext(Dispatchers.IO) {
        try {
            val p = ProcessBuilder("su", "-c", cmd).redirectErrorStream(true).start()
            val out = p.inputStream.bufferedReader().readText()
            if (!p.waitFor(timeoutSec, TimeUnit.SECONDS)) { p.destroy(); out + "\n[timed out]" } else out
        } catch (e: Exception) { "error: ${e.message}" }
    }
}

enum class Verdict { OK, CONFIRM, BLOCK }
data class Check(val verdict: Verdict, val reason: String = "")

/** Same block rules as rootlib.py, plus a "are you sure?" tier for risky-but-legitimate commands. */
object RootGuard {
    private val block = listOf(
        Regex("""\brm\s+(-\w+\s+)*(/|/\*|/system\b|/vendor\b|/product\b|/data|/data/\*|/sdcard|/storage)(\s|$)""") to "deletes system or user data",
        Regex("""\bdd\b[^|;]*\bof=/dev/""") to "writes raw to a device",
        Regex(""">\s*/dev/(block|mmcblk|sd[a-z]|nvme)""") to "writes raw to a device",
        Regex("""\bmkfs(\.\w+)?\b|\bformat\b|\bwipe\b|\bblkdiscard\b""") to "formats or wipes storage",
        Regex("""\bfastboot\b|\bflash_image\b|\bflashing\b|\bmagiskboot\b""") to "flashes partitions",
        Regex("""\bchmod\s+(-\w+\s+)*[0-7]*7[0-7]*\s+/(\s|$)|\bchown\s+-R\s+\S+\s+/(\s|$)""") to "changes permissions on the whole system",
        Regex("""\breboot\s+(bootloader|edl|download)\b""") to "reboots into the bootloader",
        Regex(""":\(\)\s*\{""") to "is a fork bomb",
    )
    private val confirm = Regex("""\b(rm|mv|chmod|chown|mount|umount|setenforce|reboot|pm\s+(uninstall|disable|clear)|svc|settings\s+put|resetprop|setprop|kill|killall|am\s+force-stop)\b""")

    fun check(cmd: String): Check {
        block.firstOrNull { it.first.containsMatchIn(cmd) }?.let { return Check(Verdict.BLOCK, it.second) }
        if (confirm.containsMatchIn(cmd)) return Check(Verdict.CONFIRM, "changes your system")
        return Check(Verdict.OK)
    }
}
