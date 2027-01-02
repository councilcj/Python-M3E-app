package com.councilcj.pygamespike.ui

import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.material.BottomNavigationItem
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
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
import androidx.compose.ui.graphics.Color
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
    onOpenTool: (String) -> Unit,
    onReset: () -> Unit,
) {
    val s = vm.state.collectAsState().value ?: return
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val due = dueCount(s)
    val low = LocalLowEnd.current
    val tablet = LocalTablet.current
    val items = listOf("🗺️" to "Path", "🧠" to "Drill", "🛠️" to "Workshop", "⚙️" to "Me")
    val body: @Composable () -> Unit = {
        when (tab) {
            0 -> PathTab(s, onOpenLesson, onOpenBoss)
            1 -> DrillTab(s, due, onOpenDrill)
            2 -> WorkshopTab(onOpenTool)
            else -> MeTab(vm, s, onReset)
        }
    }
    if (tablet) {
        // Tablet: side navigation rail, content kept to a readable width.
        Row(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).systemBarsPadding()) {
            NavigationRail(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                Spacer(Modifier.weight(1f))
                items.forEachIndexed { i, (icon, label) ->
                    NavigationRailItem(
                        selected = tab == i, onClick = { tab = i }, label = { Text(label) },
                        icon = {
                            if (i == 1 && due > 0) BadgedBox(badge = { Badge { Text("$due") } }) { Text(icon, style = MaterialTheme.typography.titleLarge) }
                            else Text(icon, style = MaterialTheme.typography.titleLarge)
                        },
                    )
                }
                Spacer(Modifier.weight(1f))
            }
            Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
                Box(Modifier.widthIn(max = 780.dp).fillMaxHeight()) { body() }
            }
        }
        return
    }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (low) {
                // Real Material Design 2 bottom navigation (flat, elevated surface).
                androidx.compose.material.BottomNavigation(backgroundColor = Color(0xFF1E1E1E), contentColor = Color.White, elevation = 8.dp) {
                    items.forEachIndexed { i, (icon, label) ->
                        BottomNavigationItem(
                            selected = tab == i, onClick = { tab = i },
                            icon = {
                                if (i == 1 && due > 0) androidx.compose.material.BadgedBox(badge = { androidx.compose.material.Badge { Text("$due", fontSize = 10.sp) } }) { Text(icon) }
                                else Text(icon)
                            },
                            label = { Text(label, fontSize = 12.sp, color = if (tab == i) MaterialTheme.colorScheme.primary else Color(0xB3FFFFFF)) },
                            selectedContentColor = MaterialTheme.colorScheme.primary, unselectedContentColor = Color(0xB3FFFFFF),
                        )
                    }
                }
            } else {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                    items.forEachIndexed { i, (icon, label) ->
                        NavigationBarItem(
                            selected = tab == i, onClick = { tab = i }, label = { Text(label) },
                            icon = {
                                if (i == 1 && due > 0) BadgedBox(badge = { Badge { Text("$due") } }) { Text(icon, style = MaterialTheme.typography.titleLarge) }
                                else Text(icon, style = MaterialTheme.typography.titleLarge)
                            },
                        )
                    }
                }
            }
        },
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) { body() }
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
                Column(Modifier.fillMaxWidth().clip(rc(36)).background(MaterialTheme.colorScheme.primaryContainer).padding(24.dp)) {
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
                Column(Modifier.fillMaxWidth().clip(rc(32)).background(MaterialTheme.colorScheme.surfaceVariant).padding(22.dp)) {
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
            if (level.n == 1 || level.n == 17) item(key = "part${level.n}") {
                Text(if (level.n == 1) "PART 1 · FOUNDATIONS" else "PART 2 · REAL GAMES", style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.tertiary, modifier = Modifier.padding(top = 18.dp))
            }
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
        Modifier.fillMaxWidth().clip(rc(26))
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
        Modifier.fillMaxWidth().clip(rc(26))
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
        Column(Modifier.fillMaxWidth().clip(rc(36)).background(MaterialTheme.colorScheme.primaryContainer).padding(26.dp), horizontalAlignment = Alignment.CenterHorizontally) {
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
private fun MeTab(vm: AppViewModel, s: UserState, onReset: () -> Unit) {
    val ctxForDevice = LocalContext.current
    val scope = rememberCoroutineScope()
    var backupMsg by remember { mutableStateOf<String?>(null) }
    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri != null) scope.launch {
            backupMsg = try {
                val text = vm.exportProgress()
                ctxForDevice.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) }
                "Saved. Keep this file: it restores your progress even after a reinstall."
            } catch (e: Exception) { "Couldn't save: ${e.message}" }
        }
    }
    val loadLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) scope.launch {
            val text = try { ctxForDevice.contentResolver.openInputStream(uri)?.bufferedReader()?.readText() ?: "" } catch (_: Exception) { "" }
            backupMsg = vm.importProgress(text) ?: "Progress restored."
        }
    }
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
        val screenW = androidx.compose.ui.platform.LocalConfiguration.current.smallestScreenWidthDp
        Text("Layout", style = MaterialTheme.typography.titleLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("auto" to "Auto", "phone" to "Phone", "tablet" to "Tablet").forEach { (id, label) ->
                BouncyButton(label, { vm.setLayout(id) }, big = false,
                    container = if (s.layout == id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    content = if (s.layout == id) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text("Tablet layout uses a side rail and keeps text at a readable width. Auto switches on at 600dp or wider; this screen is ${screenW}dp.",
            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        val device = remember { com.councilcj.pygamespike.data.DeviceProfile.detect(ctxForDevice) }
        Text("Performance", style = MaterialTheme.typography.titleLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("auto" to "Auto", "full" to "Standard", "low" to "Low-end").forEach { (id, label) ->
                BouncyButton(label, { vm.setPerf(id) }, big = false,
                    container = if (s.perf == id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    content = if (s.perf == id) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text(
            "Low-end mode uses a flat Material 2 look and almost no animation. " +
                "This phone: ${device.describe()}. " +
                (if (device.lowEnd) "Detected as low-end" else "Detected as standard") +
                (if (device.signs.isNotEmpty()) " (${device.signs.joinToString(", ")})." else "."),
            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium,
        )
        Text("Progress backup", style = MaterialTheme.typography.titleLarge)
        Text("Updates keep your progress automatically. To be safe before a reinstall or a new phone, save a progress file and restore it later.",
            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BouncyButton("Save file", { saveLauncher.launch("pydopamine-progress-${java.time.LocalDate.now()}.json") }, Modifier.weight(1f), big = false)
            BouncyButton("Restore", { loadLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }, Modifier.weight(1f), big = false,
                container = MaterialTheme.colorScheme.secondaryContainer, content = MaterialTheme.colorScheme.onSecondaryContainer)
        }
        backupMsg?.let { Text(it, color = MaterialTheme.colorScheme.tertiary, style = MaterialTheme.typography.bodyMedium) }
        Text("Accent color", style = MaterialTheme.typography.titleLarge)
        SwatchRow(s.seedColor) { vm.setSeed(it) }
        BouncyButton(if (confirm) "Tap again to erase progress" else "Reset progress", {
            if (confirm) { vm.reset(); onReset() } else confirm = true
        }, container = MaterialTheme.colorScheme.errorContainer, content = MaterialTheme.colorScheme.onErrorContainer, big = false)
        Text("PyDopamine 0.4.2", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
