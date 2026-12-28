package com.councilcj.pygamespike.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.councilcj.pygamespike.AppViewModel
import com.councilcj.pygamespike.data.Root
import com.councilcj.pygamespike.data.RootGuard
import com.councilcj.pygamespike.data.RunResult
import com.councilcj.pygamespike.data.ShellSession
import com.councilcj.pygamespike.data.Verdict
import kotlinx.coroutines.launch

private val RootRed = Color(0xFFFF6E40)

@Composable
fun RootScreen(vm: AppViewModel, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).systemBarsPadding().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BouncyButton("←", onBack, big = false, container = MaterialTheme.colorScheme.surfaceVariant, content = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Root 🔓", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            if (vm.rootUnlocked) BouncyButton("Lock", { vm.rootUnlocked = false; vm.runner.setRootUnlocked(false) }, big = false, container = RootRed, content = Color.Black)
        }
        Spacer(Modifier.height(12.dp))
        if (!vm.rootUnlocked) UnlockGate(vm) else RootHome(vm, Modifier.weight(1f))
    }
}

@Composable
private fun UnlockGate(vm: AppViewModel) {
    val scope = rememberCoroutineScope()
    var agree by remember { mutableStateOf(false) }
    var word by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var checking by remember { mutableStateOf(false) }
    val ready = agree && word.trim().equals("ROOT", ignoreCase = true) && !checking
    val progress = remember { Animatable(0f) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(MaterialTheme.colorScheme.errorContainer).padding(20.dp)) {
            Text("⚠️ Root can break your device", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onErrorContainer)
            Text("These tools run commands with full system access. A wrong command can erase data or stop your phone from booting. Dangerous commands are blocked, but nothing here is a safety net for everything.",
                style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(top = 8.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(agree, { agree = it })
            Text("I understand and accept the risk.", Modifier.padding(start = 6.dp))
        }
        OutlinedTextField(word, { word = it }, label = { Text("Type ROOT to continue") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
                .pointerInput(ready) {
                    detectTapGestures(onPress = {
                        if (ready) {
                            val job = scope.launch {
                                progress.animateTo(1f, tween(2200, easing = LinearEasing))
                                checking = true
                                val err = Root.probe()
                                checking = false
                                if (err == null) { vm.rootUnlocked = true; vm.runner.setRootUnlocked(true) } else error = err
                                progress.snapTo(0f)
                            }
                            tryAwaitRelease()
                            if (progress.value < 1f) { job.cancel(); scope.launch { progress.snapTo(0f) } }
                        }
                    })
                },
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.align(Alignment.CenterStart).fillMaxWidth(progress.value).height(64.dp).background(RootRed))
            Text(if (checking) "Asking for root…" else if (ready) "HOLD to unlock" else "Complete the steps above", Modifier.padding(20.dp),
                style = MaterialTheme.typography.titleLarge, color = if (ready) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyLarge) }
        Text("Root Mode locks again every time the app restarts.", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun RootHome(vm: AppViewModel, modifier: Modifier) {
    var tab by remember { mutableIntStateOf(0) }
    Column(modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Terminal", "Tools", "Library").forEachIndexed { i, l ->
                BouncyButton(l, { tab = i }, big = false,
                    container = if (tab == i) RootRed else MaterialTheme.colorScheme.surfaceVariant,
                    content = if (tab == i) Color.Black else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(10.dp))
        when (tab) {
            0 -> RootTerminal(Modifier.weight(1f))
            1 -> RootTools(vm, Modifier.weight(1f))
            else -> RootLibrary(Modifier.weight(1f))
        }
    }
}

@Composable
private fun RootTerminal(modifier: Modifier) {
    val lines = remember { mutableStateListOf<ConsoleLine>() }
    val scope = rememberCoroutineScope()
    val session = remember { ShellSession(listOf("su"), null) }
    var pending by remember { mutableStateOf<Pair<String, String>?>(null) }
    DisposableEffect(Unit) {
        val err = session.start(scope)
        lines.add(ConsoleLine(err?.let { "su failed: $it" } ?: "ROOT SHELL. Dangerous commands are blocked; risky ones ask first.", 2))
        onDispose { session.stop() }
    }
    LaunchedEffect(session) { session.output.collect { lines.add(ConsoleLine(it, 0)) } }
    ConsoleView(lines, "# ", RootRed, listOf("id", "ls /data/local/tmp", "getprop ro.product.model", "cat /proc/cpuinfo", "dumpsys battery"), { line ->
        lines.add(ConsoleLine("# $line", 1))
        val c = RootGuard.check(line)
        when (c.verdict) {
            Verdict.BLOCK -> lines.add(ConsoleLine("⛔ Blocked: this command ${c.reason}.", 2))
            Verdict.CONFIRM -> pending = line to c.reason
            Verdict.OK -> session.send(line)
        }
    }, modifier)
    pending?.let { (cmd, why) ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text("Run as root?") },
            text = { Text("This command $why:\n\n$cmd") },
            confirmButton = { TextButton({ session.send(cmd); pending = null }) { Text("Run it") } },
            dismissButton = { TextButton({ pending = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun ToolCard(title: String, body: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        Text(body, color = MaterialTheme.colorScheme.onSurfaceVariant)
        content()
    }
}

@Composable
private fun RootTools(vm: AppViewModel, modifier: Modifier) {
    val scope = rememberCoroutineScope()
    var out by remember { mutableStateOf("") }
    var adb by remember { mutableStateOf(false) }
    var py by remember { mutableStateOf<RunResult?>(null) }
    val st by vm.state.collectAsState()
    val project = st?.project?.takeIf { it in vm.projects.list() } ?: vm.projects.ensureDefault()
    val dir = vm.projects.dir(project).absolutePath

    Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ToolCard("System info", "Model, Android version, kernel and your user id.") {
            BouncyButton("Show", { scope.launch { out = Root.exec("getprop ro.product.model; getprop ro.build.version.release; uname -a; id") } }, big = false)
        }
        ToolCard("ADB over Wi-Fi", "Lets a computer on the same network connect with: adb connect <ip>:5555") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (adb) "On" else "Off", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Switch(adb, { on ->
                    adb = on
                    scope.launch {
                        out = if (on) Root.exec("setprop service.adb.tcp.port 5555; stop adbd; start adbd; ip -f inet addr show wlan0 | grep inet") + "\nPort 5555 enabled."
                        else Root.exec("setprop service.adb.tcp.port -1; stop adbd; start adbd") + "\nADB over Wi-Fi turned off."
                    }
                })
            }
        }
        ToolCard("System Python (Termux)", "Runs your project's main.py with Termux's full Python as root, if Termux is installed.") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BouncyButton("Check", {
                    scope.launch { out = Root.exec("T=/data/data/com.termux/files/usr/bin/python3; [ -x \$T ] && \$T --version || echo 'Termux Python not found'") }
                }, big = false)
                BouncyButton("Run main.py", {
                    scope.launch {
                        out = "running…"
                        out = Root.exec("export PREFIX=/data/data/com.termux/files/usr HOME=/data/data/com.termux/files/home; export PATH=\$PREFIX/bin:\$PATH LD_LIBRARY_PATH=\$PREFIX/lib; cd '$dir' && python3 main.py", 60)
                    }
                }, big = false, container = RootRed, content = Color.Black)
            }
        }
        ToolCard("rootlib in Python", "Your own scripts can use rootlib. This runs one line with it.") {
            BouncyButton("Try rootlib.getprop", {
                scope.launch { py = vm.runner.run("import rootlib\nprint(rootlib.getprop('ro.product.model'))\nprint('wifi ip:', rootlib.ip())") }
            }, big = false)
            OutputPanel(py, false, {})
        }
        if (out.isNotBlank()) {
            Text(out.trim(), fontFamily = FontFamily.Monospace, fontSize = 13.sp, color = Color(0xFF7CFFB2),
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0xFF05080A)).padding(14.dp))
        }
    }
}

@Composable
private fun RootLibrary(modifier: Modifier) {
    Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("rootlib reference", style = MaterialTheme.typography.titleLarge)
        Text(
            "import rootlib\n\nrootlib.sh(\"id\")             # run a command, get text back\nrootlib.run(\"ls /data\")      # (returncode, stdout, stderr)\nrootlib.getprop(\"ro.product.model\")\nrootlib.read(\"/proc/version\")\nrootlib.battery()\nrootlib.ip()                  # Wi-Fi address\nrootlib.adb_wifi(True)        # enable adb over Wi-Fi\n\n# Wiping, formatting and flashing are blocked.\n# It stays locked until you unlock Root Mode.",
            fontFamily = FontFamily.Monospace, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0xFF0A0A10)).padding(16.dp),
        )
        Text("Use these from the Code lab. Scripts that use rootlib only work while Root Mode is unlocked.", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
