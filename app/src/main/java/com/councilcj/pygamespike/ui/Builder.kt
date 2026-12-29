package com.councilcj.pygamespike.ui

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.councilcj.pygamespike.AppViewModel
import com.councilcj.pygamespike.data.Artifact
import com.councilcj.pygamespike.data.BuildRun
import com.councilcj.pygamespike.data.GitHub
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

private val TARGETS = listOf("windows" to "🪟 Windows (.exe)", "macos" to "🍎 macOS", "linux" to "🐧 Linux", "android" to "🤖 Android (.apk)")

private fun jobIcon(status: String, conclusion: String?) = when {
    status == "queued" || status == "waiting" || status == "pending" -> "🕒"
    status == "in_progress" -> "⏳"
    conclusion == "success" -> "✅"
    conclusion == "skipped" -> "⏭️"
    conclusion == null -> "⏳"
    else -> "❌"
}

private fun saveToDownloads(ctx: Context, file: File, displayName: String): String {
    return if (Build.VERSION.SDK_INT >= 29) {
        val v = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, displayName)
            put(MediaStore.Downloads.MIME_TYPE, "application/zip")
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/PyDopamine")
        }
        val uri = ctx.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v)
        if (uri != null) ctx.contentResolver.openOutputStream(uri)?.use { o -> file.inputStream().use { it.copyTo(o) } }
        "Downloads/PyDopamine/$displayName"
    } else {
        val dir = ctx.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: ctx.filesDir
        file.copyTo(File(dir, displayName), overwrite = true)
        "${dir.absolutePath}/$displayName"
    }
}

@Composable
fun BuilderScreen(vm: AppViewModel, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val st by vm.state.collectAsState()
    val s = st ?: return
    val project = s.project.takeIf { it in vm.projects.list() } ?: vm.projects.ensureDefault()

    var repo by remember { mutableStateOf(s.bRepo) }
    var token by remember { mutableStateOf(vm.secrets.githubToken) }
    var name by remember { mutableStateOf(s.bName.ifEmpty { project }) }
    var tool by remember { mutableStateOf(s.bTool) }
    var mode by remember { mutableStateOf(s.bMode) }
    var targets by remember { mutableStateOf(s.bTargets) }
    var orientation by remember { mutableStateOf("landscape") }
    val log = remember { mutableStateListOf<String>() }
    var run by remember { mutableStateOf<BuildRun?>(null) }
    var arts by remember { mutableStateOf<List<Artifact>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var saved by remember { mutableStateOf<String?>(null) }

    fun build() {
        scope.launch {
            busy = true; error = null; run = null; arts = emptyList(); saved = null; log.clear()
            try {
                if (!repo.contains("/") || token.isBlank()) error("Enter a repo like yourname/mygame and a GitHub token.")
                if (targets.isEmpty()) error("Pick at least one target.")
                vm.secrets.githubToken = token
                vm.setBuild(repo.trim(), name, tool, mode, targets)
                val gh = GitHub(token.trim())
                log.add("Checking your repo…")
                gh.ensureRepo(repo.trim())?.let { error(it) }
                log.add("Packing “$project”…")
                val files = linkedMapOf<String, ByteArray>()
                files[".github/workflows/pydopamine-build.yml"] = ctx.assets.open("pydopamine-build.yml").use { it.readBytes() }
                files["pydopamine-build.json"] = JSONObject()
                    .put("name", name).put("projectDir", "project").put("entry", "main.py")
                    .put("targets", JSONArray(targets.toList())).put("tool", tool).put("mode", mode)
                    .put("windowed", "auto").put("orientation", orientation).toString(2).toByteArray()
                vm.projects.collect(project).forEach { (p, b) -> files["project/$p"] = b }
                log.add("Uploading ${files.size} files…")
                val sha = gh.pushFiles(repo.trim(), "pydopamine-build", files, "PyDopamine build: $name")
                log.add("Waiting for GitHub to start the build…")
                var runId: Long? = null
                repeat(30) { if (runId == null) { runId = gh.runFor(repo.trim(), sha); if (runId == null) delay(3000) } }
                val id = runId ?: error("GitHub didn't start a build. Check that Actions are enabled and the token has Workflows permission.")
                log.add("Building in the cloud ☁️")
                var tries = 0
                while (tries++ < 300) {
                    val r = gh.status(repo.trim(), id)
                    if (r != null) run = r
                    if (r?.status == "completed") break
                    delay(7000)
                }
                val fin = run
                if (fin?.status == "completed") {
                    arts = gh.artifacts(repo.trim(), id)
                    log.add(if (fin.conclusion == "success") "Done! ${arts.size} download(s) ready." else "The build finished with: ${fin.conclusion}. See the job list below.")
                } else error("Timed out waiting for the build.")
            } catch (e: Exception) {
                error = e.message ?: "Something went wrong"
            } finally { busy = false }
        }
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).systemBarsPadding()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BouncyButton("←", onBack, big = false, container = MaterialTheme.colorScheme.surfaceVariant, content = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Compiler 📦", style = MaterialTheme.typography.headlineMedium)
            }
            Text("Your phone can't build programs for other systems, so we use free GitHub cloud machines. Your project is sent to a repo you own, built there, and the results come back here.",
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Project: $project", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(name, { name = it }, label = { Text("App name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(repo, { repo = it }, label = { Text("GitHub repo (owner/name)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(token, { token = it }, label = { Text("GitHub token") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
            Text("Token needs: Contents (write), Workflows (write), Actions (read) on that repo. Stored encrypted on this phone${if (vm.secrets.encrypted) "" else " (encryption unavailable here)"}. If the repo doesn't exist it's created as private.",
                color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)

            Text("Build for", style = MaterialTheme.typography.titleLarge)
            TARGETS.forEach { (id, label) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(id in targets, { targets = if (it) targets + id else targets - id })
                    Text(label, Modifier.padding(start = 4.dp))
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(false, {}, enabled = false)
                Column(Modifier.padding(start = 4.dp)) {
                    Text("📱 iOS", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Not available: Apple requires Xcode and a paid signing account, and pygame doesn't run on iOS.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text("How", style = MaterialTheme.typography.titleLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("pyinstaller" to "PyInstaller (fast)", "nuitka" to "Nuitka (true compiler)").forEach { (id, l) ->
                    BouncyButton(l, { tool = id }, big = false,
                        container = if (tool == id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        content = if (tool == id) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("onefile" to "Single file", "folder" to "Folder").forEach { (id, l) ->
                    BouncyButton(l, { mode = id }, big = false,
                        container = if (mode == id) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant,
                        content = if (mode == id) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
                listOf("landscape" to "↔ Landscape", "portrait" to "↕ Portrait").forEach { (id, l) ->
                    BouncyButton(l, { orientation = id }, big = false,
                        container = if (orientation == id) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surfaceVariant,
                        content = if (orientation == id) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text("Orientation applies to the Android app.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

            BouncyButton(if (busy) "Building…" else "Build in the cloud ☁️", { build() }, Modifier.fillMaxWidth(), enabled = !busy)
            error?.let { Text("⚠️ $it", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyLarge) }
            log.forEach { Text("• $it") }

            run?.let { r ->
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Build status", style = MaterialTheme.typography.titleLarge)
                    r.jobs.forEach { j -> Text("${jobIcon(j.status, j.conclusion)}  ${j.name}") }
                    BouncyButton("Open on GitHub", { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(r.url))) }, big = false,
                        container = MaterialTheme.colorScheme.surfaceVariant, content = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            arts.forEach { a ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.tertiaryContainer).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(a.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onTertiaryContainer)
                        Text("${a.bytes / 1024} KB zip", color = MaterialTheme.colorScheme.onTertiaryContainer)
                    }
                    BouncyButton("Download", {
                        scope.launch {
                            val tmp = File(ctx.cacheDir, "${a.name}.zip")
                            val err = GitHub(token.trim()).download(repo.trim(), a.id, tmp)
                            saved = err ?: "Saved to " + saveToDownloads(ctx, tmp, "${a.name}.zip")
                        }
                    }, big = false)
                }
            }
            saved?.let { Text(it, color = MaterialTheme.colorScheme.tertiary) }
            if (arts.isNotEmpty()) Text("Windows .exe and macOS/Linux files are unsigned, so your system may warn you the first time. Android: allow installs from unknown sources.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(40.dp))
        }
    }
}
