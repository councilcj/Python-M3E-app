from dsl import *

LEVELS = []

# ───────────────────────── Part 2: Real Games ─────────────────────────

LEVELS.append(level(17, "Tidy Code", "Part 2 begins: habits that real game developers use.", [
    lesson("L17-1", "Tuples", 35, [
        info("Tuples", "A tuple is a list you can't change, like (x, y) or a colour (r, g, b). You can unpack it into separate names.", "📍"),
        code("Unpack the colour into r, g, b, then print the green value.", 'color = (255, 120, 60)\nprint(color)',
             solution='color = (255, 120, 60)\nr, g, b = color\nprint(g)', exact="120", hint="r, g, b = color"),
    ], drills=[
        P('p = (1, 2)\nx, y = p\nprint(y)', ["1", "(1, 2)"]),
        bug("Tap the line that breaks.", ['p = (1, 2)', 'p[0] = 5'], 1, "Tuples can't be changed once made. Build a new tuple instead.", err=True),
        fill("Unpack the position.", 'pos = (3, 4)\nx, y = ___\nprint(x)', ["pos"], ["(x, y)", "tuple"]),
        quiz("Which one can't be changed after it's made?", ["A list", "A tuple", "A dictionary"], 1, "Tuples are fixed, which makes them safe for positions and colours."),
    ]),
    lesson("L17-2", "Names that mean something", 35, [
        info("Constants", "Write fixed settings in ALL_CAPS at the top, like SPEED = 5. Then you change one line instead of hunting through your code.", "🔧"),
        code("Change SPEED to 8 so the result becomes 480.", 'SPEED = 5\nFRAMES = 60\nprint(SPEED * FRAMES)',
             solution='SPEED = 8\nFRAMES = 60\nprint(SPEED * FRAMES)', exact="480"),
    ], drills=[
        P('MAX_HP = 10\nhp = MAX_HP - 3\nprint(hp)', ["10", "MAX_HP - 3"]),
        bug("Tap the line with the typo.", ['SPEED = 5', 'print(SPED * 2)'], 1, "SPED was never defined. Names must be spelled the same everywhere.", err=True),
        quiz("Why keep numbers like speed in constants at the top?", ["It runs faster", "You can change them in one place", "Python requires it"], 1, "One edit updates the whole game."),
        order("Constants first, then code.", ['SPEED = 5', 'x = 0', 'x += SPEED', 'print(x)']),
    ]),
    lesson("L17-3", "zip, enumerate and f-string polish", 45, [
        info("Loop helpers", "zip(a, b) walks two lists together. enumerate(items) gives you a position number as well.", "🔗"),
        code("Print each line as 'Ada: 30' (name, colon, space, score).",
             'names = ["Ada", "Bo", "Cy"]\nscores = [30, 25, 41]\nfor name, score in zip(names, scores):\n    print(name, score)',
             solution='names = ["Ada", "Bo", "Cy"]\nscores = [30, 25, 41]\nfor name, score in zip(names, scores):\n    print(f"{name}: {score}")', exact="Ada: 30\nBo: 25\nCy: 41"),
    ], drills=[
        P('for i, c in enumerate("ab", start=1):\n    print(i, c)', ["0 a\n1 b", "a b"]),
        P('print(f"{3.14159:.2f}")', ["3.14159", "3.1"]),
        P('print(list(zip([1, 2], ["a", "b"])))', ["[1, 2, 'a', 'b']", "[(1, 2), ('a', 'b')]"]),
        fill("Number the lines starting at 1.", 'for n, item in ___(["a", "b"], start=1):\n    print(n, item)', ["enumerate"], ["zip", "count"]),
    ]),
]))

LEVELS.append(level(18, "Crash-proof", "Programs that survive mistakes.", [
    lesson("L18-1", "try and except", 40, [
        info("Catch errors", "Put risky code in try. If it fails, Python jumps to except instead of crashing the whole program.", "🛟"),
        code("Wrap the conversion so it prints 'not a number' instead of crashing.", 'text = "abc"\nnumber = int(text)\nprint(number)',
             solution='text = "abc"\ntry:\n    number = int(text)\n    print(number)\nexcept ValueError:\n    print("not a number")', exact="not a number",
             hint="try: on the risky lines, then except ValueError: print(...)"),
    ], drills=[
        P('try:\n    print(10 / 0)\nexcept ZeroDivisionError:\n    print("oops")', ["inf", "10"]),
        P('try:\n    print("fine")\nexcept ValueError:\n    print("bad")', ["bad", "fine\nbad"]),
        order("Build the safe conversion.", ['try:', '    n = int("12")', 'except ValueError:', '    n = 0', 'print(n)']),
        quiz("When does the except block run?", ["Always", "Only when the try block raised that error", "Never"], 1, "except only runs if something in try fails."),
    ]),
    lesson("L18-2", "Safe functions", 45, [
        info("Fail gracefully", "A function can catch its own errors and return a safe answer. Your game keeps running instead of closing.", "🧯"),
        code("Make safe_div return 0 when b is 0.", 'def safe_div(a, b):\n    return a / b\n\nprint(safe_div(10, 2))\nprint(safe_div(1, 0))',
             solution='def safe_div(a, b):\n    try:\n        return a / b\n    except ZeroDivisionError:\n        return 0\n\nprint(safe_div(10, 2))\nprint(safe_div(1, 0))', exact="5.0\n0"),
    ], drills=[
        P('def f(x):\n    try:\n        return int(x)\n    except ValueError:\n        return -1\nprint(f("7"), f("x"))', ["7 7", "-1 -1"]),
        bug("Tap the line that will crash.", ['items = [1, 2, 3]', 'print(items[5])'], 1, "Position 5 doesn't exist. Check the length first or use try/except.", err=True),
        fill("Catch the right error.", 'try:\n    x = int("a")\nexcept ___:\n    x = 0\nprint(x)', ["ValueError"], ["TypeError", "SyntaxError"]),
    ], project=True),
    lesson("L18-3", "Asking until it's right", 45, [
        info("Retry loops", "Combine while and try to keep asking until the input is valid. Good games never trust what the player types.", "🔁"),
        code("Keep asking until a number is entered. The inputs are 'abc', then '7'. Print 'Got 7'.",
             'while True:\n    text = input("Number? ")\n    print("Got", text)\n    break',
             solution='while True:\n    text = input("Number? ")\n    try:\n        n = int(text)\n        print("Got", n)\n        break\n    except ValueError:\n        print("Try again")', expect="Got 7", inputs=["abc", "7"],
             hint="Only break after int(text) worked."),
    ], drills=[
        P('n = 0\nwhile True:\n    try:\n        n = int("5")\n        break\n    except ValueError:\n        pass\nprint(n)', ["0", "None"]),
        quiz("Why use while True with break for input?", ["It loops until you decide it's valid", "It's faster", "It hides errors"], 0, "The loop repeats until you break out on good input."),
    ]),
]))

LEVELS.append(level(19, "Saving Progress", "Files, JSON and high scores that stick.", [
    lesson("L19-1", "Write and read a file", 45, [
        info("Files", "open(name, 'w') writes a file and open(name) reads it. Use with so the file always closes properly.", "💾"),
        code("Write 10 to score.txt, then read it back and print it.", 'with open("score.txt", "w") as f:\n    f.write("10")',
             solution='with open("score.txt", "w") as f:\n    f.write("10")\nwith open("score.txt") as f:\n    print(f.read())', exact="10", hint='with open("score.txt") as f: then f.read()'),
    ], drills=[
        P('with open("a.txt", "w") as f:\n    f.write("hi")\nprint(open("a.txt").read())', ["a.txt", "None"]),
        fill("Open for writing.", 'with open("x.txt", "___") as f:\n    f.write("1")', ["w"], ["r", "x"]),
        quiz("Why use 'with open(...)'?", ["It closes the file automatically", "It makes files smaller", "It encrypts the file"], 0, "with guarantees the file is closed even if something goes wrong."),
        order("Save, then load.", ['with open("s.txt", "w") as f:', '    f.write("5")', 'with open("s.txt") as f:', '    print(f.read())']),
    ]),
    lesson("L19-2", "Load, or use a default", 50, [
        info("First run", "The first time your game runs there is no save file. Catch FileNotFoundError and start from a default.", "🆕"),
        code("Make the function return 0 when there's no file. Right now it crashes.",
             'def load_score():\n    with open("score.txt") as f:\n        return int(f.read())\n\nprint(load_score())',
             solution='def load_score():\n    try:\n        with open("score.txt") as f:\n            return int(f.read())\n    except FileNotFoundError:\n        return 0\n\nprint(load_score())', exact="0"),
    ], drills=[
        P('def load():\n    try:\n        return int(open("nope.txt").read())\n    except FileNotFoundError:\n        return 99\nprint(load())', ["0", "None"]),
        bug("Tap the line that crashes on a first run.", ['f = open("save.txt")', 'print(f.read())'], 0, "The file doesn't exist yet. Wrap it in try/except FileNotFoundError.", err=True),
    ], project=True),
    lesson("L19-3", "JSON saves", 55, [
        info("JSON", "json.dump turns a dictionary into a file and json.load turns it back. It's the easiest way to save many settings at once.", "🧾"),
        code("Save the dict to save.json, load it back, and print the score.",
             'import json\n\ndata = {"score": 5, "level": 2}\nprint(data)',
             solution='import json\n\ndata = {"score": 5, "level": 2}\nwith open("save.json", "w") as f:\n    json.dump(data, f)\nwith open("save.json") as f:\n    loaded = json.load(f)\nprint(loaded["score"])', exact="5"),
    ], drills=[
        P('import json\nprint(json.dumps({"a": 1}))', ["{'a': 1}", "a:1"]),
        P('import json\nd = json.loads(\'{"hp": 7}\')\nprint(d["hp"] + 1)', ["7", "71"]),
        fill("Turn the dict into JSON text.", 'import json\nprint(json.___({"a": 1}))', ["dumps"], ["loads", "load"]),
    ]),
    lesson("L19-4", "A high score that sticks", 90, [
        info("Mini-project", "Your best score is saved to a file. Close the game, reopen it, and it's still there.", "🏆"),
        code("Collect coins. Beat your best and it's saved. Change the coin size to make it harder.",
             game("import os\nimport random\n\nSAVE = \"best.txt\"\nbest = int(open(SAVE).read()) if os.path.exists(SAVE) else 0\nfont = pygame.font.Font(None, 48)\n\nx, y = w / 2, h / 2\nhero = pygame.Rect(0, 0, 60, 60)\ncoin = pygame.Rect(w // 2 + 200, h // 2, 30, 30)\nscore = 0",
                  "mx, my = pygame.mouse.get_pos()\nx += (mx - x) * 0.15\ny += (my - y) * 0.15\nhero.center = (int(x), int(y))\nif hero.colliderect(coin):\n    score += 1\n    coin.center = (random.randint(60, w - 60), random.randint(120, h - 60))\n    if score > best:\n        best = score\n        with open(SAVE, \"w\") as f:\n            f.write(str(best))\nscreen.fill((16, 24, 32))\npygame.draw.rect(screen, (60, 220, 120), hero)\npygame.draw.circle(screen, (255, 200, 60), coin.center, 15)\nlabel = font.render(\"Score \" + str(score) + \"   Best \" + str(best), True, (255, 255, 255))\nscreen.blit(label, (20, 20))"), game=True),
    ], drills=[
        recall("Type the line that saves the best score.", 'with open(SAVE, "w") as f:\n    f.write(str(best))'),
        quiz("When should the game write the high score file?", ["Every frame", "Only when the score beats the best", "Never"], 1, "Write only when something changes."),
    ], project=True, seconds=150),
], boss_xp=100))

LEVELS.append(level(20, "Many Files", "Split a big game into small pieces.", [
    lesson("L20-1", "Import your own code", 45, [
        info("Modules", "Any .py file is a module. import helpers gives you everything inside helpers.py.", "📚"),
        code("helpers.py also has a triple function. Use it to print 12.", 'import helpers\nprint(helpers.double(4))',
             solution='import helpers\nprint(helpers.triple(4))', exact="12", files={"helpers.py": "def double(n):\n    return n * 2\n\n\ndef triple(n):\n    return n * 3\n"},
             hint="helpers.triple(4)"),
    ], drills=[
        P('import helpers\nprint(helpers.double(5))', ["5", "helpers"], files={"helpers.py": "def double(n):\n    return n * 2\n"}),
        P('from helpers import double\nprint(double(6))', ["6", "double"], files={"helpers.py": "def double(n):\n    return n * 2\n"}),
        fill("Import one function.", '___ helpers import double\nprint(double(2))', ["from"], ["import", "use"], files={"helpers.py": "def double(n):\n    return n * 2\n"}),
        quiz("What is a module?", ["A .py file you can import", "A kind of loop", "A pygame window"], 0, "Every Python file can be imported by its name."),
    ]),
    lesson("L20-2", "Run directly or imported", 45, [
        info("__name__", "Code under if __name__ == '__main__': only runs when you start that file directly, not when it's imported.", "🚪"),
        code("Import tools and call hello(). Notice the 'running directly' line does NOT print.", 'print("start")',
             solution='import tools\ntools.hello()', exact="hi", files={"tools.py": "def hello():\n    print(\"hi\")\n\n\nif __name__ == \"__main__\":\n    print(\"running directly\")\n"},
             hint="import tools, then tools.hello()"),
    ], drills=[
        P('import tools\ntools.hello()', ["hi\nrunning directly", "running directly"], files={"tools.py": "def hello():\n    print(\"hi\")\n\n\nif __name__ == \"__main__\":\n    print(\"running directly\")\n"}),
        quiz("When does code under if __name__ == '__main__' run?", ["Only when that file is started directly", "Every import", "Never"], 0, "It's the 'start here' guard for a file."),
    ]),
    lesson("L20-3", "Split your game", 90, [
        info("Mini-project", "The Player class lives in player.py and main.py imports it. Open the Code lab and you can edit both files.", "🧩"),
        code("Run it. Then change the Player's colour inside player.py (use the Code lab to edit it).",
             game("from player import Player\n\nplayer = Player(w / 2, h / 2)",
                  "mx, my = pygame.mouse.get_pos()\nscreen.fill((16, 24, 32))\nplayer.follow(mx, my)\nplayer.draw(screen)"), game=True,
             files={"player.py": "import pygame\n\n\nclass Player:\n    def __init__(self, x, y):\n        self.x = x\n        self.y = y\n        self.r = 30\n\n    def follow(self, tx, ty):\n        self.x += (tx - self.x) * 0.15\n        self.y += (ty - self.y) * 0.15\n\n    def draw(self, surface):\n        pygame.draw.circle(surface, (60, 220, 120), (int(self.x), int(self.y)), self.r)\n"}),
    ], drills=[
        quiz("Why split a game into several files?", ["It's easier to find and reuse code", "It runs faster", "pygame requires it"], 0, "Small files with one job each are easier to understand."),
        recall("Type the import for a Player class in player.py.", 'from player import Player'),
    ], project=True, seconds=150),
]))

LEVELS.append(level(21, "Data Power", "Shortcuts for working with lots of data.", [
    lesson("L21-1", "Slicing and sorting", 45, [
        info("Slices", "items[1:3] takes positions 1 and 2. sorted(items, reverse=True) puts the biggest first.", "🍰"),
        code("Print the top 3 scores, highest first.", 'scores = [5, 9, 2, 7, 4]\nprint(scores)',
             solution='scores = [5, 9, 2, 7, 4]\nprint(sorted(scores, reverse=True)[:3])', exact="[9, 7, 5]"),
    ], drills=[
        P('items = ["a", "b", "c", "d"]\nprint(items[1:3])', ["['b']", "['a', 'b', 'c']"]),
        P('print([3, 1, 2][::-1])', ["[1, 2, 3]", "[3, 1, 2]"]),
        P('print(sorted([3, 1, 2]))', ["[3, 1, 2]", "[3, 2, 1]"]),
        fill("Take the last two.", 'items = [1, 2, 3, 4]\nprint(items[___])', ["-2:"], [":2", "2"]),
    ]),
    lesson("L21-2", "List comprehensions", 50, [
        info("One-line loops", "[n * 2 for n in nums] builds a new list in one line. Add if to keep only some items.", "⚡"),
        code("Make a list of the squares of 1 to 5.", 'squares = []\nprint(squares)',
             solution='squares = [n * n for n in range(1, 6)]\nprint(squares)', exact="[1, 4, 9, 16, 25]"),
    ], drills=[
        P('print([n * 2 for n in range(4)])', ["[0, 1, 2, 3]", "[2, 4, 6, 8]"]),
        P('print([n for n in range(10) if n % 3 == 0])', ["[3, 6, 9]", "[0, 3, 6]"]),
        P('words = ["a", "bb", "ccc"]\nprint([len(w) for w in words])', ["['a', 'bb', 'ccc']", "[3, 2, 1]"]),
        recall("Type a comprehension that doubles every number in nums.", '[n * 2 for n in nums]'),
    ]),
    lesson("L21-3", "Sets and counting", 55, [
        info("Sets", "A set keeps each value once. len(set(items)) counts the unique ones. dict.get(key, 0) is perfect for counting.", "🎲"),
        code("Count how many times each letter appears in 'banana'.", 'counts = {}\nfor ch in "banana":\n    pass\nprint(counts)',
             solution='counts = {}\nfor ch in "banana":\n    counts[ch] = counts.get(ch, 0) + 1\nprint(counts)', exact="{'b': 1, 'a': 3, 'n': 2}", hint="counts[ch] = counts.get(ch, 0) + 1"),
    ], drills=[
        P('print(len(set([1, 1, 2, 3, 3])))', ["5", "2"]),
        P('print({1, 2} | {2, 3})', ["{1, 2, 2, 3}", "{2}"]),
        P('d = {}\nd["a"] = d.get("a", 0) + 1\nd["a"] = d.get("a", 0) + 1\nprint(d)', ["{'a': 1}", "{'a': 0}"]),
        quiz("What's special about a set?", ["It keeps each value only once", "It keeps order and duplicates", "It can't hold numbers"], 0, "Duplicates collapse into one."),
    ]),
]))
