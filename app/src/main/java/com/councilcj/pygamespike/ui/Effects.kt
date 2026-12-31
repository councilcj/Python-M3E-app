package com.councilcj.pygamespike.ui

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

object Haptics {
    private fun vib(ctx: Context): Vibrator? = try {
        if (Build.VERSION.SDK_INT >= 31) ctx.getSystemService(VibratorManager::class.java)?.defaultVibrator
        else @Suppress("DEPRECATION") (ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator)
    } catch (_: Throwable) { null }

    private fun play(ctx: Context, on: Boolean, composition: (() -> VibrationEffect)?, wave: VibrationEffect) {
        if (!on) return
        val v = vib(ctx) ?: return
        try { v.vibrate(wave.takeIf { composition == null } ?: composition!!()) } catch (_: Throwable) {}
    }

    fun success(ctx: Context, on: Boolean) = play(ctx, on, null,
        VibrationEffect.createWaveform(longArrayOf(0, 18, 40, 34), intArrayOf(0, 110, 0, 255), -1))

    fun error(ctx: Context, on: Boolean) = play(ctx, on, null,
        VibrationEffect.createWaveform(longArrayOf(0, 60, 50, 90), intArrayOf(0, 255, 0, 160), -1))

    fun levelUp(ctx: Context, on: Boolean) = play(ctx, on, null,
        VibrationEffect.createWaveform(longArrayOf(0, 20, 30, 30, 30, 45, 40, 120), intArrayOf(0, 80, 0, 140, 0, 220, 0, 255), -1))

    fun tick(ctx: Context, on: Boolean) = play(ctx, on, null, VibrationEffect.createOneShot(12, 90))
}

@Composable
fun BouncyButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    container: Color = MaterialTheme.colorScheme.primary,
    content: Color = MaterialTheme.colorScheme.onPrimary,
    big: Boolean = true,
) {
    val src = remember { MutableInteractionSource() }
    val fx = LocalFx.current
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val low = LocalLowEnd.current
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.9f else 1f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMedium), label = "press")
    Box(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(if (low) rc(4) else RoundedCornerShape(if (big) 32.dp else 20.dp))
            .background(if (enabled) container else MaterialTheme.colorScheme.surfaceVariant)
            .clickable(interactionSource = src, indication = null, enabled = enabled, onClick = { Haptics.tick(ctx, fx.haptics); onClick() })
            .padding(horizontal = if (big) 28.dp else 18.dp, vertical = if (low) (if (big) 14.dp else 9.dp) else (if (big) 20.dp else 11.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            if (low) text.uppercase() else text,
            color = if (enabled) content else MaterialTheme.colorScheme.onSurfaceVariant,
            style = if (low) MaterialTheme.typography.labelLarge else if (big) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
            fontWeight = if (low) FontWeight.Medium else FontWeight.ExtraBold,
        )
    }
}

/** Springy fill bar. */
@Composable
fun XpBar(progress: Float, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.primary) {
    val p by animateFloatAsState(progress.coerceIn(0f, 1f), spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessLow), label = "xp")
    Box(modifier.fillMaxWidth().height(18.dp).clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.surfaceVariant)) {
        Box(Modifier.fillMaxWidth(p).fillMaxSize().clip(RoundedCornerShape(50)).background(color))
    }
}

fun Modifier.shake(trigger: Int): Modifier = composed {
    if (LocalLowEnd.current) return@composed this
    val off = remember { Animatable(0f) }
    LaunchedEffect(trigger) {
        if (trigger > 0) {
            off.snapTo(0f)
            off.animateTo(18f, spring(dampingRatio = 0.5f, stiffness = 3000f))
            off.animateTo(0f, spring(dampingRatio = 0.2f, stiffness = Spring.StiffnessMedium))
        }
    }
    graphicsLayer { translationX = off.value }
}

private class Particle(
    var x: Float, var y: Float, var vx: Float, var vy: Float,
    val color: Color, val size: Float, var rot: Float, val vr: Float,
)

/** Full-size overlay: bump [trigger] to fire a burst. */
@Composable
fun Confetti(trigger: Int, modifier: Modifier = Modifier) {
    if (LocalLowEnd.current) return
    val particles = remember { mutableStateListOf<Particle>() }
    var tick by remember { mutableIntStateOf(0) }
    var area by remember { mutableStateOf(IntSize.Zero) }
    val palette = listOf(
        MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.tertiary,
        Color(0xFFFFD54F), Color(0xFF69F0AE), Color(0xFFFF5252), Color(0xFF40C4FF),
    )
    LaunchedEffect(trigger) {
        if (trigger == 0) return@LaunchedEffect
        val rnd = Random(trigger * 7919)
        val cx = if (area.width > 0) area.width / 2f else 500f
        val cy = if (area.height > 0) area.height * 0.3f else 500f
        particles.clear()
        repeat(150) {
            val a = rnd.nextFloat() * 6.2832f
            val sp = 500f + rnd.nextFloat() * 1100f
            particles.add(Particle(cx, cy, cos(a) * sp, sin(a) * sp - 600f, palette[rnd.nextInt(palette.size)],
                14f + rnd.nextFloat() * 18f, rnd.nextFloat() * 360f, -420f + rnd.nextFloat() * 840f))
        }
        var last = androidx.compose.runtime.withFrameNanos { it }
        val start = last
        while (true) {
            val now = androidx.compose.runtime.withFrameNanos { it }
            val dt = (now - last) / 1e9f
            last = now
            for (p in particles) {
                p.vy += 1900f * dt
                p.vx *= (1f - 0.9f * dt)
                p.x += p.vx * dt; p.y += p.vy * dt; p.rot += p.vr * dt
            }
            tick++
            if ((now - start) / 1e9f > 2.8f) break
        }
        particles.clear()
        tick++
    }
    Canvas(modifier.fillMaxSize().onSizeChanged { area = it }) {
        @Suppress("UNUSED_VARIABLE") val t = tick
        for (p in particles) {
            rotate(p.rot, Offset(p.x, p.y)) { drawRect(p.color, Offset(p.x, p.y), Size(p.size, p.size * 0.55f)) }
        }
    }
}
