package com.councilcj.pygamespike.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.councilcj.pygamespike.AppViewModel
import com.councilcj.pygamespike.Award
import com.councilcj.pygamespike.data.CodeStep
import com.councilcj.pygamespike.data.Curriculum
import com.councilcj.pygamespike.data.Flip
import com.councilcj.pygamespike.data.Info
import com.councilcj.pygamespike.data.Lesson
import com.councilcj.pygamespike.data.PyRunner
import com.councilcj.pygamespike.data.Quiz
import com.councilcj.pygamespike.data.RunResult
import com.councilcj.pygamespike.data.Step
import kotlinx.coroutines.launch

@Composable
fun LessonScreen(vm: AppViewModel, lessonId: String, onExit: () -> Unit) {
    val lesson = remember(lessonId) { Curriculum.lesson(lessonId) }
    val st by vm.state.collectAsState()
    val ctx = LocalContext.current
    val haptics = st?.haptics ?: true
    if (lesson == null) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.Center) {
            BouncyButton("Lesson not found. Back", onExit)
        }
        return
    }
    var idx by remember { mutableIntStateOf(0) }
    var award by remember { mutableStateOf<Award?>(null) }
    var burst by remember { mutableIntStateOf(0) }
    val finished = award != null
    val total = lesson.steps.size
    val frac by animateFloatAsState(
        (idx + if (finished) 1 else 0).toFloat() / total, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessLow), label = "prog")

    fun celebrate() { burst++; Haptics.success(ctx, haptics) }
    fun advance() {
        if (idx + 1 < total) idx++ else vm.awardLesson(lesson) { a ->
            award = a; burst++
            if (a.after != a.before) Haptics.levelUp(ctx, haptics) else Haptics.success(ctx, haptics)
        }
    }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).systemBarsPadding()) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BouncyButton("✕", onExit, big = false, container = MaterialTheme.colorScheme.surfaceVariant, content = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.padding(6.dp))
                XpBar(frac, Modifier.weight(1f), color = MaterialTheme.colorScheme.tertiary)
            }
            Spacer(Modifier.height(18.dp))
            if (finished) {
                Finished(lesson, award!!, onExit)
            } else {
                AnimatedContent(
                    targetState = idx, modifier = Modifier.weight(1f),
                    transitionSpec = {
                        (slideInHorizontally(spring<IntOffset>(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow)) { it } + fadeIn()) togetherWith
                            (slideOutHorizontally { -it / 2 } + fadeOut())
                    }, label = "step",
                ) { i ->
                    StepView(lesson, lesson.steps[i], haptics, vm, ::advance, ::celebrate)
                }
            }
        }
        Confetti(burst)
    }
}

@Composable
private fun StepView(lesson: Lesson, step: Step, haptics: Boolean, vm: AppViewModel, onNext: () -> Unit, onCelebrate: () -> Unit) {
    when (step) {
        is Info -> InfoStep(step, onNext)
        is Flip -> FlipStep(step, onNext)
        is Quiz -> QuizStep(step, haptics, onNext)
        is CodeStep -> CodeStepView(lesson, step, haptics, vm, onNext, onCelebrate)
    }
}

@Composable
private fun InfoStep(s: Info, onNext: () -> Unit) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(s.emoji, fontSize = 96.sp)
        Text(s.title, style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 12.dp))
        Text(s.body, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 18.dp))
        Spacer(Modifier.height(12.dp))
        BouncyButton("Got it", onNext, Modifier.fillMaxWidth())
    }
}

@Composable
private fun FlipStep(s: Flip, onNext: () -> Unit) {
    var flipped by remember { mutableStateOf(false) }
    val rot by animateFloatAsState(if (flipped) 180f else 0f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessLow), label = "flip")
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("Tap the card 👇", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 18.dp))
        Box(
            Modifier.fillMaxWidth().height(220.dp)
                .graphicsLayer { rotationY = rot; cameraDistance = 14f * density }
                .clip(RoundedCornerShape(36.dp))
                .background(if (rot < 90f) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.tertiaryContainer)
                .clickable { flipped = !flipped },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                if (rot < 90f) s.front else s.back,
                style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center,
                modifier = Modifier.padding(20.dp).graphicsLayer { rotationY = if (rot < 90f) 0f else 180f },
            )
        }
        Spacer(Modifier.height(24.dp))
        AnimatedVisibility(flipped, enter = scaleIn(spring(dampingRatio = 0.4f)) + fadeIn()) {
            BouncyButton("Next", onNext, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun QuizStep(s: Quiz, haptics: Boolean, onNext: () -> Unit) {
    val ctx = LocalContext.current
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
            Box(
                Modifier.fillMaxWidth().shake(if (i == lastWrong) shakeN else 0).clip(RoundedCornerShape(26.dp)).background(bg)
                    .clickable(enabled = !solved) {
                        if (i == s.answer) { solved = true; Haptics.success(ctx, haptics) }
                        else { wrong = wrong + i; lastWrong = i; shakeN++; Haptics.error(ctx, haptics) }
                    }.padding(22.dp),
            ) { Text(opt, style = MaterialTheme.typography.titleLarge) }
        }
        AnimatedVisibility(solved, enter = fadeIn() + scaleIn(spring(dampingRatio = 0.5f))) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("✅ " + s.why, style = MaterialTheme.typography.bodyLarge)
                BouncyButton("Next", onNext, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun CodeStepView(lesson: Lesson, s: CodeStep, haptics: Boolean, vm: AppViewModel, onNext: () -> Unit, onCelebrate: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var code by remember { mutableStateOf(s.starter) }
    var result by remember { mutableStateOf<RunResult?>(null) }
    var running by remember { mutableStateOf(false) }
    var passed by remember { mutableStateOf(false) }
    var hint by remember { mutableStateOf(false) }
    var nudge by remember { mutableStateOf<String?>(null) }
    var launched by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(s.prompt, style = MaterialTheme.typography.titleLarge)
        CodeEditor(code, { code = it }, result?.error?.line, minHeight = if (s.game) 260 else 110)
        if (!s.game) {
            OutputPanel(result, running, { fx -> code = PyRunner.applyFix(code, fx); result = null; nudge = null })
            nudge?.let { Text(it, color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.bodyLarge) }
        }
        if (hint) Text("💡 " + s.hint, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.secondary)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (s.game) {
                BouncyButton("Run game 🎮", { vm.launchGame(ctx, "lesson_${lesson.id}", code); launched = true }, Modifier.weight(1f))
            } else {
                BouncyButton(if (running) "Running…" else "Run ▶", {
                    running = true; nudge = null
                    scope.launch {
                        val r = vm.runner.run(code, s.inputs)
                        result = r; running = false
                        val ok = r.ok && (s.expect == null || r.stdout.contains(s.expect, ignoreCase = true))
                        when {
                            ok -> { passed = true; onCelebrate() }
                            !r.ok -> Haptics.error(ctx, haptics)
                            else -> { nudge = "Almost! The output should include: ${s.expect}"; Haptics.error(ctx, haptics) }
                        }
                    }
                }, Modifier.weight(1f), enabled = !running)
            }
            BouncyButton("💡", { hint = true }, big = false, container = MaterialTheme.colorScheme.surfaceVariant, content = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        AnimatedVisibility(passed || launched, enter = fadeIn() + scaleIn(spring(dampingRatio = 0.4f))) {
            BouncyButton(if (passed) "Nailed it! Next ➜" else "I saw it! Next ➜", onNext, Modifier.fillMaxWidth(),
                container = MaterialTheme.colorScheme.tertiary, content = MaterialTheme.colorScheme.onTertiary)
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun Finished(lesson: Lesson, a: Award, onExit: () -> Unit) {
    val xp by animateIntAsState(a.gained, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessLow), label = "gxp")
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(if (a.after != a.before) a.after.emoji else "🎉", fontSize = 110.sp)
        Text(if (a.after != a.before) "RANK UP!" else "LESSON COMPLETE", style = MaterialTheme.typography.displayLarge, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.primary)
        if (a.after != a.before) Text("You are now ${a.after.name}", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(top = 8.dp))
        Text("+$xp XP", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.tertiary, modifier = Modifier.padding(vertical = 22.dp))
        if (!a.firstTime) Text("Replay bonus", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(20.dp))
        BouncyButton("Back to path", onExit, Modifier.fillMaxWidth())
    }
}
