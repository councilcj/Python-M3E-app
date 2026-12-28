package com.councilcj.pygamespike.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.councilcj.pygamespike.AppViewModel
import com.councilcj.pygamespike.data.SfxParams
import com.councilcj.pygamespike.data.SoundGen
import java.io.File

private fun previewScript(file: File): String {
    val n = file.name
    val isSound = file.extension.lowercase() in listOf("wav", "ogg", "mp3")
    return if (isSound) """import pygame

pygame.init()
pygame.mixer.init()
screen = pygame.display.set_mode((0, 0))
w, h = screen.get_size()
clock = pygame.time.Clock()
font = pygame.font.Font(None, 64)
snd = pygame.mixer.Sound("assets/$n")
snd.play()

running = True
while running:
    for event in pygame.event.get():
        if event.type == pygame.QUIT:
            running = False
        if event.type == pygame.MOUSEBUTTONDOWN:
            snd.play()
    screen.fill((16, 24, 32))
    label = font.render("Tap to play $n", True, (255, 200, 60))
    screen.blit(label, (w // 2 - label.get_width() // 2, h // 2 - 30))
    pygame.display.flip()
    clock.tick(60)

pygame.quit()
""" else """import pygame

pygame.init()
screen = pygame.display.set_mode((0, 0))
w, h = screen.get_size()
clock = pygame.time.Clock()
font = pygame.font.Font(None, 48)
img = pygame.image.load("assets/$n").convert_alpha()
iw, ih = img.get_size()
scale = max(1, int(min(w, h) * 0.6 / max(iw, ih)))
big = pygame.transform.scale(img, (iw * scale, ih * scale))

running = True
while running:
    for event in pygame.event.get():
        if event.type == pygame.QUIT:
            running = False
    screen.fill((16, 24, 32))
    screen.blit(big, (w // 2 - big.get_width() // 2, h // 2 - big.get_height() // 2))
    label = font.render("$n  " + str(iw) + "x" + str(ih), True, (255, 200, 60))
    screen.blit(label, (20, 20))
    pygame.display.flip()
    clock.tick(60)

pygame.quit()
"""
}

private fun snippet(f: File): String {
    val p = "assets/${f.name}"
    return when (f.extension.lowercase()) {
        "png", "jpg", "jpeg", "bmp" -> "player_image = pygame.image.load('$p').convert_alpha()"
        "wav", "ogg", "mp3" -> "sound = pygame.mixer.Sound('$p')\nsound.play()"
        else -> "open('$p')"
    }
}

@Composable
fun StudioScreen(vm: AppViewModel, onBack: () -> Unit) {
    val st by vm.state.collectAsState()
    val s = st ?: return
    val project = s.project.takeIf { it in vm.projects.list() } ?: vm.projects.ensureDefault()
    var tab by remember { mutableIntStateOf(0) }
    var tick by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).systemBarsPadding().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BouncyButton("←", onBack, big = false, container = MaterialTheme.colorScheme.surfaceVariant, content = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Studio 🎨", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
        }
        Text("Project: $project", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 6.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Assets", "Sounds", "Sprites").forEachIndexed { i, l ->
                BouncyButton(l, { tab = i }, big = false,
                    container = if (tab == i) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    content = if (tab == i) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(12.dp))
        Box(Modifier.weight(1f)) {
            when (tab) {
                0 -> AssetsTab(vm, project, tick) { tick++ }
                1 -> SoundsTab(vm, project) { tick++ }
                else -> SpritesTab(vm, project, tick) { tick++ }
            }
        }
    }
}

@Composable
private fun AssetsTab(vm: AppViewModel, project: String, tick: Int, onChanged: () -> Unit) {
    val ctx = LocalContext.current
    val assets = remember(project, tick) { vm.projects.assets(project) }
    var selected by remember { mutableStateOf<File?>(null) }
    var msg by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris: List<Uri> ->
        var n = 0
        uris.forEach { uri ->
            val raw = ctx.contentResolver.query(uri, null, null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(c.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME)) else null
            } ?: "asset_${System.currentTimeMillis()}"
            val name = raw.replace(Regex("[^A-Za-z0-9_.-]"), "_")
            val dest = File(File(vm.projects.dir(project), "assets").apply { mkdirs() }, name)
            ctx.contentResolver.openInputStream(uri)?.use { i -> dest.outputStream().use { o -> i.copyTo(o) } }
            n++
        }
        if (n > 0) { msg = "Imported $n file(s)"; onChanged() }
    }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        BouncyButton("＋ Import PNG / WAV / OGG", { picker.launch(arrayOf("image/*", "audio/*")) }, Modifier.fillMaxWidth(), big = false)
        msg?.let { Text(it, color = MaterialTheme.colorScheme.tertiary) }
        if (assets.isEmpty()) Text("No assets yet. Import files, or make some in Sounds and Sprites.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            assets.forEach { f ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh).clickable { selected = f }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(when (f.extension.lowercase()) { "png", "jpg", "jpeg", "bmp" -> "🖼️"; "wav", "ogg", "mp3" -> "🔊"; else -> "📄" }, style = MaterialTheme.typography.headlineMedium)
                    Column(Modifier.padding(start = 14.dp)) {
                        Text(f.name, style = MaterialTheme.typography.titleMedium)
                        Text("${f.length() / 1024} KB", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
    selected?.let { f ->
        val isImg = f.extension.lowercase() in listOf("png", "jpg", "jpeg", "bmp")
        val isSnd = f.extension.lowercase() in listOf("wav", "ogg", "mp3")
        AlertDialog(
            onDismissRequest = { selected = null },
            title = { Text(f.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (isImg) {
                        val bmp = remember(f) { BitmapFactory.decodeFile(f.absolutePath) }
                        if (bmp != null) {
                            Image(bmp.asImageBitmap(), f.name, Modifier.fillMaxWidth().height(160.dp).background(Color(0xFF222222)), contentScale = ContentScale.Fit, filterQuality = FilterQuality.None)
                            Text("${bmp.width} × ${bmp.height} px", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (isSnd) BouncyButton("Play ▶", { try { MediaPlayer().apply { setDataSource(f.absolutePath); prepare(); start(); setOnCompletionListener { release() } } } catch (_: Throwable) {} }, big = false)
                    Text(snippet(f), fontFamily = FontFamily.Monospace, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF0A0A10)).padding(12.dp))
                    if (isImg || isSnd) BouncyButton("Test in a game 🎮", {
                        val script = File(vm.projects.dir(project), "_preview.py").apply { writeText(previewScript(f)) }
                        vm.launchFile(ctx, script)
                    }, big = false, container = MaterialTheme.colorScheme.secondary, content = MaterialTheme.colorScheme.onSecondary)
                }
            },
            confirmButton = { TextButton({ selected = null }) { Text("Close") } },
            dismissButton = { TextButton({ f.delete(); selected = null; onChanged() }) { Text("Delete") } },
        )
    }
}

@Composable
private fun SoundsTab(vm: AppViewModel, project: String, onChanged: () -> Unit) {
    var p by remember { mutableStateOf(SoundGen.presets.getValue("Coin")) }
    var name by remember { mutableStateOf("coin") }
    var msg by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Pick a preset, tweak it, then save it into your project.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SoundGen.presets.forEach { (n, pr) ->
                BouncyButton(n, { p = pr; name = n.lowercase().replace(" ", "_").replace("-", "") }, big = false,
                    container = MaterialTheme.colorScheme.secondaryContainer, content = MaterialTheme.colorScheme.onSecondaryContainer)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Square", "Saw", "Sine", "Noise").forEachIndexed { i, l ->
                BouncyButton(l, { p = p.copy(wave = i) }, big = false,
                    container = if (p.wave == i) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    content = if (p.wave == i) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        LabeledSlider("Pitch", p.freq, 60f..2000f) { p = p.copy(freq = it) }
        LabeledSlider("Slide", p.slide, -0.9f..3f) { p = p.copy(slide = it) }
        LabeledSlider("Length", p.dur, 0.05f..1.2f) { p = p.copy(dur = it) }
        LabeledSlider("Fade out", p.decay, 0.3f..4f) { p = p.copy(decay = it) }
        LabeledSlider("Wobble", p.vibrato, 0f..0.5f) { p = p.copy(vibrato = it) }
        BouncyButton("Play ▶", { SoundGen.play(SoundGen.render(p)) }, Modifier.fillMaxWidth())
        OutlinedTextField(name, { name = it }, label = { Text("File name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        BouncyButton("Save to assets 💾", {
            val n = name.replace(Regex("[^A-Za-z0-9_-]"), "").ifEmpty { "sound" }
            File(File(vm.projects.dir(project), "assets").apply { mkdirs() }, "$n.wav").writeBytes(SoundGen.wav(SoundGen.render(p)))
            msg = "Saved assets/$n.wav\nUse it: pygame.mixer.Sound('assets/$n.wav').play()"
            onChanged()
        }, Modifier.fillMaxWidth(), container = MaterialTheme.colorScheme.tertiary, content = MaterialTheme.colorScheme.onTertiary)
        msg?.let { Text(it, fontFamily = FontFamily.Monospace, fontSize = 13.sp, color = MaterialTheme.colorScheme.tertiary) }
    }
}

@Composable
private fun LabeledSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Column {
        Text("$label: ${"%.2f".format(value)}", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Slider(value, onChange, valueRange = range)
    }
}

private val PALETTE = listOf(
    0xFF000000, 0xFFFFFFFF, 0xFF9E9E9E, 0xFF5D4037, 0xFFE53935, 0xFFFF7043, 0xFFFFCA28, 0xFFFFF59D,
    0xFF66BB6A, 0xFF2E7D32, 0xFF26C6DA, 0xFF42A5F5, 0xFF1565C0, 0xFF7E57C2, 0xFFEC407A, 0xFFF8BBD0,
).map { it.toInt() }

@Composable
private fun SpritesTab(vm: AppViewModel, project: String, tick: Int, onChanged: () -> Unit) {
    val ctx = LocalContext.current
    var g by remember { mutableIntStateOf(16) }
    var pixels by remember { mutableStateOf(IntArray(16 * 16)) }
    var color by remember { mutableIntStateOf(PALETTE[8]) }
    var tool by remember { mutableIntStateOf(0) } // 0 pen, 1 eraser, 2 fill
    val undo = remember { mutableStateListOf<IntArray>() }
    var name by remember { mutableStateOf("hero") }
    var scale by remember { mutableIntStateOf(4) }
    var msg by remember { mutableStateOf<String?>(null) }
    val pngs = remember(project, tick) { vm.projects.assets(project).filter { it.extension.lowercase() == "png" } }

    fun resize(n: Int) { g = n; pixels = IntArray(n * n); undo.clear() }
    fun push() { undo.add(pixels.copyOf()); if (undo.size > 30) undo.removeAt(0) }

    fun fill(start: Int, c: Int) {
        val target = pixels[start]
        if (target == c) return
        val px = pixels.copyOf()
        val stack = ArrayDeque<Int>(); stack.add(start)
        while (stack.isNotEmpty()) {
            val i = stack.removeLast()
            if (px[i] != target) continue
            px[i] = c
            val x = i % g; val y = i / g
            if (x > 0) stack.add(i - 1); if (x < g - 1) stack.add(i + 1)
            if (y > 0) stack.add(i - g); if (y < g - 1) stack.add(i + g)
        }
        pixels = px
    }

    fun paint(pos: Offset, size: IntSize) {
        val cell = size.width.toFloat() / g
        val x = (pos.x / cell).toInt(); val y = (pos.y / cell).toInt()
        if (x !in 0 until g || y !in 0 until g) return
        val i = y * g + x
        when (tool) {
            0 -> if (pixels[i] != color) pixels = pixels.copyOf().also { it[i] = color }
            1 -> if (pixels[i] != 0) pixels = pixels.copyOf().also { it[i] = 0 }
            else -> fill(i, color)
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Grid", color = MaterialTheme.colorScheme.onSurfaceVariant)
            listOf(8, 16, 32).forEach { n ->
                BouncyButton("$n", { resize(n) }, big = false,
                    container = if (g == n) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    content = if (g == n) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.weight(1f))
            BouncyButton("↶", { if (undo.isNotEmpty()) pixels = undo.removeAt(undo.size - 1) }, big = false, container = MaterialTheme.colorScheme.surfaceVariant, content = MaterialTheme.colorScheme.onSurfaceVariant)
            BouncyButton("🗑", { push(); pixels = IntArray(g * g) }, big = false, container = MaterialTheme.colorScheme.errorContainer, content = MaterialTheme.colorScheme.onErrorContainer)
        }
        Canvas(
            Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(16.dp))
                .pointerInput(g, tool, color) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        push()
                        paint(down.position, size)
                        do {
                            val ev = awaitPointerEvent()
                            ev.changes.forEach { if (it.pressed) { paint(it.position, size); it.consume() } }
                        } while (ev.changes.any { it.pressed })
                    }
                },
        ) {
            val cell = size.width / g
            for (y in 0 until g) for (x in 0 until g) {
                val tl = Offset(x * cell, y * cell)
                drawRect(if ((x + y) % 2 == 0) Color(0xFF3A3A3A) else Color(0xFF2E2E2E), tl, Size(cell, cell))
                val c = pixels[y * g + x]
                if (c != 0) drawRect(Color(c), tl, Size(cell, cell))
            }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PALETTE.forEach { c ->
                Box(Modifier.size(38.dp).clip(CircleShape).background(Color(c)).then(if (c == color && tool != 1) Modifier.border(3.dp, Color.White, CircleShape) else Modifier)
                    .clickable { color = c; if (tool == 1) tool = 0 })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("✏️ Pen", "🧽 Erase", "🪣 Fill").forEachIndexed { i, l ->
                BouncyButton(l, { tool = i }, big = false,
                    container = if (tool == i) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    content = if (tool == i) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        OutlinedTextField(name, { name = it }, label = { Text("Sprite name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Save size", color = MaterialTheme.colorScheme.onSurfaceVariant)
            listOf(1, 4, 8).forEach { s ->
                BouncyButton("×$s (${g * s}px)", { scale = s }, big = false,
                    container = if (scale == s) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant,
                    content = if (scale == s) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        BouncyButton("Save PNG to assets 💾", {
            val n = name.replace(Regex("[^A-Za-z0-9_-]"), "").ifEmpty { "sprite" }
            val bmp = Bitmap.createBitmap(g, g, Bitmap.Config.ARGB_8888)
            bmp.setPixels(pixels, 0, g, 0, 0, g, g)
            val out = if (scale > 1) Bitmap.createScaledBitmap(bmp, g * scale, g * scale, false) else bmp
            val f = File(File(vm.projects.dir(project), "assets").apply { mkdirs() }, "$n.png")
            f.outputStream().use { out.compress(Bitmap.CompressFormat.PNG, 100, it) }
            msg = "Saved assets/$n.png\nUse it: pygame.image.load('assets/$n.png').convert_alpha()"
            onChanged()
        }, Modifier.fillMaxWidth(), container = MaterialTheme.colorScheme.tertiary, content = MaterialTheme.colorScheme.onTertiary)
        msg?.let { Text(it, fontFamily = FontFamily.Monospace, fontSize = 13.sp, color = MaterialTheme.colorScheme.tertiary) }
        if (pngs.isNotEmpty()) {
            Text("Edit an existing sprite", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pngs.forEach { f ->
                    BouncyButton(f.name, {
                        BitmapFactory.decodeFile(f.absolutePath)?.let { b ->
                            val n = if (b.width in listOf(8, 16, 32)) b.width else 32
                            val sc = Bitmap.createScaledBitmap(b, n, n, false)
                            val arr = IntArray(n * n); sc.getPixels(arr, 0, n, 0, 0, n, n)
                            g = n; pixels = arr; undo.clear(); name = f.nameWithoutExtension
                        }
                    }, big = false, container = MaterialTheme.colorScheme.secondaryContainer, content = MaterialTheme.colorScheme.onSecondaryContainer)
                }
            }
        }
        Spacer(Modifier.height(30.dp))
    }
}
