package com.councilcj.pygamespike.ui

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.councilcj.pygamespike.AppViewModel
import com.councilcj.pygamespike.data.Curriculum
import com.councilcj.pygamespike.data.Lesson
import com.councilcj.pygamespike.data.PyRunner
import com.councilcj.pygamespike.data.Ranks
import com.councilcj.pygamespike.data.RunResult
import com.councilcj.pygamespike.data.UserState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(vm: AppViewModel, onOpenLesson: (String) -> Unit, onReset: () -> Unit) {
    val s = vm.state.collectAsState().value ?: return
    var tab by rememberSaveable { mutableIntStateOf(0) }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                listOf("🗺️" to "Path", "⌨️" to "Code", "⚙️" to "Me").forEachIndexed { i, (icon, label) ->
                    NavigationBarItem(selected = tab == i, onClick = { tab = i }, icon = { Text(icon, style = MaterialTheme.typography.titleLarge) }, label = { Text(label) })
                }
            }
        },
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            when (tab) {
                0 -> PathTab(s, onOpenLesson)
                1 -> CodeTab(vm, s)
                else -> MeTab(vm, s, onReset)
            }
        }
    }
}

@Composable
private fun PathTab(s: UserState, onOpen: (String) -> Unit) {
    val rank = Ranks.of(s.xp)
    val next = Ranks.next(s.xp)
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(36.dp)).background(MaterialTheme.colorScheme.primaryContainer).padding(24.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(rank.emoji, style = MaterialTheme.typography.displayLarge)
                    Column(Modifier.padding(start = 16.dp)) {
                        Text(rank.name.uppercase(), style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text("🔥 ${s.streak}-day streak", color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
                Spacer(Modifier.height(16.dp))
                XpBar(Ranks.progress(s.xp), color = rank.color)
                Text(
                    if (next != null) "${s.xp} / ${next.minXp} XP to ${next.name}" else "${s.xp} XP · MAX RANK",
                    color = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.padding(top = 8.dp), fontWeight = FontWeight.Bold,
                )
            }
        }
        item {
            val up = Curriculum.nextUp(s.done)
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(22.dp)) {
                if (up != null) {
                    Text("UP NEXT · ~${(up.seconds + 30) / 60} min", color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.Bold)
                    Text(up.title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(vertical = 6.dp))
                    BouncyButton("Start ▶", { onOpen(up.id) }, Modifier.fillMaxWidth())
                } else {
                    Text("You finished everything so far! 🎉", style = MaterialTheme.typography.headlineMedium)
                    Text("More levels are on the way. Replay any lesson for a few XP.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Curriculum.levels.forEach { level ->
            item(key = "h${level.n}") {
                Column(Modifier.padding(top = 10.dp)) {
                    Text("LEVEL ${level.n} · ${level.name}", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    Text(level.blurb, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            level.lessons.forEach { l ->
                item(key = l.id) { LessonCard(l, s, onOpen) }
            }
        }
    }
}

@Composable
private fun LessonCard(l: Lesson, s: UserState, onOpen: (String) -> Unit) {
    val done = l.id in s.done
    val open = Curriculum.unlocked(s.done, l.id)
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp))
            .background(if (done) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh)
            .then(if (open) Modifier.clickableNoRipple { onOpen(l.id) } else Modifier)
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(if (done) "✅" else if (open) (if (l.project) "🛠️" else "▶️") else "🔒", style = MaterialTheme.typography.headlineMedium)
        Column(Modifier.padding(start = 16.dp).weight(1f)) {
            Text(l.title, style = MaterialTheme.typography.titleLarge)
            Text(if (l.project) "Mini-project · +${l.xp} XP" else "+${l.xp} XP", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier =
    this.then(Modifier.clickable(onClick = onClick))

@Composable
private fun CodeTab(vm: AppViewModel, s: UserState) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var code by remember { mutableStateOf(s.ideCode) }
    var result by remember { mutableStateOf<RunResult?>(null) }
    var running by remember { mutableStateOf(false) }
    LaunchedEffect(code) { delay(600); vm.saveIde(code) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Code lab ⌨️", style = MaterialTheme.typography.headlineLarge)
        CodeEditor(code, { code = it }, result?.error?.line, minHeight = 200)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BouncyButton(if (running) "Running…" else "Run ▶", {
                running = true
                scope.launch {
                    val r = vm.runner.run(code)
                    result = r; running = false
                    if (r.ok) Haptics.success(ctx, s.haptics) else Haptics.error(ctx, s.haptics)
                }
            }, Modifier.weight(1f), enabled = !running)
            BouncyButton("Game 🎮", { vm.launchGame(ctx, "sandbox", code) }, Modifier.weight(1f),
                container = MaterialTheme.colorScheme.secondary, content = MaterialTheme.colorScheme.onSecondary)
        }
        OutputPanel(result, running, { fx -> code = PyRunner.applyFix(code, fx); result = null })
    }
}

@Composable
private fun MeTab(vm: AppViewModel, s: UserState, onReset: () -> Unit) {
    var confirm by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Text("Settings ⚙️", style = MaterialTheme.typography.headlineLarge)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Haptic feedback", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            Switch(s.haptics, { vm.setHaptics(it) })
        }
        if (Build.VERSION.SDK_INT >= 31) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Wallpaper colors", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                Switch(s.useDynamic, { vm.setDynamic(it) })
            }
        }
        Text("Accent color", style = MaterialTheme.typography.titleLarge)
        SwatchRow(s.seedColor) { vm.setSeed(it) }
        BouncyButton(if (confirm) "Tap again to erase progress" else "Reset progress", {
            if (confirm) { vm.reset(); onReset() } else confirm = true
        }, container = MaterialTheme.colorScheme.errorContainer, content = MaterialTheme.colorScheme.onErrorContainer, big = false)
        Text("PyDopamine 0.1.0 · Terminal, Studio and Root mode are coming in later milestones.", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
