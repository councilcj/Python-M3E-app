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
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.councilcj.pygamespike.AppViewModel
import com.councilcj.pygamespike.data.Curriculum
import com.councilcj.pygamespike.data.Level
import com.councilcj.pygamespike.data.Lesson
import com.councilcj.pygamespike.data.PyRunner
import com.councilcj.pygamespike.data.Ranks
import com.councilcj.pygamespike.data.RunResult
import com.councilcj.pygamespike.data.UserState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate

private fun dueCount(s: UserState): Int {
    val today = LocalDate.now().toEpochDay()
    return s.srs.values.count { it.due <= today }
}

@Composable
fun HomeScreen(
    vm: AppViewModel,
    onOpenLesson: (String) -> Unit,
    onOpenBoss: (Int) -> Unit,
    onOpenDrill: (Boolean) -> Unit,
    onReset: () -> Unit,
) {
    val s = vm.state.collectAsState().value ?: return
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val due = dueCount(s)
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                listOf("🗺️" to "Path", "🧠" to "Drill", "⌨️" to "Code", "⚙️" to "Me").forEachIndexed { i, (icon, label) ->
                    NavigationBarItem(
                        selected = tab == i, onClick = { tab = i }, label = { Text(label) },
                        icon = {
                            if (i == 1 && due > 0) BadgedBox(badge = { Badge { Text("$due") } }) { Text(icon, style = MaterialTheme.typography.titleLarge) }
                            else Text(icon, style = MaterialTheme.typography.titleLarge)
                        },
                    )
                }
            }
        },
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            when (tab) {
                0 -> PathTab(s, onOpenLesson, onOpenBoss)
                1 -> DrillTab(s, due, onOpenDrill)
                2 -> CodeTab(vm, s)
                else -> MeTab(vm, s, onReset)
            }
        }
    }
}

@Composable
private fun PathTab(s: UserState, onOpen: (String) -> Unit, onBoss: (Int) -> Unit) {
    val rank = Ranks.of(s.xp)
    val next = Ranks.next(s.xp)
    var idx = 0
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Pop(idx++) {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(36.dp)).background(MaterialTheme.colorScheme.primaryContainer).padding(24.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(rank.emoji, style = MaterialTheme.typography.displayLarge, modifier = Modifier.bob())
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
        }
        item {
            Pop(idx++) {
                val up = Curriculum.nextUp(s.done)
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(22.dp)) {
                    if (up != null) {
                        Text("UP NEXT · ~${(up.seconds + 30) / 60} min", color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.Bold)
                        Text(up.title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(vertical = 6.dp))
                        BouncyButton("Start ▶", { onOpen(up.id) }, Modifier.fillMaxWidth().pulse())
                    } else {
                        Text("You finished every lesson! 🎉", style = MaterialTheme.typography.headlineMedium)
                        Text("Replay any lesson, beat the bosses, and keep your drills going.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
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
            level.lessons.forEach { l -> item(key = l.id) { Pop(idx++) { LessonCard(l, s, onOpen) } } }
            item(key = "boss${level.n}") { Pop(idx++) { BossCard(level, s, onBoss) } }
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
            .then(if (open) Modifier.clickable { onOpen(l.id) } else Modifier)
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

@Composable
private fun BossCard(level: Level, s: UserState, onBoss: (Int) -> Unit) {
    val won = "BOSS-${level.n}" in s.done
    val open = Curriculum.bossUnlocked(level, s.done)
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp))
            .background(if (won) MaterialTheme.colorScheme.tertiaryContainer else if (open) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer)
            .then(if (open) Modifier.clickable { onBoss(level.n) } else Modifier)
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(if (won) "🏆" else if (open) "👹" else "🔒", style = MaterialTheme.typography.headlineMedium, modifier = if (open && !won) Modifier.bob(6f) else Modifier)
        Column(Modifier.padding(start = 16.dp).weight(1f)) {
            Text("Boss fight: ${level.name}", style = MaterialTheme.typography.titleLarge)
            Text(if (won) "Defeated! Replay for a few XP." else if (open) "3 lives · 8 questions · +${level.bossXp} XP" else "Finish every lesson in this level", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun DrillTab(s: UserState, due: Int, onDrill: (Boolean) -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Text("Daily drill 🧠", style = MaterialTheme.typography.headlineLarge)
        Text("Quick questions on what you've learned, spaced out so it sticks for good. Two minutes a day beats two hours once.",
            style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(36.dp)).background(MaterialTheme.colorScheme.primaryContainer).padding(26.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(if (due > 0) "$due" else "✨", style = MaterialTheme.typography.displayLarge, color = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.bob(8f))
            Text(if (due > 0) "cards ready" else if (s.srs.isEmpty()) "Finish a lesson to unlock drills" else "All caught up!", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimaryContainer, textAlign = TextAlign.Center)
            Spacer(Modifier.height(18.dp))
            if (due > 0) BouncyButton("Start drill ▶", { onDrill(false) }, Modifier.fillMaxWidth().pulse())
            else if (s.srs.isNotEmpty()) BouncyButton("Practice anyway", { onDrill(true) }, Modifier.fillMaxWidth())
        }
        Text("How it works: get a card right first try and you'll see it again later. Miss it and it comes back sooner. Cards you master show up less and less.",
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun CodeTab(vm: AppViewModel, s: UserState) {
    val ctx = LocalContext.current
    val fx = LocalFx.current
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
                    if (r.ok) fx.success(ctx) else fx.error(ctx)
                }
            }, Modifier.weight(1f), enabled = !running)
            BouncyButton("Game 🎮", { vm.launchGame(ctx, "sandbox", code) }, Modifier.weight(1f),
                container = MaterialTheme.colorScheme.secondary, content = MaterialTheme.colorScheme.onSecondary)
        }
        OutputPanel(result, running, { fx2 -> code = PyRunner.applyFix(code, fx2); result = null })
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
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Sound effects", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            Switch(s.sound, { vm.setSound(it) })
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
        Text("PyDopamine 0.2.0 · Terminal, Studio and Root mode are coming in later milestones.", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
