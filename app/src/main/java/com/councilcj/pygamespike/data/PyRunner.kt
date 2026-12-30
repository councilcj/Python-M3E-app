package com.councilcj.pygamespike.data

import com.chaquo.python.Python
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class FixAction(val kind: String, val line: Int, val old: String, val new: String)
data class PyError(val line: Int, val headline: String, val tip: String, val fix: FixAction?, val raw: String)
data class RunResult(val ok: Boolean, val stdout: String, val error: PyError?)

class PyRunner {
    suspend fun run(code: String, inputs: List<String> = emptyList(), timeoutSec: Double = 5.0, cwd: String = ""): RunResult =
        withContext(Dispatchers.Default) {
            try {
                com.councilcj.pygamespike.PyApp.awaitPython()
                val json = Python.getInstance().getModule("runner")
                    .callAttr("run_code", code, JSONArray(inputs).toString(), timeoutSec, cwd)
                    .toString()
                parse(JSONObject(json))
            } catch (t: Throwable) {
                RunResult(false, "", PyError(0, "The Python engine hiccuped.", t.message ?: "Try again.", null, t.toString()))
            }
        }

    suspend fun replStart(cwd: String): String = withContext(Dispatchers.Default) {
        try { com.councilcj.pygamespike.PyApp.awaitPython(); Python.getInstance().getModule("repl").callAttr("start", cwd).toString() } catch (t: Throwable) { "Python REPL failed: ${t.message}" }
    }

    /** Sends one line to the persistent console. Returns (output, needsMoreInput). */
    suspend fun replSend(line: String): Pair<String, Boolean> = withContext(Dispatchers.Default) {
        try {
            com.councilcj.pygamespike.PyApp.awaitPython()
            val o = JSONObject(Python.getInstance().getModule("repl").callAttr("send", line).toString())
            o.optString("out") to o.optBoolean("more")
        } catch (t: Throwable) { "error: ${t.message}\n" to false }
    }

    fun setRootUnlocked(v: Boolean) {
        try { if (Python.isStarted()) Python.getInstance().getModule("rootlib").put("UNLOCKED", v) } catch (_: Throwable) {}
    }

    private fun parse(o: JSONObject): RunResult {
        val e = o.optJSONObject("error")
        val err = e?.let {
            val f = it.optJSONObject("fix")
            PyError(
                line = it.optInt("line"),
                headline = it.optString("headline"),
                tip = it.optString("tip"),
                fix = f?.let { fx -> FixAction(fx.optString("kind"), fx.optInt("line"), fx.optString("old"), fx.optString("new")) },
                raw = it.optString("raw"),
            )
        }
        return RunResult(o.optBoolean("ok"), o.optString("stdout"), err)
    }

    companion object {
        fun applyFix(code: String, fix: FixAction): String {
            val lines = code.split("\n").toMutableList()
            val i = fix.line - 1
            if (i !in lines.indices) return code
            lines[i] = when (fix.kind) {
                "append" -> lines[i].trimEnd() + fix.new
                "replace" -> if (fix.old.isNotEmpty() && lines[i].contains(fix.old)) lines[i].replaceFirst(fix.old, fix.new) else fix.new
                else -> lines[i]
            }
            return lines.joinToString("\n")
        }
    }
}
