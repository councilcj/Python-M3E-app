package com.councilcj.pygamespike.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.councilcj.pygamespike.AppViewModel
import com.councilcj.pygamespike.data.PyRunner
import com.councilcj.pygamespike.data.RunResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun IdeScreen(vm: AppViewModel, onBack: () -> Unit) {
    val st by vm.state.collectAsState()
    val s = st ?: return
    val ctx = LocalContext.current
    val fx = LocalFx.current
    val scope = rememberCoroutineScope()
    var tick by remember { mutableIntStateOf(0) }
    val projects = remember(tick) { vm.projects.list() }
    val project = s.project.takeIf { it in projects } ?: projects.firstOrNull()

    LaunchedEffect(project, projects.size) {
        if (project == null) vm.setProject(vm.projects.ensureDefault()).also { tick++ }
        else if (s.project != project) vm.setProject(project)
    }
    if (project == null) return

    var file by remember(project) { mutableStateOf("main.py") }
    val files = remember(project, tick) { vm.projects.pyFiles(project) }
    var code by remember(project, file) { mutableStateOf(vm.projects.read(project, file)) }
    var result by remember(project, file) { mutableStateOf<RunResult?>(null) }
    var running by remember { mutableStateOf(false) }
    var showNew by remember { mutableStateOf(false) }
    var showPick by remember { mutableStateOf(false) }
    var newFile by remember { mutableStateOf(false) }

    LaunchedEffect(code, project, file) { delay(500); vm.projects.write(project, file, code) }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).systemBarsPadding()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BouncyButton("←", onBack, big = false, container = MaterialTheme.colorScheme.surfaceVariant, content = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Code lab", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                BouncyButton("📁 $project", { showPick = true }, big = false, container = MaterialTheme.colorScheme.secondaryContainer, content = MaterialTheme.colorScheme.onSecondaryContainer)
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                files.forEach { f ->
                    Box(
                        Modifier.clip(RoundedCornerShape(14.dp))
                            .background(if (f == file) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { file = f }.padding(horizontal = 14.dp, vertical = 8.dp),
                    ) { Text(f) }
                }
                Box(Modifier.clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant).clickable { newFile = true }.padding(horizontal = 14.dp, vertical = 8.dp)) { Text("＋") }
            }
            CodeEditor(code, { code = it }, result?.error?.line, minHeight = 260)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BouncyButton(if (running) "Running…" else "Run ▶", {
                    running = true
                    scope.launch {
                        vm.projects.write(project, file, code)
                        val r = vm.runner.run(code, cwd = vm.projects.dir(project).absolutePath)
                        result = r; running = false
                        if (r.ok) fx.success(ctx) else fx.error(ctx)
                    }
                }, Modifier.weight(1f), enabled = !running)
                BouncyButton("Game 🎮", {
                    vm.projects.write(project, file, code)
                    vm.launchProject(ctx, project)
                }, Modifier.weight(1f), container = MaterialTheme.colorScheme.secondary, content = MaterialTheme.colorScheme.onSecondary)
            }
            OutputPanel(result, running, { fx2 -> code = PyRunner.applyFix(code, fx2); result = null })
            Spacer(Modifier.height(40.dp))
        }
    }

    if (showPick) AlertDialog(
        onDismissRequest = { showPick = false },
        title = { Text("Projects") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                projects.forEach { p ->
                    Text((if (p == project) "✅ " else "📁 ") + p, style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.fillMaxWidth().clickable { vm.setProject(p); showPick = false }.padding(vertical = 10.dp))
                }
            }
        },
        confirmButton = { TextButton({ showPick = false; showNew = true }) { Text("New project") } },
        dismissButton = {
            TextButton({ vm.projects.delete(project); vm.setProject(""); tick++; showPick = false }) { Text("Delete this one") }
        },
    )
    if (showNew) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNew = false },
            title = { Text("New project") },
            text = { OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true) },
            confirmButton = {
                TextButton({ vm.projects.create(name, true)?.let { vm.setProject(it); tick++ }; showNew = false }) { Text("Pygame game") }
            },
            dismissButton = {
                TextButton({ vm.projects.create(name, false)?.let { vm.setProject(it); tick++ }; showNew = false }) { Text("Console script") }
            },
        )
    }
    if (newFile) {
        var fname by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { newFile = false },
            title = { Text("New file") },
            text = { OutlinedTextField(fname, { fname = it }, label = { Text("helpers.py") }, singleLine = true) },
            confirmButton = { TextButton({ vm.projects.newFile(project, fname)?.let { file = it; tick++ }; newFile = false }) { Text("Create") } },
            dismissButton = { TextButton({ newFile = false }) { Text("Cancel") } },
        )
    }
}
