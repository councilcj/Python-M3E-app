package com.councilcj.pygamespike.ui

import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

fun hsv(h: Float, s: Float, v: Float): Color =
    Color.hsv(((h % 360f) + 360f) % 360f, s.coerceIn(0f, 1f), v.coerceIn(0f, 1f))

private fun hueOf(c: Color): Float {
    val a = FloatArray(3)
    android.graphics.Color.colorToHSV(c.toArgb(), a)
    return a[0]
}

private fun boost(c: Color): Color {
    val a = FloatArray(3)
    android.graphics.Color.colorToHSV(c.toArgb(), a)
    return Color.hsv(a[0], (a[1] * 1.3f).coerceIn(0.55f, 1f), a[2].coerceAtLeast(0.92f))
}

/** High-saturation dark palette generated from one seed colour. */
fun seedScheme(seed: Color): ColorScheme {
    val h = hueOf(seed)
    return darkColorScheme(
        primary = hsv(h, 0.72f, 1f), onPrimary = hsv(h, 0.9f, 0.18f),
        primaryContainer = hsv(h, 0.85f, 0.42f), onPrimaryContainer = hsv(h, 0.15f, 1f),
        secondary = hsv(h + 40, 0.65f, 1f), onSecondary = hsv(h + 40, 0.9f, 0.18f),
        secondaryContainer = hsv(h + 40, 0.8f, 0.38f), onSecondaryContainer = hsv(h + 40, 0.15f, 1f),
        tertiary = hsv(h + 170, 0.6f, 1f), onTertiary = hsv(h + 170, 0.9f, 0.18f),
        tertiaryContainer = hsv(h + 170, 0.8f, 0.36f), onTertiaryContainer = hsv(h + 170, 0.15f, 1f),
        background = hsv(h, 0.35f, 0.06f), onBackground = hsv(h, 0.06f, 0.97f),
        surface = hsv(h, 0.35f, 0.07f), onSurface = hsv(h, 0.06f, 0.97f),
        surfaceVariant = hsv(h, 0.3f, 0.18f), onSurfaceVariant = hsv(h, 0.12f, 0.85f),
        surfaceContainer = hsv(h, 0.32f, 0.10f), surfaceContainerHigh = hsv(h, 0.3f, 0.14f),
        surfaceContainerHighest = hsv(h, 0.3f, 0.18f),
        outline = hsv(h, 0.2f, 0.6f),
    )
}

/** Material Design 2 dark baseline: flat surfaces lightened by elevation, teal secondary, small type. */
fun m2Scheme(seed: Color): ColorScheme {
    val h = hueOf(seed)
    val primary = hsv(h, 0.45f, 1f)
    val teal = Color(0xFF03DAC6)
    return darkColorScheme(
        primary = primary, onPrimary = Color.Black,
        primaryContainer = hsv(h, 0.6f, 0.4f), onPrimaryContainer = Color.White,
        secondary = teal, onSecondary = Color.Black,
        secondaryContainer = Color(0xFF018786), onSecondaryContainer = Color.White,
        tertiary = teal, onTertiary = Color.Black,
        tertiaryContainer = Color(0xFF00695C), onTertiaryContainer = Color.White,
        background = Color(0xFF121212), onBackground = Color.White,
        surface = Color(0xFF121212), onSurface = Color.White,
        surfaceVariant = Color(0xFF1E1E1E), onSurfaceVariant = Color(0xB3FFFFFF),
        surfaceContainer = Color(0xFF1E1E1E), surfaceContainerHigh = Color(0xFF232323), surfaceContainerHighest = Color(0xFF282828),
        error = Color(0xFFCF6679), errorContainer = Color(0xFF5C1F2B), onErrorContainer = Color.White,
        outline = Color(0x61FFFFFF),
    )
}

private val M2Type = Typography(
    displayLarge = TextStyle(fontSize = 44.sp, lineHeight = 52.sp, fontWeight = FontWeight.Bold),
    headlineLarge = TextStyle(fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.Bold),
    headlineMedium = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Medium),
    titleLarge = TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.Medium),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Medium),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontSize = 14.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 1.25.sp),
)

private val M2Shapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp), small = RoundedCornerShape(4.dp), medium = RoundedCornerShape(4.dp),
    large = RoundedCornerShape(4.dp), extraLarge = RoundedCornerShape(4.dp),
)

private val BigType = Typography().let { t ->
    t.copy(
        displayLarge = t.displayLarge.copy(fontWeight = FontWeight.Black),
        headlineLarge = t.headlineLarge.copy(fontSize = 38.sp, lineHeight = 44.sp, fontWeight = FontWeight.ExtraBold),
        headlineMedium = t.headlineMedium.copy(fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.ExtraBold),
        titleLarge = t.titleLarge.copy(fontSize = 24.sp, fontWeight = FontWeight.Bold),
        bodyLarge = t.bodyLarge.copy(fontSize = 19.sp, lineHeight = 28.sp),
    )
}

private val BigShapes = Shapes(
    small = RoundedCornerShape(16.dp), medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(32.dp), extraLarge = RoundedCornerShape(40.dp),
)

@Composable
fun PyTheme(seed: Color, useDynamic: Boolean, lowEnd: Boolean = false, content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    if (lowEnd) {
        MaterialTheme(colorScheme = m2Scheme(seed), typography = M2Type, shapes = M2Shapes, content = content)
        return
    }
    val scheme = if (useDynamic && Build.VERSION.SDK_INT >= 31) {
        dynamicDarkColorScheme(ctx).let { it.copy(primary = boost(it.primary), secondary = boost(it.secondary), tertiary = boost(it.tertiary)) }
    } else seedScheme(seed)
    MaterialTheme(colorScheme = scheme, typography = BigType, shapes = BigShapes, content = content)
}
