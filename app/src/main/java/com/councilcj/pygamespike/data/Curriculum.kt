package com.councilcj.pygamespike.data

import androidx.compose.ui.graphics.Color

data class Rank(val name: String, val minXp: Int, val color: Color, val emoji: String)

object Ranks {
    val all = listOf(
        Rank("Initiate", 0, Color(0xFF9AA0A6), "🌱"),
        Rank("Bronze", 100, Color(0xFFCD7F32), "🥉"),
        Rank("Silver", 300, Color(0xFFC0C7D1), "🥈"),
        Rank("Gold", 700, Color(0xFFFFC83D), "🥇"),
        Rank("Platinum", 1300, Color(0xFF5CE1E6), "💠"),
        Rank("Diamond", 2200, Color(0xFF7AB8FF), "💎"),
        Rank("Mythic", 3500, Color(0xFFFF4DFF), "🔮"),
    )

    fun of(xp: Int): Rank = all.last { xp >= it.minXp }
    fun next(xp: Int): Rank? = all.firstOrNull { it.minXp > xp }
    fun progress(xp: Int): Float {
        val cur = of(xp)
        val nxt = next(xp) ?: return 1f
        return (xp - cur.minXp).toFloat() / (nxt.minXp - cur.minXp)
    }
}

sealed interface Step
data class Info(val title: String, val body: String, val emoji: String = "✨") : Step
data class Flip(val front: String, val back: String) : Step
data class Quiz(val question: String, val options: List<String>, val answer: Int, val why: String) : Step
data class CodeStep(
    val prompt: String,
    val starter: String,
    val expect: String? = null,
    val hint: String = "Peek at the example above, then change one thing.",
    val inputs: List<String> = emptyList(),
    val game: Boolean = false,
) : Step

data class Lesson(
    val id: String,
    val title: String,
    val xp: Int,
    val steps: List<Step>,
    val project: Boolean = false,
    val seconds: Int = 90,
)

data class Level(val n: Int, val name: String, val blurb: String, val lessons: List<Lesson>)

object Curriculum {
    val levels: List<Level> = listOf(
        Level(1, "Spark", "Your first commands.", listOf(
            Lesson("L1-1", "Say hello", 20, listOf(
                Info("Computers obey", "Python is a language for talking to computers. You type a command and it happens right now.", "⚡"),
                Info("Meet print()", "print() shows text on the screen. Put your words inside quotes.", "💬"),
                Flip("print(\"Yo\")", "Shows: Yo"),
                Quiz("What does print(\"Hi\") show?", listOf("Hi", "\"Hi\"", "print"), 0,
                    "The quotes tell Python it's text. They don't get printed."),
                CodeStep("Make the computer say something. Change the words, then run it.", "print(\"Your words here\")"),
            ), seconds = 60),
            Lesson("L1-2", "Title screen", 40, listOf(
                Info("Mini-project", "All course long you'll build one game: GLITCH GARDEN. First up, a title screen.", "🌿"),
                CodeStep("Print the title GLITCH GARDEN on one line, then PRESS START on the next.",
                    "print(\"???\")\nprint(\"???\")", expect = "GLITCH GARDEN",
                    hint = "Replace each ??? with the words, keep the quotes."),
            ), project = true),
        )),
        Level(2, "Variables", "Boxes with names.", listOf(
            Lesson("L2-1", "Name your hero", 20, listOf(
                Info("Labelled boxes", "A variable is a box with a name on it. health = 3 puts 3 in a box called health.", "📦"),
                Quiz("After x = 5, what does print(x) show?", listOf("x", "5", "Nothing"), 1,
                    "print(x) shows what's inside the box, not its name."),
                CodeStep("Make a hero and its health, then print both. Change the values to anything you like.",
                    "hero = \"Ada\"\nhealth = 3\nprint(hero)\nprint(health)", expect = "3"),
            )),
            Lesson("L2-2", "Stat card", 40, listOf(
                Info("f-strings", "Put an f before the quotes and use {} to drop a variable into text.", "🧩"),
                CodeStep("Fix the line so it prints: Ada has 3 health",
                    "hero = \"Ada\"\nhealth = 3\nprint(f\"{hero} has ___ health\")", expect = "has 3 health",
                    hint = "Replace ___ with {health}"),
            ), project = true),
        )),
        Level(3, "Decisions", "Make the game choose.", listOf(
            Lesson("L3-1", "If this, then that", 20, listOf(
                Info("Asking questions", "if checks something. If it's true, the indented lines run. Otherwise else runs.", "🔀"),
                Quiz("Which one COMPARES two values?", listOf("=", "==", ":"), 1, "One = stores. Two == compares."),
                CodeStep("Change health so the hero survives.",
                    "health = 0\nif health > 0:\n    print(\"Still alive!\")\nelse:\n    print(\"Game over\")", expect = "Still alive"),
            )),
            Lesson("L3-2", "The door", 40, listOf(
                Info("Mini-project", "Your hero meets two doors. elif adds extra choices between if and else.", "🚪"),
                CodeStep("Make the hero meet the goblin.",
                    "choice = \"left\"\nif choice == \"left\":\n    print(\"A coin! +1\")\nelif choice == \"right\":\n    print(\"A goblin!\")\nelse:\n    print(\"You stand still.\")",
                    expect = "goblin"),
            ), project = true),
        )),
        Level(4, "Loops", "Repeat without typing twice.", listOf(
            Lesson("L4-1", "Spawn enemies", 25, listOf(
                Info("for loops", "for repeats lines. range(3) counts 0, 1, 2.", "🔁"),
                CodeStep("Spawn 5 enemies instead of 3. The last one should be Enemy 4.",
                    "for i in range(3):\n    print(\"Enemy\", i)", expect = "Enemy 4"),
            )),
            Lesson("L4-2", "Wave counter", 45, listOf(
                Info("while loops", "while repeats as long as something is true. Make sure something inside changes.", "🌊"),
                CodeStep("Make it run 5 waves.",
                    "wave = 1\nwhile wave <= 3:\n    print(f\"Wave {wave}!\")\n    wave += 1", expect = "Wave 5!"),
            ), project = true),
        )),
        Level(5, "Pixels!", "Your first real game window.", listOf(
            Lesson("L5-1", "Open a window", 40, listOf(
                Info("Meet pygame", "pygame draws pixels. A game loop redraws the screen again and again.", "🎮"),
                CodeStep("Run it! Then change the colour numbers (0 to 255) and run again. Press back to stop.",
                    PYGAME_WINDOW, game = true),
            ), seconds = 120),
            Lesson("L5-2", "The hero appears", 60, listOf(
                Info("Mini-project", "Time to see your hero. A hero can be a coloured rectangle for now.", "🧍"),
                CodeStep("Run it and see the green hero and the coin. Make the hero bigger.",
                    PYGAME_HERO, game = true),
            ), project = true, seconds = 120),
        )),
        Level(6, "Moves", "Make it react to your finger.", listOf(
            Lesson("L6-1", "Follow my finger", 50, listOf(
                Info("Input", "Touching the screen acts like a mouse. pygame.mouse.get_pos() tells you where.", "👆"),
                CodeStep("Run it and drag your finger. Change the speed number to make the hero faster.",
                    PYGAME_FOLLOW, game = true),
            ), seconds = 120),
        )),
    )

    val flat: List<Lesson> = levels.flatMap { it.lessons }
    fun lesson(id: String): Lesson? = flat.firstOrNull { it.id == id }
    fun levelOf(id: String): Level? = levels.firstOrNull { l -> l.lessons.any { it.id == id } }
    fun nextUp(done: Set<String>): Lesson? = flat.firstOrNull { it.id !in done }
    fun unlocked(done: Set<String>, id: String): Boolean {
        val i = flat.indexOfFirst { it.id == id }
        return i == 0 || (i > 0 && flat[i - 1].id in done) || id in done
    }
}

private const val PYGAME_WINDOW = """import pygame

pygame.init()
screen = pygame.display.set_mode((0, 0))
w, h = screen.get_size()
clock = pygame.time.Clock()

running = True
while running:
    for event in pygame.event.get():
        if event.type == pygame.QUIT:
            running = False
    screen.fill((20, 20, 40))
    pygame.draw.rect(screen, (255, 64, 160), (w // 4, h // 4, w // 2, h // 2))
    pygame.display.flip()
    clock.tick(60)

pygame.quit()
"""

private const val PYGAME_HERO = """import pygame

pygame.init()
screen = pygame.display.set_mode((0, 0))
w, h = screen.get_size()
clock = pygame.time.Clock()

hero = pygame.Rect(w // 2 - 30, h // 2 - 30, 60, 60)
coin = (w // 2 + 200, h // 2)

running = True
while running:
    for event in pygame.event.get():
        if event.type == pygame.QUIT:
            running = False
    screen.fill((16, 24, 32))
    pygame.draw.rect(screen, (60, 220, 120), hero)
    pygame.draw.circle(screen, (255, 200, 60), coin, 18)
    pygame.display.flip()
    clock.tick(60)

pygame.quit()
"""

private const val PYGAME_FOLLOW = """import pygame

pygame.init()
screen = pygame.display.set_mode((0, 0))
w, h = screen.get_size()
clock = pygame.time.Clock()

x, y = w / 2, h / 2
speed = 0.12

running = True
while running:
    for event in pygame.event.get():
        if event.type == pygame.QUIT:
            running = False
    mx, my = pygame.mouse.get_pos()
    x += (mx - x) * speed
    y += (my - y) * speed
    screen.fill((16, 24, 32))
    pygame.draw.circle(screen, (60, 220, 120), (int(x), int(y)), 30)
    pygame.display.flip()
    clock.tick(60)

pygame.quit()
"""
