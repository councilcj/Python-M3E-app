package com.councilcj.pygamespike.ui

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** User feedback preferences, provided once at the app root. */
data class Fx(val haptics: Boolean, val sound: Boolean)

val LocalFx = staticCompositionLocalOf { Fx(true, true) }

/** True when the lightweight Material 2 style and almost no animation should be used. */
val LocalLowEnd = staticCompositionLocalOf { false }

/** True on tablets and unfolded foldables (smallest screen width of 600dp or more), or when forced in Settings. */
val LocalTablet = staticCompositionLocalOf { false }

/** On tablets keeps a screen at a readable width, centered. On phones it does nothing. */
@Composable
fun TabletFrame(maxWidth: androidx.compose.ui.unit.Dp = 680.dp, content: @Composable () -> Unit) {
    if (!LocalTablet.current) { content(); return }
    androidx.compose.foundation.layout.Box(
        androidx.compose.ui.Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.TopCenter,
    ) {
        androidx.compose.foundation.layout.Box(
            androidx.compose.ui.Modifier.widthIn(max = maxWidth).fillMaxHeight(),
        ) { content() }
    }
}

/** Rounded corners: big and friendly normally, flat 4dp (Material 2 style) in low-end mode. */
@Composable
fun rc(n: Int): androidx.compose.ui.graphics.Shape =
    if (LocalLowEnd.current) androidx.compose.foundation.shape.RoundedCornerShape(4.dp) else androidx.compose.foundation.shape.RoundedCornerShape(n.dp)

fun Fx.success(ctx: Context) { Haptics.success(ctx, haptics); Sfx.success(sound) }
fun Fx.error(ctx: Context) { Haptics.error(ctx, haptics); Sfx.error(sound) }
fun Fx.levelUp(ctx: Context) { Haptics.levelUp(ctx, haptics); Sfx.levelUp(sound) }
fun Fx.combo(ctx: Context, n: Int) { Haptics.tick(ctx, haptics); Sfx.combo(n, sound) }

/** Gentle idle bounce for mascots and emoji. */
fun Modifier.bob(amp: Float = 10f): Modifier = composed {
    if (LocalLowEnd.current) return@composed this
    val t = rememberInfiniteTransition(label = "bob")
    val y by t.animateFloat(0f, -amp, infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "y")
    graphicsLayer { translationY = y * density }
}

/** Slow breathing pulse to draw the eye to the main button. */
fun Modifier.pulse(amount: Float = 0.04f): Modifier = composed {
    if (LocalLowEnd.current) return@composed this
    val t = rememberInfiniteTransition(label = "pulse")
    val s by t.animateFloat(1f, 1f + amount, infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "s")
    graphicsLayer { scaleX = s; scaleY = s }
}

/** Staggered spring entrance: items pop in one after another. */
@Composable
fun Pop(index: Int, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    if (LocalLowEnd.current) { content(); return }
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay((index.coerceAtMost(8)) * 55L); shown = true }
    AnimatedVisibility(
        shown, modifier,
        enter = fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) +
            slideInVertically(spring<IntOffset>(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow)) { it / 3 } +
            scaleIn(spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow), initialScale = 0.9f),
    ) { content() }
}
