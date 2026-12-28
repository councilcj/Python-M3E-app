package com.councilcj.pygamespike.ui

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.councilcj.pygamespike.AppViewModel
import com.councilcj.pygamespike.data.PyRunner
import com.councilcj.pygamespike.data.RunResult
import kotlinx.coroutines.launch

val SWATCHES = listOf(
    Color(0xFFFF4081), Color(0xFF7C4DFF), Color(0xFF40C4FF), Color(0xFF69F0AE),
    Color(0xFFFFD740), Color(0xFFFF6E40), Color(0xFFFF5252), Color(0xFFB2FF59),
)

@Composable
fun SwatchRow(selected: Int, onPick: (Color) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SWATCHES.chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                row.forEach { c ->
                    val on = c.toArgb() == selected
                    val scale by animateFloatAsState(if (on) 1.18f else 1f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMedium), label = "sw")
                    Box(
                        Modifier.size(64.dp).graphicsLayer { scaleX = scale; scaleY = scale }.clip(CircleShape).background(c)
                            .then(if (on) Modifier.border(4.dp, Color.White, CircleShape) else Modifier)
                            .clickable { onPick(c) },
                        contentAlignment = Alignment.Center,
                    ) { if (on) Text("✓", color = Color.Black, fontSize = 26.sp, fontWeight = FontWeight.Black) }
                }
            }
        }
    }
}

@Composable
fun OnboardingScreen(vm: AppViewModel, onDone: () -> Unit) {
    val st by vm.state.collectAsState()
    val s = st ?: return
    var step by remember { mutableIntStateOf(0) }
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).systemBarsPadding()) {
        Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(4) { i ->
                    val w by animateFloatAsState(if (i == step) 40f else 14f, spring(dampingRatio = 0.5f), label = "dot")
                    Box(Modifier.height(10.dp).width(w.dp).clip(CircleShape)
                        .background(if (i <= step) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant))
                }
            }
            Spacer(Modifier.height(20.dp))
            AnimatedContent(
                targetState = step,
                modifier = Modifier.weight(1f),
                transitionSpec = {
                    (slideInHorizontally(spring<IntOffset>(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow)) { it } + fadeIn()) togetherWith
                        (slideOutHorizontally { -it / 3 } + fadeOut())
                },
                label = "onb",
            ) { page ->
                when (page) {
                    0 -> Page("Pick your colors 🎨", "This is your app. Make it yours.", "Next", { step = 1 }) {
                        SwatchRow(s.seedColor) { vm.setSeed(it) }
                        if (Build.VERSION.SDK_INT >= 31) {
                            Spacer(Modifier.height(20.dp))
                            BouncyButton("Use my wallpaper colors", { vm.setDynamic(true) }, big = false,
                                container = MaterialTheme.colorScheme.secondaryContainer, content = MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                    }
                    1 -> Page("What do you want to build? 🛠️", "Pick one. You can change it later.", "Next", { step = 2 }) {
                        Choice("🎮  Games with Pygame", "Our main road", s.goal == "games") { vm.setGoal("games") }
                        Choice("🤖  Automation scripts", "Small tools that do chores", s.goal == "tools") { vm.setGoal("tools") }
                        Choice("🤔  Just exploring", "No pressure", s.goal == "explore") { vm.setGoal("explore") }
                    }
                    2 -> Page("How much time today? ⏱️", "Tiny lessons, every one under 2 minutes.", "Next", { step = 3 }) {
                        Choice("⚡  5 minutes a day", "One lesson", s.minutes == 5) { vm.setMinutes(5) }
                        Choice("🔥  15 minutes a day", "A few lessons", s.minutes == 15) { vm.setMinutes(15) }
                        Choice("🚀  30 minutes a day", "Level up fast", s.minutes == 30) { vm.setMinutes(30) }
                    }
                    else -> FirstWin(vm, s.haptics, onDone)
                }
            }
        }
    }
}

@Composable
private fun Page(title: String, sub: String, button: String, onNext: () -> Unit, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Text(title, style = MaterialTheme.typography.headlineLarge)
            Text(sub, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp, bottom = 24.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { content() }
        }
        BouncyButton(button, onNext, Modifier.fillMaxWidth())
    }
}

@Composable
private fun Choice(title: String, sub: String, selected: Boolean, onClick: () -> Unit) {
    val scale by animateFloatAsState(if (selected) 1.03f else 1f, spring(dampingRatio = 0.4f), label = "ch")
    Column(
        Modifier.fillMaxWidth().graphicsLayer { scaleX = scale; scaleY = scale }.clip(RoundedCornerShape(28.dp))
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick).padding(20.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        Text(sub, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun FirstWin(vm: AppViewModel, haptics: Boolean, onDone: () -> Unit) {
    val ctx = LocalContext.current
    val fx = LocalFx.current
    val scope = rememberCoroutineScope()
    var code by remember { mutableStateOf("print(\"Hello, World!\")") }
    var result by remember { mutableStateOf<RunResult?>(null) }
    var running by remember { mutableStateOf(false) }
    var burst by remember { mutableIntStateOf(0) }
    var won by remember { mutableStateOf(false) }
    val xp by animateIntAsState(if (won) 25 else 0, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessLow), label = "fxp")

    Box(Modifier.fillMaxSize()) {
        if (!won) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Your first command ⚡", style = MaterialTheme.typography.headlineLarge)
                Text("This one line is real Python. Press the big button.", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                CodeEditor(code, { code = it }, result?.error?.line, minHeight = 90)
                OutputPanel(result, running, { fx -> code = PyRunner.applyFix(code, fx); result = null })
                BouncyButton(if (running) "Running…" else "RUN ▶", {
                    if (running) return@BouncyButton
                    running = true
                    scope.launch {
                        val r = vm.runner.run(code)
                        result = r; running = false
                        if (r.ok && r.stdout.isNotBlank()) {
                            won = true; burst++
                            fx.levelUp(ctx)
                            vm.award("L0-hello", 25) {}
                        } else if (!r.ok) fx.error(ctx)
                    }
                }, Modifier.fillMaxWidth(), enabled = !running)
            }
        } else {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                AnimatedVisibility(true, enter = scaleIn(spring(dampingRatio = 0.3f, stiffness = Spring.StiffnessLow), initialScale = 0.1f) + fadeIn()) {
                    Text("🌱", fontSize = 120.sp)
                }
                Text("INITIATE", style = MaterialTheme.typography.displayLarge, color = MaterialTheme.colorScheme.primary)
                Text("You just wrote Python. You're in.", style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.padding(top = 8.dp))
                Text("+$xp XP", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.tertiary, modifier = Modifier.padding(vertical = 24.dp))
                BouncyButton("Enter the game 🎮", { vm.finishOnboarding(); onDone() }, Modifier.fillMaxWidth())
            }
        }
        Confetti(burst)
    }
}
