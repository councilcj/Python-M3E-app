package com.councilcj.pygamespike.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.councilcj.pygamespike.AppViewModel
import com.councilcj.pygamespike.data.Bug
import com.councilcj.pygamespike.data.CodeStep
import com.councilcj.pygamespike.data.Fill
import com.councilcj.pygamespike.data.Flip
import com.councilcj.pygamespike.data.Info
import com.councilcj.pygamespike.data.Order
import com.councilcj.pygamespike.data.Predict
import com.councilcj.pygamespike.data.PyRunner
import com.councilcj.pygamespike.data.Quiz
import com.councilcj.pygamespike.data.Rank
import com.councilcj.pygamespike.data.Recall
import com.councilcj.pygamespike.data.RunResult
import com.councilcj.pygamespike.data.Step
import kotlinx.coroutines.launch
import kotlin.random.Random

data class SessionResult(val firstTry: Int, val total: Int, val bestCombo: Int, val livesLeft: Int)
private data class Done(val gained: Int, val rankUp: Rank?, val result: SessionResult)

/** One run through a list of steps: lessons, daily drills and boss fights all use this. */
@Composable
fun SessionScreen(
    vm: AppViewModel,
    steps: List<Step>,
    title: String,
    lives: Int?,
    gameName: String,
    onStepDone: (Int, Boolean) -> Unit,
    onComplete: (SessionResult, (Int, Rank?) -> Unit) -> Unit,
    onRetry: (() -> Unit)?,
    onExit: () -> Unit,
) {
    val ctx = LocalContext.current
    val fx = LocalFx.current
    var idx by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    var best by remember { mutableIntStateOf(0) }
    var firstTry by remember { mutableIntStateOf(0) }
    var hearts by remember { mutableIntStateOf(lives ?: 0) }
    var done by remember { mutableStateOf<Done?>(null) }
    var defeated by remember { mutableStateOf(false) }
    var burst by remember { mutableIntStateOf(0) }
    val total = steps.size
    val frac by animateFloatAsState(
        (idx + if (done != null) 1 else 0).toFloat() / total, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessLow), label = "prog")

    fun finish() {
        val r = SessionResult(firstTry, total, best, hearts)
        onComplete(r) { gained, rank ->
            done = Done(gained, rank, r); burst++
            if (rank != null) fx.levelUp(ctx) else fx.success(ctx)
        }
    }

    fun advance(first: Boolean) {
        onStepDone(idx, first)
        if (first) {
            combo++; best = maxOf(best, combo); firstTry++
            if (combo >= 2) fx.combo(ctx, combo)
        } else {
            combo = 0
            if (lives != null) {
                hearts--
                if (hearts <= 0) { defeated = true; fx.error(ctx); return }
            }
        }
        if (idx + 1 < total) idx++ else finish()
    }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).systemBarsPadding()) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BouncyButton("✕", onExit, big = false, container = MaterialTheme.colorScheme.surfaceVariant, content = MaterialTheme.colorScheme.onSurfaceVariant)
                XpBar(frac, Modifier.weight(1f), color = MaterialTheme.colorScheme.tertiary)
                if (lives != null) Text("❤️".repeat(hearts.coerceAtLeast(0)) + "🖤".repeat((lives - hearts).coerceAtLeast(0)), style = MaterialTheme.typography.titleLarge)
                ComboChip(combo)
            }
            Spacer(Modifier.height(16.dp))
            when {
                defeated -> Defeated(title, onRetry, onExit)
                done != null -> Finished(title, done!!, onExit)
                else -> AnimatedContent(
                    targetState = idx, modifier = Modifier.weight(1f),
                    transitionSpec = {
                        (slideInHorizontally(spring<IntOffset>(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow)) { it } + fadeIn()) togetherWith
                            (slideOutHorizontally { -it / 2 } + fadeOut())
                    }, label = "step",
                ) { i -> StepView(steps[i], vm, gameName, ::advance) }
            }
        }
        Confetti(burst)
    }
}

@Composable
private fun ComboChip(combo: Int) {
    val scale = remember { Animatable(1f) }
    LaunchedEffect(combo) {
        if (combo >= 2) { scale.snapTo(1.6f); scale.animateTo(1f, spring(dampingRatio = 0.3f, stiffness = Spring.StiffnessMedium)) }
    }
    AnimatedVisibility(combo >= 2, enter = scaleIn(spring(dampingRatio = 0.4f)) + fadeIn(), exit = scaleOut() + fadeOut()) {
        Box(
            Modifier.graphicsLayer { scaleX = scale.value; scaleY = scale.value }.clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondary).padding(horizontal = 14.dp, vertical = 6.dp),
        ) { Text("🔥 x$combo", color = MaterialTheme.colorScheme.onSecondary, fontWeight = FontWeight.Black) }
    }
}

@Composable
private fun Finished(title: String, d: Done, onExit: () -> Unit) {
    val xp by animateIntAsState(d.gained, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessLow), label = "gxp")
    val r = d.result
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(d.rankUp?.emoji ?: "🎉", fontSize = 110.sp, modifier = Modifier.bob())
        Text(if (d.rankUp != null) "RANK UP!" else "NICE!", style = MaterialTheme.typography.displayLarge, color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center)
        if (d.rankUp != null) Text("You are now ${d.rankUp.name}", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(top = 8.dp))
        Text(title, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
        Text("+$xp XP", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.tertiary, modifier = Modifier.padding(vertical = 18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Stat("🎯", "${r.firstTry}/${r.total}", "first try")
            Stat("🔥", "x${r.bestCombo}", "best combo")
        }
        Spacer(Modifier.height(28.dp))
        BouncyButton("Continue", onExit, Modifier.fillMaxWidth())
    }
}

@Composable
private fun Stat(icon: String, big: String, small: String) {
    Column(Modifier.clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(horizontal = 22.dp, vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("$icon $big", style = MaterialTheme.typography.titleLarge)
        Text(small, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Defeated(title: String, onRetry: (() -> Unit)?, onExit: () -> Unit) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("💀", fontSize = 100.sp)
        Text("The boss won this round", style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center)
        Text("That's how you learn! Review, then come back stronger.", style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 14.dp))
        if (onRetry != null) BouncyButton("Try again 💪", onRetry, Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        BouncyButton("Leave", onExit, Modifier.fillMaxWidth(), container = MaterialTheme.colorScheme.surfaceVariant, content = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// ───────────────────────── step views ─────────────────────────

@Composable
private fun StepView(step: Step, vm: AppViewModel, gameName: String, onDone: (Boolean) -> Unit) {
    when (step) {
        is Info -> InfoStep(step, onDone)
        is Flip -> FlipStep(step, onDone)
        is Quiz -> QuizStep(step, onDone)
        is Predict -> PredictStep(step, vm, onDone)
        is Fill -> FillStep(step, onDone)
        is Order -> OrderStep(step, onDone)
        is Bug -> BugStep(step, onDone)
        is Recall -> RecallStep(step, onDone)
        is CodeStep -> CodeStepView(step, vm, gameName, onDone)
    }
}

@Composable
private fun CodeBlock(text: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color(0xFF0A0A10)).padding(16.dp)) {
        Text(text, fontFamily = FontFamily.Monospace, fontSize = 15.sp, lineHeight = 23.sp, color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.horizontalScroll(rememberScrollState()))
    }
}

@Composable
private fun NextButton(visible: Boolean, onNext: () -> Unit, label: String = "Next ➜") {
    AnimatedVisibility(visible, enter = fadeIn() + scaleIn(spring(dampingRatio = 0.4f))) {
        BouncyButton(label, onNext, Modifier.fillMaxWidth(), container = MaterialTheme.colorScheme.tertiary, content = MaterialTheme.colorScheme.onTertiary)
    }
}

@Composable
private fun InfoStep(s: Info, onDone: (Boolean) -> Unit) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(s.emoji, fontSize = 96.sp, modifier = Modifier.bob())
        Text(s.title, style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 12.dp))
        Text(s.body, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 18.dp))
        Spacer(Modifier.height(12.dp))
        BouncyButton("Got it", { onDone(true) }, Modifier.fillMaxWidth().pulse())
    }
}

@Composable
private fun FlipStep(s: Flip, onDone: (Boolean) -> Unit) {
    var flipped by remember { mutableStateOf(false) }
    val rot by animateFloatAsState(if (flipped) 180f else 0f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessLow), label = "flip")
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("Tap the card 👇", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 18.dp))
        Box(
            Modifier.fillMaxWidth().height(220.dp).graphicsLayer { rotationY = rot; cameraDistance = 14f * density }
                .clip(RoundedCornerShape(36.dp))
                .background(if (rot < 90f) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.tertiaryContainer)
                .clickable { flipped = !flipped },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                if (rot < 90f) s.front else s.back, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center,
                fontFamily = if (rot < 90f) FontFamily.Monospace else FontFamily.Default,
                modifier = Modifier.padding(20.dp).graphicsLayer { rotationY = if (rot < 90f) 0f else 180f },
            )
        }
        Spacer(Modifier.height(24.dp))
        NextButton(flipped, { onDone(true) })
    }
}

@Composable
private fun OptionButton(text: String, color: Color, shake: Int, mono: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().shake(shake).clip(RoundedCornerShape(26.dp)).background(color)
            .clickable(enabled = enabled, onClick = onClick).padding(22.dp),
    ) { Text(text, style = MaterialTheme.typography.titleLarge, fontFamily = if (mono) FontFamily.Monospace else FontFamily.Default) }
}

@Composable
private fun QuizStep(s: Quiz, onDone: (Boolean) -> Unit) {
    val ctx = LocalContext.current
    val fx = LocalFx.current
    var wrong by remember { mutableStateOf(setOf<Int>()) }
    var solved by remember { mutableStateOf(false) }
    var shakeN by remember { mutableIntStateOf(0) }
    var lastWrong by remember { mutableIntStateOf(-1) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(s.question, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(bottom = 8.dp))
        s.options.forEachIndexed { i, opt ->
            val bg by animateColorAsState(
                when {
                    solved && i == s.answer -> MaterialTheme.colorScheme.tertiaryContainer
                    i in wrong -> MaterialTheme.colorScheme.errorContainer
                    else -> MaterialTheme.colorScheme.surfaceVariant
                }, spring(stiffness = Spring.StiffnessMedium), label = "q$i")
            OptionButton(opt, bg, if (i == lastWrong) shakeN else 0, false, !solved) {
                if (i == s.answer) { solved = true; fx.success(ctx) } else { wrong = wrong + i; lastWrong = i; shakeN++; fx.error(ctx) }
            }
        }
        AnimatedVisibility(solved, enter = fadeIn() + scaleIn(spring(dampingRatio = 0.5f))) {
            Text("✅ " + s.why, style = MaterialTheme.typography.bodyLarge)
        }
        NextButton(solved, { onDone(wrong.isEmpty()) })
    }
}

@Composable
private fun PredictStep(s: Predict, vm: AppViewModel, onDone: (Boolean) -> Unit) {
    val ctx = LocalContext.current
    val fx = LocalFx.current
    var wrong by remember { mutableStateOf(setOf<Int>()) }
    var solved by remember { mutableStateOf(false) }
    var shakeN by remember { mutableIntStateOf(0) }
    var lastWrong by remember { mutableIntStateOf(-1) }
    var result by remember { mutableStateOf<RunResult?>(null) }
    LaunchedEffect(solved) { if (solved) result = vm.runner.run(s.code) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("What will this print? 🔮", style = MaterialTheme.typography.headlineMedium)
        CodeBlock(s.code)
        s.options.forEachIndexed { i, opt ->
            val bg by animateColorAsState(
                when {
                    solved && i == s.answer -> MaterialTheme.colorScheme.tertiaryContainer
                    i in wrong -> MaterialTheme.colorScheme.errorContainer
                    else -> MaterialTheme.colorScheme.surfaceVariant
                }, spring(stiffness = Spring.StiffnessMedium), label = "p$i")
            OptionButton(opt, bg, if (i == lastWrong) shakeN else 0, true, !solved) {
                if (i == s.answer) { solved = true; fx.success(ctx) } else { wrong = wrong + i; lastWrong = i; shakeN++; fx.error(ctx) }
            }
        }
        if (solved) OutputPanel(result, result == null, {})
        NextButton(solved, { onDone(wrong.isEmpty()) })
    }
}

@Composable
private fun FillStep(s: Fill, onDone: (Boolean) -> Unit) {
    val ctx = LocalContext.current
    val fx = LocalFx.current
    val n = s.blanks.size
    val bank = remember(s) { (s.blanks + s.extra).shuffled(Random(s.code.hashCode())) }
    var placed by remember { mutableStateOf(List<Int?>(n) { null }) }
    var mistakes by remember { mutableIntStateOf(0) }
    var solved by remember { mutableStateOf(false) }
    var shakeN by remember { mutableIntStateOf(0) }

    fun check(p: List<Int?>) {
        if (p.indices.all { bank[p[it]!!] == s.blanks[it] }) { solved = true; fx.success(ctx) }
        else {
            mistakes++; shakeN++; fx.error(ctx)
            placed = p.mapIndexed { i, b -> if (bank[b!!] == s.blanks[i]) b else null }
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(s.prompt, style = MaterialTheme.typography.headlineMedium)
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color(0xFF0A0A10)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            var slot = 0
            s.code.split("\n").forEach { line ->
                val parts = line.split("___")
                Row(Modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
                    parts.forEachIndexed { pi, seg ->
                        if (seg.isNotEmpty()) Text(seg, fontFamily = FontFamily.Monospace, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
                        if (pi < parts.size - 1) {
                            val mine = slot++
                            val b = placed[mine]
                            Box(
                                Modifier.padding(horizontal = 3.dp).shake(shakeN).widthIn(min = 52.dp).clip(RoundedCornerShape(10.dp))
                                    .background(if (solved) MaterialTheme.colorScheme.tertiaryContainer else if (b != null) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable(enabled = b != null && !solved) { placed = placed.toMutableList().also { it[mine] = null } }
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                contentAlignment = Alignment.Center,
                            ) { Text(b?.let { bank[it] } ?: "   ", fontFamily = FontFamily.Monospace, fontSize = 15.sp, fontWeight = FontWeight.Bold) }
                        }
                    }
                }
            }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            bank.forEachIndexed { i, chip ->
                val used = i in placed
                Box(
                    Modifier.clip(RoundedCornerShape(16.dp))
                        .background(if (used) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.secondaryContainer)
                        .clickable(enabled = !used && !solved) {
                            val at = placed.indexOfFirst { it == null }
                            if (at >= 0) {
                                val np = placed.toMutableList().also { it[at] = i }
                                placed = np
                                if (np.none { it == null }) check(np)
                            }
                        }.padding(horizontal = 18.dp, vertical = 12.dp),
                ) { Text(chip, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = if (used) Color.Transparent else MaterialTheme.colorScheme.onSecondaryContainer) }
            }
        }
        NextButton(solved, { onDone(mistakes == 0) })
    }
}

@Composable
private fun OrderStep(s: Order, onDone: (Boolean) -> Unit) {
    val ctx = LocalContext.current
    val fx = LocalFx.current
    val order = remember(s) {
        var l = s.lines.indices.toList().shuffled(Random(s.lines.joinToString().hashCode()))
        if (l.map { s.lines[it] } == s.lines) l = l.drop(1) + l.first()
        l
    }
    var chosen by remember { mutableStateOf(listOf<Int>()) }
    var mistakes by remember { mutableIntStateOf(0) }
    var solved by remember { mutableStateOf(false) }
    var shakeN by remember { mutableIntStateOf(0) }

    fun check(c: List<Int>) {
        if (c.map { s.lines[it] } == s.lines) { solved = true; fx.success(ctx) }
        else { mistakes++; shakeN++; fx.error(ctx); chosen = emptyList() }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(s.prompt, style = MaterialTheme.typography.headlineMedium)
        Text("Tap the lines in the right order.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Column(
            Modifier.fillMaxWidth().shake(shakeN).clip(RoundedCornerShape(22.dp))
                .background(if (solved) MaterialTheme.colorScheme.tertiaryContainer else Color(0xFF0A0A10)).padding(14.dp).height((26 * s.lines.size + 28).dp),
        ) {
            chosen.forEach { i ->
                Text(s.lines[i], fontFamily = FontFamily.Monospace, fontSize = 15.sp, lineHeight = 26.sp,
                    color = if (solved) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.clickable(enabled = !solved) { chosen = chosen - i })
            }
        }
        order.filter { it !in chosen }.forEach { i ->
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable(enabled = !solved) {
                        val nc = chosen + i
                        chosen = nc
                        if (nc.size == s.lines.size) check(nc)
                    }.padding(horizontal = 16.dp, vertical = 12.dp),
            ) { Text(s.lines[i], fontFamily = FontFamily.Monospace, fontSize = 15.sp) }
        }
        NextButton(solved, { onDone(mistakes == 0) })
    }
}

@Composable
private fun BugStep(s: Bug, onDone: (Boolean) -> Unit) {
    val ctx = LocalContext.current
    val fx = LocalFx.current
    var solved by remember { mutableStateOf(false) }
    var mistakes by remember { mutableIntStateOf(0) }
    var shakeN by remember { mutableIntStateOf(0) }
    var lastWrong by remember { mutableIntStateOf(-1) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Bug hunt 🐛", style = MaterialTheme.typography.headlineMedium)
        Text(s.prompt, color = MaterialTheme.colorScheme.onSurfaceVariant)
        s.lines.forEachIndexed { i, line ->
            val bg by animateColorAsState(
                when {
                    solved && i == s.bad -> MaterialTheme.colorScheme.errorContainer
                    else -> Color(0xFF0A0A10)
                }, spring(stiffness = Spring.StiffnessMedium), label = "b$i")
            Row(
                Modifier.fillMaxWidth().shake(if (i == lastWrong) shakeN else 0).clip(RoundedCornerShape(16.dp)).background(bg)
                    .clickable(enabled = !solved) {
                        if (i == s.bad) { solved = true; fx.success(ctx) } else { mistakes++; lastWrong = i; shakeN++; fx.error(ctx) }
                    }.padding(horizontal = 14.dp, vertical = 14.dp),
            ) {
                Text("${i + 1}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontFamily = FontFamily.Monospace, modifier = Modifier.padding(end = 14.dp))
                Text(line, fontFamily = FontFamily.Monospace, fontSize = 15.sp)
            }
        }
        AnimatedVisibility(solved, enter = fadeIn() + scaleIn(spring(dampingRatio = 0.5f))) {
            Text("🐛 Found it! " + s.why, style = MaterialTheme.typography.bodyLarge)
        }
        NextButton(solved, { onDone(mistakes == 0) })
    }
}

private fun norm(s: String) = s.filter { !it.isWhitespace() }.replace('\'', '"')

@Composable
private fun RecallStep(s: Recall, onDone: (Boolean) -> Unit) {
    val ctx = LocalContext.current
    val fx = LocalFx.current
    var showing by remember { mutableStateOf(true) }
    var typed by remember { mutableStateOf("") }
    var mistakes by remember { mutableIntStateOf(0) }
    var solved by remember { mutableStateOf(false) }
    var shakeN by remember { mutableIntStateOf(0) }
    var peekKey by remember { mutableIntStateOf(0) }
    val bar = remember { Animatable(1f) }
    val seconds = (s.code.length / 7).coerceIn(4, 12)
    LaunchedEffect(peekKey) {
        showing = true
        bar.snapTo(1f)
        bar.animateTo(0f, tween(if (peekKey == 0) seconds * 1000 else 3000, easing = LinearEasing))
        showing = false
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("From memory 🧠", style = MaterialTheme.typography.headlineMedium)
        Text(s.prompt, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (showing) {
            CodeBlock(s.code)
            Box(Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)) {
                Box(Modifier.fillMaxWidth(bar.value).fillMaxSize().clip(CircleShape).background(MaterialTheme.colorScheme.secondary))
            }
            BouncyButton("I've got it ✅", { showing = false }, big = false)
        } else {
            Box(Modifier.shake(shakeN)) {
                CodeEditor(typed, { if (!solved) typed = it }, null, minHeight = 100)
            }
            if (!solved) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    BouncyButton("Check ✔", {
                        if (norm(typed) == norm(s.code)) { solved = true; fx.success(ctx) }
                        else { mistakes++; shakeN++; fx.error(ctx) }
                    }, Modifier.weight(1f))
                    BouncyButton("Peek 👀", { mistakes++; peekKey++ }, big = false,
                        container = MaterialTheme.colorScheme.surfaceVariant, content = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (mistakes > 0) Text("Not quite. Check spaces, quotes and brackets.", color = MaterialTheme.colorScheme.secondary)
            }
        }
        NextButton(solved, { onDone(mistakes == 0) })
    }
}

@Composable
private fun CodeStepView(s: CodeStep, vm: AppViewModel, gameName: String, onDone: (Boolean) -> Unit) {
    val ctx = LocalContext.current
    val fx = LocalFx.current
    val scope = rememberCoroutineScope()
    var code by remember { mutableStateOf(s.starter) }
    var result by remember { mutableStateOf<RunResult?>(null) }
    var running by remember { mutableStateOf(false) }
    var passed by remember { mutableStateOf(false) }
    var fails by remember { mutableIntStateOf(0) }
    var hint by remember { mutableStateOf(false) }
    var nudge by remember { mutableStateOf<String?>(null) }
    var launched by remember { mutableStateOf(false) }
    var burst by remember { mutableIntStateOf(0) }

    fun matches(out: String): Boolean =
        (s.expect == null || out.contains(s.expect, ignoreCase = true)) &&
            (s.exact == null || out.trim() == s.exact) && (s.forbid == null || !out.contains(s.forbid))

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(s.prompt, style = MaterialTheme.typography.titleLarge)
            CodeEditor(code, { code = it }, result?.error?.line, minHeight = if (s.game) 260 else 110)
            if (!s.game) {
                OutputPanel(result, running, { fx2 -> code = PyRunner.applyFix(code, fx2); result = null; nudge = null })
                nudge?.let { Text(it, color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.bodyLarge) }
            }
            if (hint && s.hint.isNotEmpty()) Text("💡 " + s.hint, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.secondary)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (s.game) {
                    BouncyButton("Run game 🎮", { vm.launchGame(ctx, "${gameName}_${s.starter.hashCode()}", code); launched = true }, Modifier.weight(1f))
                } else {
                    BouncyButton(if (running) "Running…" else "Run ▶", {
                        running = true; nudge = null
                        scope.launch {
                            val r = vm.runner.run(code, s.inputs)
                            result = r; running = false
                            when {
                                r.ok && matches(r.stdout) -> { passed = true; burst++; fx.success(ctx) }
                                !r.ok -> { fails++; fx.error(ctx) }
                                else -> {
                                    fails++; fx.error(ctx)
                                    nudge = s.exact?.let { "Almost! It should print exactly:\n$it" } ?: s.expect?.let { "Almost! The output should include: $it" } ?: "Not quite yet. Re-read the goal."
                                }
                            }
                        }
                    }, Modifier.weight(1f), enabled = !running)
                }
                BouncyButton("💡", { hint = true }, big = false, container = MaterialTheme.colorScheme.surfaceVariant, content = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (fails >= 2 && !passed && s.solution != null) {
                BouncyButton("Show me the answer 🔍", { code = s.solution; result = null; nudge = null }, big = false,
                    container = MaterialTheme.colorScheme.secondaryContainer, content = MaterialTheme.colorScheme.onSecondaryContainer)
            }
            NextButton(passed || launched, { onDone(fails == 0) }, if (passed) "Nailed it! Next ➜" else "I saw it! Next ➜")
            Spacer(Modifier.height(24.dp))
        }
        Confetti(burst)
    }
}

// ───────────────────────── wrappers ─────────────────────────

@Composable
fun LessonScreen(vm: AppViewModel, lessonId: String, onExit: () -> Unit) {
    val lesson = remember(lessonId) { com.councilcj.pygamespike.data.Curriculum.lesson(lessonId) }
    if (lesson == null) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.Center) { BouncyButton("Lesson not found. Back", onExit) }
        return
    }
    SessionScreen(
        vm, lesson.steps, lesson.title, null, "lesson_${lesson.id}", { _, _ -> },
        onComplete = { r, report ->
            val bonus = minOf(r.bestCombo, 6) * 3
            vm.awardLesson(lesson, bonus) { a -> report(a.gained, if (a.after != a.before) a.after else null) }
        },
        onRetry = null, onExit = onExit,
    )
}

/** Daily spaced-repetition review. [practice] = pick random learned drills even if nothing is due. */
@Composable
fun DrillScreen(vm: AppViewModel, practice: Boolean, onExit: () -> Unit) {
    val st = vm.state.collectAsState().value ?: return
    val cards = remember {
        val today = java.time.LocalDate.now().toEpochDay()
        val due = st.srs.filter { it.value.due <= today }.keys.toList().shuffled().take(10)
        val ids = if (!practice && due.isNotEmpty()) due
        else st.srs.keys.toList().shuffled().take(8)
        ids.mapNotNull { id -> com.councilcj.pygamespike.data.Curriculum.cardStep(id)?.let { id to it } }
    }
    if (cards.isEmpty()) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).systemBarsPadding().padding(24.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("🧠", fontSize = 90.sp)
                Text("Nothing to review yet", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                Text("Finish a lesson and its quick drills show up here.", textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 12.dp))
                BouncyButton("Back", onExit)
            }
        }
        return
    }
    val results = remember { mutableMapOf<String, Boolean>() }
    SessionScreen(
        vm, cards.map { it.second }, "Daily drill", null, "drill", { i, first -> results[cards[i].first] = first },
        onComplete = { r, report ->
            vm.gradeCards(results.toMap())
            vm.addXp(r.firstTry * 3 + r.total + minOf(r.bestCombo, 8)) { a -> report(a.gained, if (a.after != a.before) a.after else null) }
        },
        onRetry = null, onExit = onExit,
    )
}

@Composable
fun BossScreen(vm: AppViewModel, levelN: Int, onExit: () -> Unit) {
    val level = remember(levelN) { com.councilcj.pygamespike.data.Curriculum.level(levelN) }
    if (level == null) { onExit(); return }
    var attempt by remember { mutableIntStateOf(0) }
    androidx.compose.runtime.key(attempt) {
        val picks = remember {
            com.councilcj.pygamespike.data.Curriculum.drillsOf(level).shuffled().take(8).map { it.second }
        }
        SessionScreen(
            vm, picks, "Boss: ${level.name}", 3, "boss", { _, _ -> },
            onComplete = { r, report ->
                vm.award("BOSS-$levelN", level.bossXp + r.livesLeft * 10) { a -> report(a.gained, if (a.after != a.before) a.after else null) }
            },
            onRetry = { attempt++ }, onExit = onExit,
        )
    }
}

