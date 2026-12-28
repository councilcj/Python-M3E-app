package com.councilcj.pygamespike.data

import android.content.Context
import java.io.File

const val GAME_TEMPLATE = """import pygame

pygame.init()
screen = pygame.display.set_mode((0, 0))
w, h = screen.get_size()
clock = pygame.time.Clock()
font = pygame.font.Font(None, 56)

x, y = w / 2, h / 2

running = True
while running:
    for event in pygame.event.get():
        if event.type == pygame.QUIT:
            running = False
    mx, my = pygame.mouse.get_pos()
    x += (mx - x) * 0.12
    y += (my - y) * 0.12
    screen.fill((16, 24, 32))
    pygame.draw.circle(screen, (60, 220, 120), (int(x), int(y)), 30)
    label = font.render("My game", True, (255, 200, 60))
    screen.blit(label, (20, 20))
    pygame.display.flip()
    clock.tick(60)

pygame.quit()
"""

const val CONSOLE_TEMPLATE = """name = "world"
for i in range(3):
    print(f"Hello, {name}! ({i + 1})")
"""

/** User projects: filesDir/mygames/<name>/{main.py, other .py files, assets/}. */
class ProjectStore(ctx: Context) {
    val root = File(ctx.filesDir, "mygames").apply { mkdirs() }

    fun safe(name: String) = name.trim().replace(Regex("[^A-Za-z0-9 _-]"), "").take(40)
    fun list(): List<String> = root.listFiles()?.filter { it.isDirectory }?.map { it.name }?.sorted() ?: emptyList()
    fun dir(name: String) = File(root, name)

    /** Returns the created project's name, or null if the name is empty or taken. */
    fun create(name: String, game: Boolean): String? {
        val n = safe(name)
        if (n.isEmpty() || dir(n).exists()) return null
        File(dir(n), "assets").mkdirs()
        File(dir(n), "main.py").writeText(if (game) GAME_TEMPLATE else CONSOLE_TEMPLATE)
        return n
    }

    fun ensureDefault(): String {
        val l = list()
        return l.firstOrNull() ?: create("My First Game", true)!!
    }

    fun pyFiles(name: String): List<String> =
        dir(name).listFiles()?.filter { it.isFile && it.extension == "py" }?.map { it.name }
            ?.sortedWith(compareBy({ it != "main.py" }, { it })) ?: emptyList()

    fun read(name: String, file: String): String = File(dir(name), file).takeIf { it.exists() }?.readText() ?: ""
    fun write(name: String, file: String, text: String) { File(dir(name), file).writeText(text) }

    fun newFile(name: String, file: String): String? {
        var f = file.trim().replace(Regex("[^A-Za-z0-9_.-]"), "")
        if (f.isEmpty()) return null
        if (!f.endsWith(".py")) f += ".py"
        val t = File(dir(name), f)
        if (t.exists()) return null
        t.writeText("# $f\n")
        return f
    }

    fun assets(name: String): List<File> =
        File(dir(name), "assets").apply { mkdirs() }.listFiles()?.filter { it.isFile }?.sortedBy { it.name } ?: emptyList()

    fun delete(name: String) { dir(name).deleteRecursively() }

    /** All files of a project as relative path -> bytes (for the cloud compiler). */
    fun collect(name: String): Map<String, ByteArray> {
        val base = dir(name)
        return base.walkTopDown().filter { it.isFile && "__pycache__" !in it.path }
            .associate { it.relativeTo(base).path.replace(File.separatorChar, '/') to it.readBytes() }
    }
}
