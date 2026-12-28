package com.councilcj.pygamespike.data

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class Resp(val code: Int, val text: String) {
    val json: JSONObject? get() = try { JSONObject(text) } catch (_: Exception) { null }
    val ok get() = code in 200..299
    val message get() = json?.optString("message") ?: text.take(200)
}

data class BuildJob(val name: String, val status: String, val conclusion: String?)
data class BuildRun(val id: Long, val status: String, val conclusion: String?, val url: String, val jobs: List<BuildJob>)
data class Artifact(val id: Long, val name: String, val bytes: Long)

/** Minimal GitHub REST client (Git Data API push + Actions status + artifact download). */
class GitHub(private val token: String) {
    private fun open(path: String, method: String): HttpURLConnection {
        val c = URL(if (path.startsWith("http")) path else "https://api.github.com$path").openConnection() as HttpURLConnection
        c.requestMethod = method
        c.connectTimeout = 20000; c.readTimeout = 60000
        c.setRequestProperty("Authorization", "Bearer $token")
        c.setRequestProperty("Accept", "application/vnd.github+json")
        c.setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
        c.setRequestProperty("User-Agent", "PyDopamine")
        return c
    }

    suspend fun call(method: String, path: String, body: JSONObject? = null): Resp = withContext(Dispatchers.IO) {
        try {
            val c = open(path, method)
            if (body != null) {
                c.doOutput = true
                c.setRequestProperty("Content-Type", "application/json")
                c.outputStream.use { it.write(body.toString().toByteArray()) }
            }
            val code = c.responseCode
            val stream = if (code < 400) c.inputStream else c.errorStream
            Resp(code, stream?.bufferedReader()?.readText() ?: "")
        } catch (e: Exception) { Resp(-1, e.message ?: "network error") }
    }

    /** Creates the repo (private, with a README) if it doesn't exist. Returns an error or null. */
    suspend fun ensureRepo(repo: String): String? {
        val r = call("GET", "/repos/$repo")
        if (r.ok) return null
        if (r.code != 404) return "Can't read $repo: ${r.message}"
        val name = repo.substringAfter("/")
        val c = call("POST", "/user/repos", JSONObject().put("name", name).put("private", true).put("auto_init", true))
        return if (c.ok) null else "Couldn't create $repo: ${c.message}"
    }

    /** One commit with exactly [files] on [branch]. Returns the commit sha or throws with a readable message. */
    suspend fun pushFiles(repo: String, branch: String, files: Map<String, ByteArray>, message: String): String {
        val info = call("GET", "/repos/$repo")
        if (!info.ok) error("Can't read $repo: ${info.message}")
        val default = info.json!!.getString("default_branch")
        val existing = call("GET", "/repos/$repo/git/ref/heads/$branch")
        val exists = existing.ok
        val baseRef = if (exists) existing else call("GET", "/repos/$repo/git/ref/heads/$default")
        if (!baseRef.ok) error("Can't read branch: ${baseRef.message}")
        val parent = baseRef.json!!.getJSONObject("object").getString("sha")

        val tree = JSONArray()
        for ((path, data) in files) {
            val b = call("POST", "/repos/$repo/git/blobs",
                JSONObject().put("content", Base64.encodeToString(data, Base64.NO_WRAP)).put("encoding", "base64"))
            if (b.code != 201) error("Upload failed for $path: ${b.message}")
            tree.put(JSONObject().put("path", path).put("mode", "100644").put("type", "blob").put("sha", b.json!!.getString("sha")))
        }
        val t = call("POST", "/repos/$repo/git/trees", JSONObject().put("tree", tree))
        if (t.code != 201) error("Tree failed: ${t.message}")
        val c = call("POST", "/repos/$repo/git/commits",
            JSONObject().put("message", message).put("tree", t.json!!.getString("sha")).put("parents", JSONArray().put(parent)))
        if (c.code != 201) error("Commit failed: ${c.message}")
        val sha = c.json!!.getString("sha")
        // HttpURLConnection has no PATCH, so replace the ref instead of updating it.
        if (exists) call("DELETE", "/repos/$repo/git/refs/heads/$branch")
        val r = call("POST", "/repos/$repo/git/refs", JSONObject().put("ref", "refs/heads/$branch").put("sha", sha))
        if (r.code != 201) error("Branch update failed: ${r.message} (token needs Contents + Workflows write)")
        return sha
    }

    suspend fun runFor(repo: String, sha: String): Long? {
        val r = call("GET", "/repos/$repo/actions/runs?head_sha=$sha")
        return r.json?.optJSONArray("workflow_runs")?.takeIf { it.length() > 0 }?.getJSONObject(0)?.getLong("id")
    }

    suspend fun status(repo: String, runId: Long): BuildRun? {
        val run = call("GET", "/repos/$repo/actions/runs/$runId").json ?: return null
        val jobs = call("GET", "/repos/$repo/actions/runs/$runId/jobs").json?.optJSONArray("jobs") ?: JSONArray()
        return BuildRun(
            runId, run.getString("status"), run.optString("conclusion").takeIf { it.isNotEmpty() && it != "null" }, run.getString("html_url"),
            List(jobs.length()) {
                val j = jobs.getJSONObject(it)
                BuildJob(j.getString("name"), j.getString("status"), j.optString("conclusion").takeIf { c -> c.isNotEmpty() && c != "null" })
            },
        )
    }

    suspend fun artifacts(repo: String, runId: Long): List<Artifact> {
        val a = call("GET", "/repos/$repo/actions/runs/$runId/artifacts").json?.optJSONArray("artifacts") ?: return emptyList()
        return List(a.length()) { a.getJSONObject(it).let { x -> Artifact(x.getLong("id"), x.getString("name"), x.getLong("size_in_bytes")) } }
    }

    /** Downloads an artifact zip into [out]. The redirect target must not receive our Authorization header. */
    suspend fun download(repo: String, artifactId: Long, out: File): String? = withContext(Dispatchers.IO) {
        try {
            val c = open("/repos/$repo/actions/artifacts/$artifactId/zip", "GET")
            c.instanceFollowRedirects = false
            val loc = if (c.responseCode in 300..399) c.getHeaderField("Location") else null
            val stream = if (loc != null) (URL(loc).openConnection() as HttpURLConnection).apply { connectTimeout = 20000; readTimeout = 120000 }.inputStream
            else if (c.responseCode < 400) c.inputStream else return@withContext "Download failed (${c.responseCode})"
            stream.use { i -> out.outputStream().use { o -> i.copyTo(o) } }
            null
        } catch (e: Exception) { "Download failed: ${e.message}" }
    }
}
