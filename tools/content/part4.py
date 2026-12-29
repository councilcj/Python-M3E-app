from dsl import *

LEVELS = []

BEEP = '''import math
import struct
import wave

def make_beep(path, freq=880, ms=120):
    rate = 22050
    frames = b""
    for i in range(rate * ms // 1000):
        fade = 1 - i / (rate * ms / 1000)
        v = int(12000 * fade * math.sin(2 * math.pi * freq * i / rate))
        frames += struct.pack("<h", v)
    with wave.open(path, "wb") as f:
        f.setnchannels(1)
        f.setsampwidth(2)
        f.setframerate(rate)
        f.writeframes(frames)
'''

COIN_BODY = ("mx, my = pygame.mouse.get_pos()\nx += (mx - x) * 0.15\ny += (my - y) * 0.15\nhero.center = (int(x), int(y))\n"
             "if hero.colliderect(coin):\n    collected += 1\n%s    coin.center = (random.randint(60, w - 60), random.randint(60, h - 60))\n"
             "screen.fill((16, 24, 32))\npygame.draw.rect(screen, (60, 220, 120), hero)\npygame.draw.circle(screen, (255, 200, 60), coin.center, 15)\n%s")

SETUP = "import random\n\nx, y = w / 2, h / 2\nhero = pygame.Rect(0, 0, 60, 60)\ncoin = pygame.Rect(w // 2 + 200, h // 2, 30, 30)\ncollected = 0\n"

LEVELS.append(level(16, "Show and Tell", "Text, sound and pictures in your games.", [
    lesson("L16-1", "Words on screen", 70, [
        info("Fonts", "pygame.font.Font(None, 48) makes a font. font.render turns a string into a picture you can blit.", "🔤"),
        code("Collect coins and watch the score. Change the text colour or the font size.",
             game("pygame.font.init()\nfont = pygame.font.Font(None, 56)\n" + SETUP,
                  COIN_BODY % ("", 'label = font.render("Score: " + str(collected), True, (255, 255, 255))\nscreen.blit(label, (20, 20))')), game=True),
    ], drills=[
        quiz("What does font.render give you?", ["A number", "A picture of the text you can blit", "A new font"], 1, "render returns a Surface. blit draws it on the screen."),
        recall("Type the line that makes the score label.", 'label = font.render("Score: " + str(score), True, (255, 255, 255))'),
        P('score = 7\nprint("Score: " + str(score))', ["Score: score", "Score: 7 "]),
    ], seconds=120),
    lesson("L16-2", "Sound effects", 80, [
        info("Make a beep", "A WAV file is just numbers. Python can write one, and pygame.mixer.Sound can play it.", "🔊"),
        code("Collect coins to hear a beep. Change freq=880 to a different pitch.",
             game(BEEP + "\nmake_beep(\"beep.wav\", 880, 120)\npygame.mixer.init()\nbeep = pygame.mixer.Sound(\"beep.wav\")\n" + SETUP,
                  COIN_BODY % ("    beep.play()\n", "")), game=True),
    ], drills=[
        fill("Play the sound.", 'beep = pygame.mixer.Sound("beep.wav")\nbeep.___()', ["play"], ["start", "go"]),
        quiz("When should you call beep.play()?", ["Every frame", "When the event happens, like a coin pickup", "Never"], 1, "Play sounds when something happens, not every frame."),
    ], project=True, seconds=150),
    lesson("L16-3", "Your own sprite", 80, [
        info("Images from files", "pygame.image.load reads a PNG. convert_alpha keeps see-through pixels and makes drawing faster.", "🖼️"),
        info("Draw yours in the Studio", "Open Workshop, then Studio, then Sprites. Save a PNG, then load it with the line the Studio shows you.", "🎨"),
        code("This draws a sprite with code, saves it, loads it back and shows it. Change the colours.",
             game("sprite = pygame.Surface((16, 16), pygame.SRCALPHA)\npygame.draw.circle(sprite, (255, 120, 60), (8, 8), 7)\npygame.draw.circle(sprite, (255, 255, 255), (6, 6), 2)\npygame.image.save(sprite, \"sprite.png\")\nimg = pygame.image.load(\"sprite.png\").convert_alpha()\nimg = pygame.transform.scale(img, (128, 128))",
                  "screen.fill((16, 24, 32))\nscreen.blit(img, (w // 2 - 64, h // 2 - 64))"), game=True),
    ], drills=[
        quiz("Why call convert_alpha() after loading a PNG?", ["It keeps transparency and speeds up drawing", "It makes the file smaller", "It plays a sound"], 0, "convert_alpha prepares the image for fast drawing with see-through pixels."),
        order("Load, resize, draw.", ['img = pygame.image.load("hero.png").convert_alpha()', 'img = pygame.transform.scale(img, (64, 64))', 'screen.blit(img, (100, 100))']),
    ], project=True, seconds=150),
], boss_xp=120))
