package com.councilcj.pygamespike.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.councilcj.pygamespike.AppViewModel
import kotlinx.coroutines.launch
import com.councilcj.pygamespike.data.ShellSession

class ConsoleLine(val text: String, val kind: Int) // 0 output, 1 your input, 2 system/error

/** Retro console: scrolling output, input line with history, and quick-insert chips. */
@Composable
fun ConsoleView(
    lines: List<ConsoleLine>, prompt: String, accent: Color, chips: List<String>,
    onSend: (String) -> Unit, modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    var input by remember { mutableStateOf("") }
    val history = remember { mutableStateListOf<String>() }
    var hIdx by remember { mutableIntStateOf(-1) }
    LaunchedEffect(lines.size) { if (lines.isNotEmpty()) listState.animateScrollToItem(lines.size - 1) }

    fun send() {
        val t = input
        if (t.isNotBlank() && (history.isEmpty() || history.last() != t)) history.add(t)
        hIdx = -1
        input = ""
        onSend(t)
    }

    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Color(0xFF05080A)).padding(14.dp)) {
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = listState) {
            items(lines) { l ->
                Text(
                    l.text, fontFamily = FontFamily.Monospace, fontSize = 13.sp, lineHeight = 19.sp,
                    color = when (l.kind) { 1 -> accent; 2 -> Color(0xFFFFB74D); else -> Color(0xFF7CFFB2) },
                    fontWeight = if (l.kind == 1) FontWeight.Bold else FontWeight.Normal,
                )
            }
        }
        Row(Modifier.padding(top = 8.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            chips.forEach { c ->
                Box(Modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xFF14202A)).clickable { input += c }.padding(horizontal = 12.dp, vertical = 6.dp)) {
                    Text(c.trim(), fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = accent)
                }
            }
        }
        Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(prompt, fontFamily = FontFamily.Monospace, color = accent, fontWeight = FontWeight.Bold)
            BasicTextField(
                input, { input = it },
                Modifier.weight(1f).padding(horizontal = 8.dp),
                textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 15.sp, color = Color.White),
                cursorBrush = SolidColor(accent), singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { send() }),
            )
            Text("▲", Modifier.clickable { if (history.isNotEmpty()) { hIdx = (if (hIdx < 0) history.size else hIdx) - 1; hIdx = hIdx.coerceAtLeast(0); input = history[hIdx] } }.padding(8.dp), color = accent)
            Text("▼", Modifier.clickable { if (hIdx >= 0) { hIdx++; input = if (hIdx < history.size) history[hIdx] else ""; if (hIdx >= history.size) hIdx = -1 } }.padding(8.dp), color = accent)
            Text("⏎", Modifier.clickable { send() }.padding(8.dp), color = accent, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
fun TerminalScreen(vm: AppViewModel, onBack: () -> Unit) {
    val st by vm.state.collectAsState()
    val s = st ?: return
    val project = s.project.takeIf { it in vm.projects.list() } ?: vm.projects.ensureDefault()
    val dir = vm.projects.dir(project)
    var tab by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).systemBarsPadding().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BouncyButton("←", onBack, big = false, container = MaterialTheme.colorScheme.surfaceVariant, content = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Terminal", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            listOf("Python", "Shell").forEachIndexed { i, label ->
                BouncyButton(label, { tab = i }, big = false,
                    container = if (tab == i) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    content = if (tab == i) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(12.dp))
        if (tab == 0) PythonConsole(vm, project, dir.absolutePath, Modifier.weight(1f))
        else ShellConsole(vm, project, dir, Modifier.weight(1f))
    }
}

@Composable
private fun PythonConsole(vm: AppViewModel, project: String, dir: String, modifier: Modifier) {
    val lines = remember { mutableStateListOf<ConsoleLine>() }
    var more by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(project) {
        lines.clear()
        lines.add(ConsoleLine(vm.runner.replStart(dir) + " · project: $project", 2))
        lines.add(ConsoleLine("Tip: %run main.py runs a file from your project.", 2))
    }
    ConsoleView(lines, if (more) "... " else ">>> ", Color(0xFF69F0AE), listOf("print(", "%run main.py", "import ", "for i in range(3):"), {
        line ->
        lines.add(ConsoleLine((if (more) "... " else ">>> ") + line, 1))
        scope.launch {
            val (out, m) = vm.runner.replSend(line)
            out.trimEnd('\n').takeIf { it.isNotEmpty() }?.split("\n")?.forEach { lines.add(ConsoleLine(it, 0)) }
            more = m
        }
    }, modifier)
}

@Composable
private fun ShellConsole(vm: AppViewModel, project: String, dir: java.io.File, modifier: Modifier) {
    val lines = remember { mutableStateListOf<ConsoleLine>() }
    val scope = rememberCoroutineScope()
    val session = remember(project) { ShellSession(listOf("sh"), dir) }
    DisposableEffect(project) {
        val err = session.start(scope)
        lines.add(ConsoleLine(err?.let { "Shell failed: $it" } ?: "Shell started in ${dir.absolutePath}", 2))
        lines.add(ConsoleLine("py main.py  runs a script · clear  wipes the screen", 2))
        onDispose { session.stop() }
    }
    LaunchedEffect(session) { session.output.collect { lines.add(ConsoleLine(it, 0)) } }
    ConsoleView(lines, "$ ", Color(0xFF40C4FF), listOf("ls -la", "pwd", "py main.py", "cat main.py", "clear"), { line ->
        lines.add(ConsoleLine("$ $line", 1))
        val t = line.trim()
        when {
            t == "clear" -> lines.clear()
            t.startsWith("py ") -> scope.launch {
                val file = java.io.File(dir, t.removePrefix("py ").trim())
                if (!file.exists()) lines.add(ConsoleLine("No such file: ${file.name}", 2))
                else {
                    val r = vm.runner.run(file.readText(), cwd = dir.absolutePath)
                    r.stdout.trimEnd('\n').takeIf { it.isNotEmpty() }?.split("\n")?.forEach { lines.add(ConsoleLine(it, 0)) }
                    r.error?.let { lines.add(ConsoleLine("${it.headline} ${it.tip}", 2)) }
                }
            }
            else -> session.send(line)
        }
    }, modifier)
}
