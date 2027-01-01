from dsl import *
from content.part4 import BEEP

LEVELS = []

TUNE = '''import math
import struct
import wave

def make_tune(path):
    rate = 22050
    notes = [262, 330, 392, 523, 392, 330]
    frames = b""
    for freq in notes * 2:
        for i in range(rate // 6):
            fade = 1 - i / (rate / 6)
            v = int(7000 * fade * math.sin(2 * math.pi * freq * i / rate))
            frames += struct.pack("<h", v)
    with wave.open(path, "wb") as f:
        f.setnchannels(1)
        f.setsampwidth(2)
        f.setframerate(rate)
        f.writeframes(frames)
'''

CENTER_BTN = "def draw_button(rect, text, font, color=(60, 220, 120)):\n    pygame.draw.rect(screen, color, rect)\n    label = font.render(text, True, (0, 0, 0))\n    screen.blit(label, (rect.centerx - label.get_width() // 2, rect.centery - label.get_height() // 2))\n\n\ndef draw_center(text, font, y, color=(255, 255, 255)):\n    label = font.render(text, True, color)\n    screen.blit(label, (w // 2 - label.get_width() // 2, y))\n"

LEVELS.append(level(27, "Scenes and Menus", "Title screens, game over, pause.", [
    lesson("L27-1", "Game states", 90, [
        info("State machine", "A variable like state can be 'menu', 'play' or 'over'. Each state has its own update and draw code, and touches move you between them.", "🚦"),
        code("Tap PLAY, survive 5 seconds, then tap to go back to the menu.",
             game("font = pygame.font.Font(None, 96)\nsmall = pygame.font.Font(None, 48)\n" + CENTER_BTN + "\nstate = \"menu\"\ntimer = 0\nplay_btn = pygame.Rect(w // 2 - 150, h // 2, 300, 90)\nx, y = w / 2, h / 2",
                  "screen.fill((16, 24, 32))\nif state == \"menu\":\n    draw_center(\"GLITCH DASH\", font, h // 4, (255, 200, 60))\n    draw_button(play_btn, \"PLAY\", small)\nelif state == \"play\":\n    mx, my = pygame.mouse.get_pos()\n    x += (mx - x) * 0.15\n    y += (my - y) * 0.15\n    timer += 1\n    if timer > 300:\n        state = \"over\"\n    pygame.draw.circle(screen, (60, 220, 120), (int(x), int(y)), 30)\n    draw_center(\"Time \" + str(timer // 60), small, 20)\nelse:\n    draw_center(\"GAME OVER\", font, h // 3, (255, 80, 120))\n    draw_center(\"Tap to return\", small, h // 2)",
                  events="if event.type == pygame.MOUSEBUTTONDOWN:\n    if state == \"menu\" and play_btn.collidepoint(event.pos):\n        state = \"play\"\n        timer = 0\n    elif state == \"over\":\n        state = \"menu\""), game=True),
    ], drills=[
        P('state = "menu"\nclicked = True\nif state == "menu" and clicked:\n    state = "play"\nprint(state)', ["menu", "clicked"]),
        quiz("What is a game state?", ["Which screen or mode the game is in", "The player's score", "The screen size"], 0, "Menu, play and game over are states."),
        order("Switch from menu to play.", ['if event.type == pygame.MOUSEBUTTONDOWN:', '    if state == "menu" and play_btn.collidepoint(event.pos):', '        state = "play"']),
        recall("Type the check that a tap landed inside the play button.", 'if play_btn.collidepoint(event.pos):\n    state = "play"'),
    ], project=True, seconds=200),
    lesson("L27-2", "Scene classes", 110, [
        info("One class per screen", "Give each screen its own class with handle, update and draw. Switching screens is then just current = PlayScene().", "🎭"),
        code("Tap to move Menu, Play and Game Over. Add your own scene by copying one.",
             game("font = pygame.font.Font(None, 96)\nsmall = pygame.font.Font(None, 48)\n" + CENTER_BTN + "\n\nclass Menu:\n    def handle(self, event):\n        global current\n        if event.type == pygame.MOUSEBUTTONDOWN:\n            current = Play()\n\n    def update(self):\n        pass\n\n    def draw(self):\n        screen.fill((16, 24, 32))\n        draw_center(\"TAP TO START\", font, h // 3, (255, 200, 60))\n\n\nclass Play:\n    def __init__(self):\n        self.x = w / 2\n        self.y = h / 2\n        self.frames = 0\n\n    def handle(self, event):\n        pass\n\n    def update(self):\n        mx, my = pygame.mouse.get_pos()\n        self.x += (mx - self.x) * 0.15\n        self.y += (my - self.y) * 0.15\n        self.frames += 1\n        if self.frames > 240:\n            global current\n            current = Over()\n\n    def draw(self):\n        screen.fill((16, 24, 32))\n        pygame.draw.circle(screen, (60, 220, 120), (int(self.x), int(self.y)), 30)\n        draw_center(\"Survive!\", small, 20)\n\n\nclass Over:\n    def handle(self, event):\n        global current\n        if event.type == pygame.MOUSEBUTTONDOWN:\n            current = Menu()\n\n    def update(self):\n        pass\n\n    def draw(self):\n        screen.fill((60, 10, 20))\n        draw_center(\"GAME OVER\", font, h // 3, (255, 255, 255))\n\n\ncurrent = Menu()",
                  "current.update()\ncurrent.draw()",
                  events="current.handle(event)"), game=True),
    ], drills=[
        quiz("Why use one class per scene?", ["Each screen keeps its own code and data", "pygame requires it", "It makes the game smaller"], 0, "Adding a screen never breaks the others."),
        recall("Type the line that switches to the game scene.", 'current = Play()'),
        fill("Each scene needs to draw itself.", 'class Menu:\n    def ___(self):\n        pass', ["draw"], ["paint", "render"]),
    ], project=True, seconds=220),
    lesson("L27-3", "Pause and settings", 110, [
        info("Remember choices", "A pause button freezes update() but keeps drawing. Save settings like sound on/off to a JSON file so they stick.", "⚙️"),
        code("Collect coins. Tap the pause square (top right) to pause, and the speaker square to mute. Your sound setting is saved.",
             game("import json\nimport os\nimport random\n\nSETTINGS = \"settings.json\"\nsettings = {\"sound\": True}\nif os.path.exists(SETTINGS):\n    with open(SETTINGS) as f:\n        settings = json.load(f)\n\nfont = pygame.font.Font(None, 48)\npause_btn = pygame.Rect(w - 90, 20, 70, 70)\nsound_btn = pygame.Rect(w - 180, 20, 70, 70)\npaused = False\nx, y = w / 2, h / 2\nhero = pygame.Rect(0, 0, 60, 60)\ncoin = pygame.Rect(w // 2 + 200, h // 2, 30, 30)\nscore = 0",
                  "if not paused:\n    mx, my = pygame.mouse.get_pos()\n    x += (mx - x) * 0.15\n    y += (my - y) * 0.15\n    hero.center = (int(x), int(y))\n    if hero.colliderect(coin):\n        score += 1\n        coin.center = (random.randint(60, w - 60), random.randint(120, h - 60))\nscreen.fill((16, 24, 32))\npygame.draw.rect(screen, (60, 220, 120), hero)\npygame.draw.circle(screen, (255, 200, 60), coin.center, 15)\npygame.draw.rect(screen, (90, 110, 150), pause_btn)\npygame.draw.rect(screen, (60, 220, 120) if settings[\"sound\"] else (120, 60, 60), sound_btn)\nscreen.blit(font.render(\"Score \" + str(score) + (\"  PAUSED\" if paused else \"\"), True, (255, 255, 255)), (20, 20))",
                  events="if event.type == pygame.MOUSEBUTTONDOWN:\n    if pause_btn.collidepoint(event.pos):\n        paused = not paused\n    elif sound_btn.collidepoint(event.pos):\n        settings[\"sound\"] = not settings[\"sound\"]\n        with open(SETTINGS, \"w\") as f:\n            json.dump(settings, f)"), game=True),
    ], drills=[
        P('paused = False\npaused = not paused\nprint(paused)', ["False", "None"]),
        quiz("When paused, what should still run?", ["Drawing", "Enemy movement", "The score timer"], 0, "You keep drawing so the screen doesn't go blank."),
        recall("Type the line that toggles pause.", 'paused = not paused'),
    ], project=True, seconds=220),
], boss_xp=150))

LEVELS.append(level(28, "Music and Mix", "Background tunes and sound effects that don't fight.", [
    lesson("L28-1", "Background music", 90, [
        info("mixer.music", "pygame.mixer.music streams one long track. load it, play(-1) to loop forever, and set_volume(0.0 to 1.0) to make it quieter than your effects.", "🎵"),
        code("A tune is generated and looped. Tap the square to pause and resume it.",
             game(TUNE + "\nmake_tune(\"tune.wav\")\npygame.mixer.init()\npygame.mixer.music.load(\"tune.wav\")\npygame.mixer.music.set_volume(0.5)\npygame.mixer.music.play(-1)\nfont = pygame.font.Font(None, 56)\nbtn = pygame.Rect(w // 2 - 80, h // 2 - 80, 160, 160)\nplaying = True",
                  "screen.fill((16, 24, 32))\npygame.draw.rect(screen, (60, 220, 120) if playing else (120, 60, 60), btn)\nlabel = font.render(\"Music \" + (\"on\" if playing else \"off\"), True, (255, 255, 255))\nscreen.blit(label, (w // 2 - label.get_width() // 2, h // 2 + 120))",
                  events="if event.type == pygame.MOUSEBUTTONDOWN and btn.collidepoint(event.pos):\n    playing = not playing\n    if playing:\n        pygame.mixer.music.unpause()\n    else:\n        pygame.mixer.music.pause()"), game=True),
    ], drills=[
        fill("Loop the music forever.", 'pygame.mixer.music.play(___)', ["-1"], ["0", "1"]),
        quiz("Why set the music volume lower than the effects?", ["So beeps and pops stay clear", "To save battery", "pygame requires it"], 0, "Music sits behind the sound effects."),
        recall("Type the line that pauses the music.", 'pygame.mixer.music.pause()'),
    ], project=True, seconds=200),
    lesson("L28-2", "A sound manager", 110, [
        info("One place for sounds", "Put every effect in a dictionary and play them by name. Set each Sound's volume once, and allow many channels so sounds can overlap.", "🔊"),
        code("Collect coins (high beep). Touch the red block (low buzz). Change the pitches.",
             game(BEEP + "\nimport random\n\npygame.mixer.init()\npygame.mixer.set_num_channels(16)\nmake_beep(\"coin.wav\", 880, 90)\nmake_beep(\"hit.wav\", 160, 220)\nsounds = {\"coin\": pygame.mixer.Sound(\"coin.wav\"), \"hit\": pygame.mixer.Sound(\"hit.wav\")}\nsounds[\"coin\"].set_volume(0.6)\nsounds[\"hit\"].set_volume(0.9)\n\n\ndef play(name):\n    sounds[name].play()\n\n\nx, y = w / 2, h / 2\nhero = pygame.Rect(0, 0, 60, 60)\ncoin = pygame.Rect(w // 2 + 200, h // 2, 30, 30)\nbad = pygame.Rect(120, 160, 70, 70)\nhit_timer = 0",
                  "mx, my = pygame.mouse.get_pos()\nx += (mx - x) * 0.15\ny += (my - y) * 0.15\nhero.center = (int(x), int(y))\nif hero.colliderect(coin):\n    play(\"coin\")\n    coin.center = (random.randint(60, w - 60), random.randint(60, h - 60))\nif hero.colliderect(bad) and hit_timer == 0:\n    play(\"hit\")\n    hit_timer = 30\nif hit_timer > 0:\n    hit_timer -= 1\nscreen.fill((16, 24, 32))\npygame.draw.rect(screen, (60, 220, 120), hero)\npygame.draw.circle(screen, (255, 200, 60), coin.center, 15)\npygame.draw.rect(screen, (255, 80, 80), bad)"), game=True),
    ], drills=[
        P('sounds = {"coin": "beep", "hit": "buzz"}\nprint(sounds["hit"])', ["coin", "hit"]),
        quiz("Why keep sounds in a dictionary?", ["You can play any by name with one function", "It makes them louder", "It's the only way pygame works"], 0, "play(\"coin\") reads better and is easy to change."),
        recall("Type the line that lets 16 sounds play at once.", 'pygame.mixer.set_num_channels(16)'),
    ], project=True, seconds=220),
]))

LEVELS.append(level(29, "Architecture and Debugging", "Keep big games readable, and find bugs fast.", [
    lesson("L29-1", "The Game class", 110, [
        info("Structure", "Put the whole game in a class with handle_events, update and draw methods, and a run loop. It's the shape almost every pygame project uses.", "🏛️"),
        code("Run it. Then add a new thing to update() and draw() without touching run().",
             "import pygame\n\n\nclass Game:\n    def __init__(self):\n        pygame.init()\n        self.screen = pygame.display.set_mode((0, 0))\n        self.w, self.h = self.screen.get_size()\n        self.clock = pygame.time.Clock()\n        self.font = pygame.font.Font(None, 48)\n        self.running = True\n        self.x, self.y = self.w / 2, self.h / 2\n        self.frames = 0\n\n    def handle_events(self):\n        for event in pygame.event.get():\n            if event.type == pygame.QUIT:\n                self.running = False\n\n    def update(self):\n        mx, my = pygame.mouse.get_pos()\n        self.x += (mx - self.x) * 0.15\n        self.y += (my - self.y) * 0.15\n        self.frames += 1\n\n    def draw(self):\n        self.screen.fill((16, 24, 32))\n        pygame.draw.circle(self.screen, (60, 220, 120), (int(self.x), int(self.y)), 30)\n        label = self.font.render(\"Frames: \" + str(self.frames), True, (255, 255, 255))\n        self.screen.blit(label, (20, 20))\n        pygame.display.flip()\n\n    def run(self):\n        while self.running:\n            self.handle_events()\n            self.update()\n            self.draw()\n            self.clock.tick(60)\n        pygame.quit()\n\n\nGame().run()\n", game=True),
    ], drills=[
        order("The run loop.", ['def run(self):', '    while self.running:', '        self.handle_events()', '        self.update()', '        self.draw()']),
        quiz("Why split the loop into handle_events, update and draw?", ["Each job stays small and easy to change", "pygame needs three methods", "It makes the game faster"], 0, "Small, single-purpose methods are easier to debug."),
        recall("Type the line that starts the game.", 'Game().run()'),
    ], project=True, seconds=200),
    lesson("L29-2", "Reading a traceback", 70, [
        info("Errors are clues", "Read a traceback from the bottom. The last line names the error, and the line above it shows where it happened.", "🔎"),
        code("The second call crashes with ZeroDivisionError. Make average return 0 for an empty list.",
             'def average(numbers):\n    total = 0\n    for n in numbers:\n        total += n\n    return total / len(numbers)\n\nprint(average([2, 4, 6]))\nprint(average([]))',
             solution='def average(numbers):\n    if not numbers:\n        return 0\n    total = 0\n    for n in numbers:\n        total += n\n    return total / len(numbers)\n\nprint(average([2, 4, 6]))\nprint(average([]))', exact="4.0\n0", hint="Check for an empty list first and return 0."),
    ], drills=[
        quiz("Where do you start reading a traceback?", ["At the bottom, the last line", "At the top", "In the middle"], 0, "The last line says what went wrong."),
        bug("Tap the line that crashes.", ['scores = [10, 20]', 'print(scores[2])'], 1, "IndexError: the list only has positions 0 and 1.", err=True),
        bug("Tap the line with the typo.", ['hero_hp = 10', 'print(hero_hpp)'], 1, "NameError: hero_hpp was never defined.", err=True),
        P('print(bool([]), bool([0]))', ["True True", "False False"]),
    ]),
    lesson("L29-3", "assert, print and a debug overlay", 100, [
        info("Catch bad states early", "assert condition, message stops the program with a clear message if something impossible happens. Printing values and drawing hitboxes are your other best debugging tools.", "🧪"),
        code("Add an assert inside damage so a negative amount raises an error.",
             'def damage(hp, amount):\n    return hp - amount\n\ntry:\n    print(damage(10, -5))\nexcept AssertionError:\n    print("negative damage!")',
             solution='def damage(hp, amount):\n    assert amount >= 0, "negative damage"\n    return hp - amount\n\ntry:\n    print(damage(10, -5))\nexcept AssertionError:\n    print("negative damage!")', exact="negative damage!"),
        code("Tap the top-left square to show hitboxes and the FPS counter.",
             game("font = pygame.font.Font(None, 40)\ndebug = False\ndebug_btn = pygame.Rect(10, 10, 60, 60)\nx, y = w / 2, h / 2\nhero = pygame.Rect(0, 0, 60, 60)\nwall = pygame.Rect(w // 2 - 40, h // 2 - 120, 80, 240)",
                  "mx, my = pygame.mouse.get_pos()\nx += (mx - x) * 0.15\ny += (my - y) * 0.15\nhero.center = (int(x), int(y))\nscreen.fill((16, 24, 32))\npygame.draw.rect(screen, (90, 90, 140), wall)\npygame.draw.circle(screen, (60, 220, 120), hero.center, 30)\npygame.draw.rect(screen, (70, 70, 90), debug_btn)\nif debug:\n    pygame.draw.rect(screen, (255, 0, 255), hero, 2)\n    pygame.draw.rect(screen, (255, 0, 255), wall, 2)\n    info_text = \"FPS \" + str(int(clock.get_fps())) + \"  hero \" + str(hero.center) + \"  touching wall: \" + str(hero.colliderect(wall))\n    screen.blit(font.render(info_text, True, (255, 255, 0)), (90, 24))",
                  events="if event.type == pygame.MOUSEBUTTONDOWN and debug_btn.collidepoint(event.pos):\n    debug = not debug"), game=True),
    ], drills=[
        P('try:\n    assert 1 + 1 == 3, "math is broken"\nexcept AssertionError as e:\n    print(e)', ["AssertionError", "None"]),
        quiz("What is a debug overlay?", ["Extra drawing that shows hitboxes and numbers while you test", "A kind of error", "A sound effect"], 0, "Seeing the invisible makes bugs obvious."),
    ], project=True, seconds=220),
], boss_xp=140))

LEVELS.append(level(30, "Ship It", "Balance it, polish it, and get it to players.", [
    lesson("L30-1", "Difficulty that grows", 110, [
        info("The curve", "A good game gets harder as you get better. Tie speed and spawn rate to the score so every minute feels a little tougher.", "📈"),
        code("Dodge the falling blocks. They fall faster and appear more often as your time grows.",
             game("import random\n\nfont = pygame.font.Font(None, 56)\nhero = pygame.Rect(0, h - 120, 80, 60)\nblocks = []\nlast_spawn = 0\nframes = 0\nstate = \"play\"",
                  "screen.fill((16, 24, 32))\nif state == \"play\":\n    frames += 1\n    level = 1 + frames // 600\n    fall_speed = 4 + level * 1.5\n    spawn_ms = max(250, 900 - level * 120)\n    mx, my = pygame.mouse.get_pos()\n    hero.centerx = max(40, min(mx, w - 40))\n    now = pygame.time.get_ticks()\n    if now - last_spawn > spawn_ms:\n        last_spawn = now\n        blocks.append(pygame.Rect(random.randint(0, w - 60), -60, 60, 60))\n    for b in blocks:\n        b.y += int(fall_speed)\n        if b.colliderect(hero):\n            state = \"over\"\n    blocks = [b for b in blocks if b.top < h]\n    for b in blocks:\n        pygame.draw.rect(screen, (255, 80, 120), b)\n    pygame.draw.rect(screen, (60, 220, 120), hero)\n    screen.blit(font.render(\"Level \" + str(level) + \"   Time \" + str(frames // 60), True, (255, 255, 255)), (20, 20))\nelse:\n    label = font.render(\"GAME OVER - tap to retry\", True, (255, 255, 255))\n    screen.blit(label, (w // 2 - label.get_width() // 2, h // 2))",
                  events="if event.type == pygame.MOUSEBUTTONDOWN and state == \"over\":\n    state = \"play\"\n    blocks = []\n    frames = 0"), game=True),
    ], drills=[
        P('frames = 1250\nlevel = 1 + frames // 600\nprint(level)', ["1", "2"]),
        P('level = 4\nprint(max(250, 900 - level * 120))', ["250", "900"]),
        quiz("Why use max(250, ...) for the spawn time?", ["So it never gets unfairly fast", "To make it slower", "To save memory"], 0, "A floor stops the difficulty from running away."),
    ], project=True, seconds=220),
    lesson("L30-2", "Build it for everyone", 70, [
        info("Open the Compiler", "In the Workshop tab, open Compiler. Pick Windows, macOS, Linux and Android, choose PyInstaller (fast) or Nuitka (a real compiler), and tap Build.", "📦"),
        info("How it works", "Your phone can't build for other systems, so it sends your project to a GitHub repo you own. GitHub's computers build each version and send the files back.", "☁️"),
        flip("Single file vs Folder", "Single file is one download that unpacks itself (slower to start). Folder starts faster but has many files."),
        quiz("Which files go into your build?", ["Your whole project folder, including assets/", "Only main.py", "Only the images"], 0, "The build gets everything in your project. Keep assets in the assets/ folder."),
        info("Before you build", "Use relative paths like 'assets/hero.png', never a full path from your phone. Support both touch and keyboard so the desktop versions are playable.", "✅"),
    ], drills=[
        quiz("Why use 'assets/hero.png' instead of a full path?", ["It works on every computer and phone", "It's shorter", "pygame needs it"], 0, "Full paths only exist on your own device."),
        quiz("Why support keyboard and touch?", ["Windows, Mac and Linux players have keyboards, phones have touch", "It makes the game faster", "It's required to build"], 0, "Each platform has different controls."),
        quiz("Which target needs Apple's Xcode and a paid account?", ["iOS", "Windows", "Android"], 0, "That's why the Compiler doesn't offer iOS."),
    ], seconds=150),
    lesson("L30-3", "Release checklist", 70, [
        info("Test like a stranger", "Ask a friend to play without help. Every place they get stuck is a bug in your game, not in your friend.", "🧑‍🤝‍🧑"),
        flip("Crash-proof", "Missing save file? Catch the error and start fresh. Never assume a file exists."),
        flip("Readable", "Constants at the top, small functions, and names that say what they do."),
        quiz("Your game works on your phone. What should you still test?", ["A different screen size and a fresh install", "Nothing, it works", "Only the menu"], 0, "Other players have other screens and no save file."),
        info("Celebrate", "Finishing a game is the hard part. Share it, collect feedback, and make the next one better.", "🎉"),
    ], drills=[
        quiz("What does a first-run test catch?", ["Crashes caused by missing save files", "Slow frame rates", "Typos in comments"], 0, "On a new install there is no save file yet."),
        quiz("What should constants at the top of your file hold?", ["Speeds, sizes and settings you might tweak", "Every variable", "Only strings"], 0, "One place to tune your game."),
    ], seconds=120),
], boss_xp=150))

# ───────────────── Final project: five guided milestones ─────────────────
FONTS = "font = pygame.font.Font(None, 48)\nbig = pygame.font.Font(None, 110)\n"
ENEMY = "class Enemy:\n    def __init__(self, x, y, dx, dy):\n        self.rect = pygame.Rect(x, y, 50, 50)\n        self.dx = dx\n        self.dy = dy\n\n    def update(self):\n        self.rect.x += self.dx\n        self.rect.y += self.dy\n        if self.rect.left < 0 or self.rect.right > w:\n            self.dx = -self.dx\n        if self.rect.top < 0 or self.rect.bottom > h:\n            self.dy = -self.dy\n\n"
SAVEIO = "import json\nimport os\n\nSAVE = \"save.json\"\n\n\ndef load_best():\n    try:\n        with open(SAVE) as f:\n            return json.load(f).get(\"best\", 0)\n    except (FileNotFoundError, ValueError):\n        return 0\n\n\ndef save_best(value):\n    with open(SAVE, \"w\") as f:\n        json.dump({\"best\": value}, f)\n\n"

M1_SETUP = "import random\n\n# ---- settings to tweak ----\nHERO_FOLLOW = 0.15\nCOIN_SIZE = 30\n\n" + FONTS + "x, y = w / 2, h / 2\nhero = pygame.Rect(0, 0, 60, 60)\ncoin = pygame.Rect(0, 0, COIN_SIZE, COIN_SIZE)\ncoin.center = (w // 2 + 200, h // 2)\nscore = 0"
M1_BODY = "mx, my = pygame.mouse.get_pos()\nx += (mx - x) * HERO_FOLLOW\ny += (my - y) * HERO_FOLLOW\nhero.center = (int(x), int(y))\nif hero.colliderect(coin):\n    score += 1\n    coin.center = (random.randint(60, w - 60), random.randint(120, h - 60))\nscreen.fill((16, 24, 32))\npygame.draw.rect(screen, (60, 220, 120), hero)\npygame.draw.circle(screen, (255, 200, 60), coin.center, COIN_SIZE // 2)\nscreen.blit(font.render(\"Score \" + str(score), True, (255, 255, 255)), (20, 20))"

M2_SETUP = "import random\n\nHERO_FOLLOW = 0.15\nCOIN_SIZE = 30\nSTART_LIVES = 3\n\n" + FONTS + ENEMY + "x, y = w / 2, h / 2\nhero = pygame.Rect(0, 0, 60, 60)\ncoin = pygame.Rect(0, 0, COIN_SIZE, COIN_SIZE)\ncoin.center = (w // 2 + 200, h // 2)\nscore = 0\nlives = START_LIVES\nhit_timer = 0\nenemies = [Enemy(80, 120, 5, 4), Enemy(w - 200, 200, -6, 3)]"
M2_BODY = "mx, my = pygame.mouse.get_pos()\nx += (mx - x) * HERO_FOLLOW\ny += (my - y) * HERO_FOLLOW\nhero.center = (int(x), int(y))\nfor enemy in enemies:\n    enemy.update()\n    if enemy.rect.colliderect(hero) and hit_timer == 0:\n        lives -= 1\n        hit_timer = 60\nif hit_timer > 0:\n    hit_timer -= 1\nif hero.colliderect(coin):\n    score += 1\n    coin.center = (random.randint(60, w - 60), random.randint(120, h - 60))\n    if score % 5 == 0:\n        enemies.append(Enemy(random.randint(0, w - 50), 0, random.choice([-5, 5]), 4))\nif lives <= 0:\n    lives = START_LIVES\n    score = 0\n    enemies = enemies[:2]\nscreen.fill((16, 24, 32))\npygame.draw.rect(screen, (60, 220, 120), hero)\npygame.draw.circle(screen, (255, 200, 60), coin.center, COIN_SIZE // 2)\nfor enemy in enemies:\n    pygame.draw.rect(screen, (255, 80, 120), enemy.rect)\nscreen.blit(font.render(\"Score \" + str(score) + \"   Lives \" + str(lives), True, (255, 255, 255)), (20, 20))"

M3_SETUP = "import random\n\nHERO_FOLLOW = 0.15\nCOIN_SIZE = 30\nSTART_LIVES = 3\n\n" + SAVEIO + FONTS + ENEMY + "x, y = w / 2, h / 2\nhero = pygame.Rect(0, 0, 60, 60)\ncoin = pygame.Rect(0, 0, COIN_SIZE, COIN_SIZE)\ncoin.center = (w // 2 + 200, h // 2)\nscore = 0\nlives = START_LIVES\nhit_timer = 0\nenemies = []\nbest = load_best()\nstate = \"menu\"\nplay_btn = pygame.Rect(w // 2 - 150, h // 2, 300, 90)\n\n\ndef new_game():\n    global score, lives, hit_timer, enemies, x, y\n    score = 0\n    lives = START_LIVES\n    hit_timer = 0\n    x, y = w / 2, h / 2\n    enemies = [Enemy(80, 120, 5, 4), Enemy(w - 200, 200, -6, 3)]\n\n\ndef center_text(text, f, yy, color=(255, 255, 255)):\n    label = f.render(text, True, color)\n    screen.blit(label, (w // 2 - label.get_width() // 2, yy))"
M3_BODY = "screen.fill((16, 24, 32))\nif state == \"menu\":\n    center_text(\"GLITCH GARDEN\", big, h // 5, (255, 200, 60))\n    center_text(\"Best: \" + str(best), font, h // 3)\n    pygame.draw.rect(screen, (60, 220, 120), play_btn)\n    center_text(\"PLAY\", font, play_btn.y + 28, (0, 0, 0))\nelif state == \"play\":\n    mx, my = pygame.mouse.get_pos()\n    x += (mx - x) * HERO_FOLLOW\n    y += (my - y) * HERO_FOLLOW\n    hero.center = (int(x), int(y))\n    for enemy in enemies:\n        enemy.update()\n        if enemy.rect.colliderect(hero) and hit_timer == 0:\n            lives -= 1\n            hit_timer = 60\n    if hit_timer > 0:\n        hit_timer -= 1\n    if hero.colliderect(coin):\n        score += 1\n        coin.center = (random.randint(60, w - 60), random.randint(120, h - 60))\n        if score % 5 == 0:\n            enemies.append(Enemy(random.randint(0, w - 50), 0, random.choice([-5, 5]), 4))\n    if lives <= 0:\n        if score > best:\n            best = score\n            save_best(best)\n        state = \"over\"\n    pygame.draw.rect(screen, (60, 220, 120), hero)\n    pygame.draw.circle(screen, (255, 200, 60), coin.center, COIN_SIZE // 2)\n    for enemy in enemies:\n        pygame.draw.rect(screen, (255, 80, 120), enemy.rect)\n    screen.blit(font.render(\"Score \" + str(score) + \"   Lives \" + str(lives) + \"   Best \" + str(best), True, (255, 255, 255)), (20, 20))\nelse:\n    center_text(\"GAME OVER\", big, h // 4, (255, 80, 120))\n    center_text(\"Score \" + str(score) + \"   Best \" + str(best), font, h // 2)\n    center_text(\"Tap to go back\", font, h // 2 + 80)"
M3_EVENTS = "if event.type == pygame.MOUSEBUTTONDOWN:\n    if state == \"menu\" and play_btn.collidepoint(event.pos):\n        new_game()\n        state = \"play\"\n    elif state == \"over\":\n        state = \"menu\""

M4_SETUP = M3_SETUP.replace("import random\n\n", "import random\n\n" + BEEP + "\n" + TUNE + "\n", 1) + "\n\n\ndef make_sprite(body, eye):\n    s = pygame.Surface((32, 32), pygame.SRCALPHA)\n    pygame.draw.circle(s, body, (16, 16), 14)\n    pygame.draw.circle(s, eye, (21, 12), 4)\n    return pygame.transform.scale(s, (64, 64))\n\n\nhero_img = make_sprite((60, 220, 120), (255, 255, 255))\nenemy_img = pygame.transform.scale(make_sprite((255, 80, 120), (0, 0, 0)), (54, 54))\ncoin_img = pygame.transform.scale(make_sprite((255, 200, 60), (255, 240, 160)), (COIN_SIZE + 8, COIN_SIZE + 8))\n\npygame.mixer.init()\nmake_beep(\"coin.wav\", 880, 90)\nmake_beep(\"hit.wav\", 160, 220)\nmake_tune(\"tune.wav\")\ncoin_snd = pygame.mixer.Sound(\"coin.wav\")\nhit_snd = pygame.mixer.Sound(\"hit.wav\")\npygame.mixer.music.load(\"tune.wav\")\npygame.mixer.music.set_volume(0.4)\npygame.mixer.music.play(-1)"
M4_BODY = M3_BODY.replace("            lives -= 1\n            hit_timer = 60\n","            lives -= 1\n            hit_timer = 60\n            hit_snd.play()\n").replace("        score += 1\n        coin.center","        score += 1\n        coin_snd.play()\n        coin.center").replace("    pygame.draw.rect(screen, (60, 220, 120), hero)\n    pygame.draw.circle(screen, (255, 200, 60), coin.center, COIN_SIZE // 2)\n    for enemy in enemies:\n        pygame.draw.rect(screen, (255, 80, 120), enemy.rect)\n","    screen.blit(hero_img, (hero.centerx - 32, hero.centery - 32))\n    screen.blit(coin_img, (coin.centerx - coin_img.get_width() // 2, coin.centery - coin_img.get_height() // 2))\n    for enemy in enemies:\n        screen.blit(enemy_img, (enemy.rect.x - 2, enemy.rect.y - 2))\n")

M5_SETUP = M4_SETUP + "\n\nparticles = []\nshake = 0\npaused = False\npause_btn = pygame.Rect(w - 90, 20, 70, 70)"
M5_BODY = M4_BODY.replace("screen.fill((16, 24, 32))\nif state == \"menu\":","ox = random.randint(-shake, shake) if shake else 0\noy = random.randint(-shake, shake) if shake else 0\nif shake:\n    shake -= 1\nscreen.fill((16, 24, 32))\nif state == \"menu\":",1)
M5_BODY = M5_BODY.replace("elif state == \"play\":\n    mx, my = pygame.mouse.get_pos()","elif state == \"play\" and paused:\n    center_text(\"PAUSED - tap the square to resume\", font, h // 2)\n    pygame.draw.rect(screen, (90, 110, 150), pause_btn)\nelif state == \"play\":\n    mx, my = pygame.mouse.get_pos()",1)
M5_BODY = M5_BODY.replace("            hit_snd.play()\n","            hit_snd.play()\n            shake = 14\n").replace("        coin_snd.play()\n","        coin_snd.play()\n        for i in range(12):\n            particles.append([coin.centerx, coin.centery, random.uniform(-6, 6), random.uniform(-6, 6), 25])\n")
M5_BODY = M5_BODY.replace("    screen.blit(hero_img, (hero.centerx - 32, hero.centery - 32))","    for p in particles:\n        p[0] += p[2]\n        p[1] += p[3]\n        p[4] -= 1\n    particles = [p for p in particles if p[4] > 0]\n    for p in particles:\n        pygame.draw.circle(screen, (255, 230, 120), (int(p[0]) + ox, int(p[1]) + oy), 2 + p[4] // 8)\n    pygame.draw.rect(screen, (90, 110, 150), pause_btn)\n    screen.blit(hero_img, (hero.centerx - 32 + ox, hero.centery - 32 + oy))",1)
M5_EVENTS = "if event.type == pygame.MOUSEBUTTONDOWN:\n    if state == \"menu\" and play_btn.collidepoint(event.pos):\n        new_game()\n        state = \"play\"\n    elif state == \"play\" and pause_btn.collidepoint(event.pos):\n        paused = not paused\n    elif state == \"over\":\n        state = \"menu\""

LEVELS.append(level(31, "Your Game", "Part 2 finale: build a complete game, one milestone at a time.", [
    lesson("L31-1", "Design your game", 100, [
        info("Before you code", "Decide three things: what the player does, what threatens them, and what makes them want one more try. Write them down, then build the smallest version first.", "📝"),
        code("Fill in your design as a dictionary, and print it.", 'design = {"verb": "", "threat": "", "hook": "", "title": ""}\nprint(design)',
             solution='design = {"verb": "collect gems", "threat": "lava", "hook": "beat my best score", "title": "Gem Rush"}\nprint(design)', forbid="''", hint="Put words between each pair of empty quotes."),
        quiz("What should you build first?", ["The smallest version that is fun to play", "Every feature at once", "The menu and the settings"], 0, "A tiny playable core beats a big unfinished plan."),
    ], drills=[
        P('design = {"verb": "dodge", "threat": "bugs"}\nprint(design["verb"], design["threat"])', ["verb threat", "dodge"]),
        quiz("Which is a strong 'hook'?", ["Beat your own best score", "Lots of menus", "A long tutorial"], 0, "A reason to replay keeps players coming back."),
    ], project=True, seconds=150),
    lesson("L31-2", "Milestone 1: the core loop", 150, [
        info("Make it yours", "This is a working core: move, collect, score. Change at least three things. Try colours, speeds, sizes, or a new rule.", "🔨"),
        code("Run it, then change three things to make it your game.", game(M1_SETUP, M1_BODY), game=True),
    ], drills=[
        recall("Type the line that keeps the hero following your finger smoothly.", 'x += (mx - x) * HERO_FOLLOW'),
        quiz("Why keep settings like HERO_FOLLOW at the top?", ["You can tune the game in one place", "It runs faster", "pygame needs it"], 0, "Constants are your game's control panel."),
    ], project=True, seconds=240),
    lesson("L31-3", "Milestone 2: enemies and lives", 170, [
        info("Add risk", "Enemies bounce around and cost a life on contact. A short cooldown stops one touch from hurting many times. Every 5 coins, another enemy appears.", "👾"),
        code("Run it. Change START_LIVES, the enemy speeds, or how often enemies appear.", game(M2_SETUP, M2_BODY), game=True),
    ], drills=[
        quiz("Why a hit cooldown?", ["So one touch costs only one life", "To slow the game down", "To count coins"], 0, "Without it, every frame of contact would cost a life."),
        recall("Type the line that adds an enemy every 5 coins.", 'if score % 5 == 0:\n    enemies.append(Enemy(random.randint(0, w - 50), 0, 5, 4))'),
    ], project=True, seconds=260),
    lesson("L31-4", "Milestone 3: menu, game over and saving", 200, [
        info("A real game flow", "Now there's a title screen, a game over screen, and a best score saved to save.json. The state variable decides which screen runs.", "🏁"),
        code("Play a round, lose, and check your best score survives a restart. Change the title text.", game(M3_SETUP, M3_BODY, M3_EVENTS), game=True),
    ], drills=[
        quiz("What happens if save.json doesn't exist yet?", ["load_best() catches the error and returns 0", "The game crashes", "The score is lost forever"], 0, "try/except FileNotFoundError handles the first run."),
        recall("Type the line that saves a new best score.", 'save_best(best)'),
    ], project=True, seconds=300),
    lesson("L31-5", "Milestone 4: art and sound", 200, [
        info("Look and sound like a game", "Sprites are drawn in code, and sound effects and music are generated by Python. Swap any of them for files from your Studio.", "🎨"),
        code("Run it and listen. Then swap a sprite or tune for your own from the Studio (assets/).", game(M4_SETUP, M4_BODY, M3_EVENTS), game=True),
    ], drills=[
        quiz("How would you use a PNG from the Studio instead of make_sprite?", ["pygame.image.load('assets/name.png').convert_alpha()", "open('assets/name.png')", "You can't"], 0, "Load it once at startup, then blit it every frame."),
        recall("Type the line that plays the coin sound.", 'coin_snd.play()'),
    ], project=True, seconds=300),
    lesson("L31-6", "Milestone 5: polish and ship", 300, [
        info("Juice and a pause button", "Particles on pickups, screen shake on hits, music, and a pause button. Small touches make the game feel finished.", "✨"),
        code("This is a complete game: menu, play, pause, game over, saving, art and sound. Make it yours, then build it in the Compiler!", game(M5_SETUP, M5_BODY, M5_EVENTS), game=True),
        info("You did it", "You can now plan, build, debug, polish and ship a game. Open Workshop, then Compiler, and send it to the world.", "🏆"),
    ], drills=[
        quiz("What does screen shake do?", ["Makes hits feel powerful", "Saves memory", "Speeds up the game"], 0, "Feedback makes actions feel real."),
        quiz("Which step turns your project into an installable game?", ["Building it in the Compiler", "Running it in the Code lab", "Editing main.py"], 0, "The Compiler makes the Windows, Mac, Linux and Android versions."),
        recall("Type the line that toggles pause.", 'paused = not paused'),
    ], project=True, seconds=360),
], boss_xp=300))
