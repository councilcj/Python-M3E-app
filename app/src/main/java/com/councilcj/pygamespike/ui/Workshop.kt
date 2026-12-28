package com.councilcj.pygamespike.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp

private data class Tool(val icon: String, val title: String, val sub: String, val route: String)

private val TOOLS = listOf(
    Tool("⌨️", "Code lab", "Your own projects: write, run, play", "ide"),
    Tool("🎨", "Studio", "Draw sprites, make sound effects, manage assets", "studio"),
    Tool("💻", "Terminal", "A Python console and a real shell", "terminal"),
    Tool("📦", "Compiler", "Build your game for Windows, macOS, Linux and Android", "compile"),
    Tool("🔓", "Root", "Power-user tools for rooted phones (advanced)", "root"),
)

@Composable
fun WorkshopTab(onOpen: (String) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Column(Modifier.padding(bottom = 6.dp)) {
                Text("Workshop 🛠️", style = MaterialTheme.typography.headlineLarge)
                Text("Everything for building your own games.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        TOOLS.forEachIndexed { i, t ->
            item(key = t.route) {
                Pop(i) {
                    val root = t.route == "root"
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp))
                            .background(if (root) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable { onOpen(t.route) }.padding(22.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(t.icon, style = MaterialTheme.typography.displayLarge, modifier = Modifier.bob(5f))
                        Column(Modifier.padding(start = 18.dp)) {
                            Text(t.title, style = MaterialTheme.typography.titleLarge)
                            Text(t.sub, color = if (root) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
