package com.councilcj.pygamespike.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.councilcj.pygamespike.data.FixAction
import com.councilcj.pygamespike.data.RunResult

/** Retro-console output plus the Friendly Error card. */
@Composable
fun OutputPanel(result: RunResult?, running: Boolean, onFix: (FixAction) -> Unit, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Column(modifier.fillMaxWidth()) {
        AnimatedVisibility(running || result != null, enter = fadeIn() + expandVertically(spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium))) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color(0xFF05080A)).padding(16.dp)) {
                Text("▶ OUTPUT", color = cs.primary, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Spacer(Modifier.height(6.dp))
                val text = when {
                    running -> "running…"
                    result == null -> ""
                    result.stdout.isBlank() && result.error == null -> "(no output)"
                    else -> result.stdout.trimEnd()
                }
                Text(text, color = Color(0xFF7CFFB2), fontFamily = FontFamily.Monospace, fontSize = 15.sp, lineHeight = 22.sp)
            }
        }
        val err = result?.error
        AnimatedVisibility(err != null, enter = fadeIn() + scaleIn(spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium), initialScale = 0.8f)) {
            if (err != null) {
                Column(Modifier.padding(top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(cs.errorContainer).padding(18.dp)) {
                    Text("Oops! 🙈", style = MaterialTheme.typography.titleLarge, color = cs.onErrorContainer)
                    Text(err.headline, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = cs.onErrorContainer, modifier = Modifier.padding(top = 4.dp))
                    Text(err.tip, style = MaterialTheme.typography.bodyLarge, color = cs.onErrorContainer, modifier = Modifier.padding(top = 4.dp))
                    err.fix?.let { fx ->
                        Spacer(Modifier.height(12.dp))
                        BouncyButton("Fix it ✨", { onFix(fx) }, big = false, container = cs.error, content = cs.onError)
                    }
                    if (err.raw.isNotBlank()) {
                        Text(err.raw, fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = cs.onErrorContainer.copy(alpha = 0.6f), modifier = Modifier.padding(top = 10.dp))
                    }
                }
            }
        }
    }
}
