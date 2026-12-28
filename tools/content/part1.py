from dsl import *

LEVELS = []

LEVELS.append(level(1, "Spark", "Your first commands.", [
    lesson("L1-1", "Say hello", 20, [
        info("Computers obey", "Python is a language for talking to computers. You type a command and it happens right now.", "⚡"),
        info("Meet print()", "print() shows text on the screen. Put your words inside quotes.", "💬"),
        flip('print("Yo")', "Shows: Yo"),
        quiz('What does print("Hi") show?', ["Hi", '"Hi"', "print"], 0, "The quotes tell Python it's text. They don't get printed."),
        code("Make the computer say something. Change the words, then run it.", 'print("Your words here")', solution='print("Hello there")'),
    ], drills=[
        P('print("Hi")\nprint("Bye")', ["Hi Bye", "Bye\nHi"]),
        fill("Complete the command.", '___("Hello")', ["print"], ["say", "show"]),
        recall("Type it exactly, from memory.", 'print("Hello, World!")'),
    ], seconds=60),
    lesson("L1-2", "Title screen", 40, [
        info("Mini-project", "All course long you'll build one game: GLITCH GARDEN. First up, a title screen.", "🌿"),
        code("Print the title GLITCH GARDEN on one line, then PRESS START on the next.", 'print("???")\nprint("???")',
             solution='print("GLITCH GARDEN")\nprint("PRESS START")', expect="GLITCH GARDEN", hint="Replace each ??? with the words. Keep the quotes."),
    ], drills=[
        bug("Tap the broken line.", ['print("Hello)', 'print("Bye")'], 0, "The quote on the first line never closes. Text needs a quote at both ends.", err=True),
        order("Put the countdown in order.", ['print("3")', 'print("2")', 'print("1")', 'print("Go!")']),
    ], project=True),
    lesson("L1-3", "Text tricks", 30, [
        info("Text has superpowers", "You can glue text together with +. You can repeat it with *.", "🪄"),
        flip('"Ha" * 3', "HaHaHa"),
        code("Print a banner of 20 equal signs. Don't type them all, use *.", 'print("=" * 5)',
             solution='print("=" * 20)', expect="=" * 20, hint="Change the 5 to 20."),
    ], drills=[
        P('print("Py" + "thon")', ["Py thon", "Py+thon"]),
        P('print(len("game"))', ["game", "3"]),
        fill("Repeat the word 3 times.", 'print("Go" ___ 3)', ["*"], ["+", "x"]),
    ], seconds=75),
]))

LEVELS.append(level(2, "Variables", "Boxes with names.", [
    lesson("L2-1", "Name your hero", 20, [
        info("Labelled boxes", "A variable is a box with a name on it. health = 3 puts 3 in a box called health.", "📦"),
        quiz("After x = 5, what does print(x) show?", ["x", "5", "Nothing"], 1, "print(x) shows what's inside the box, not its name."),
        code("Set health to 10 and print it.", 'hero = "Ada"\nhealth = 3\nprint(hero)\nprint(health)',
             solution='hero = "Ada"\nhealth = 10\nprint(hero)\nprint(health)', expect="10", hint="Change the number after health ="),
    ], drills=[
        P('x = 5\nx = 7\nprint(x)', ["5", "12"]),
        fill("Add 10 to the score.", 'score = 0\nscore = score ___ 10\nprint(score)', ["+"], ["-", "*"]),
        P('a = 2\nb = 3\nprint(a + b)', ["23", "a + b"]),
    ]),
    lesson("L2-2", "Stat card", 40, [
        info("f-strings", "Put an f before the quotes and use {} to drop a variable into text.", "🧩"),
        code("Fix the line so it prints: Ada has 3 health", 'hero = "Ada"\nhealth = 3\nprint(f"{hero} has ___ health")',
             solution='hero = "Ada"\nhealth = 3\nprint(f"{hero} has {health} health")', expect="has 3 health", hint="Replace ___ with {health}"),
    ], drills=[
        P('n = "Ada"\nprint(f"Hi {n}")', ["Hi n", "Hi {n}"]),
        recall("Type the stat card from memory.", 'hero = "Ada"\nhealth = 3\nprint(f"{hero} has {health} health")'),
    ], project=True),
    lesson("L2-3", "Math time", 30, [
        info("Python is a calculator", "Use + - * / for the basics. // drops the decimals, % gives the leftover, ** is power.", "🧮"),
        flip("7 // 2   and   7 % 2", "3 and 1  (3 times, 1 left over)"),
        code("Damage is attack times hits. Make it print 21.", 'attack = 7\nhits = 3\nprint(attack + hits)',
             solution='attack = 7\nhits = 3\nprint(attack * hits)', expect="21", hint="Swap the + for *"),
    ], drills=[
        P('print(7 // 2)', ["3.5", "4"]),
        P('print(7 % 2)', ["3", "0"]),
        P('print(2 ** 3)', ["6", "23"]),
        P('print(7 / 2)', ["3", "4"]),
        bug("Tap the broken line.", ['score = 5', 'print("Score: " + score)'], 1, "You can't add text and a number. Use an f-string: f\"Score: {score}\".", err=True),
    ]),
]))

LEVELS.append(level(3, "Decisions", "Make the game choose.", [
    lesson("L3-1", "If this, then that", 20, [
        info("Asking questions", "if checks something. If it's true, the indented lines run. Otherwise else runs.", "🔀"),
        quiz("Which one COMPARES two values?", ["=", "==", ":"], 1, "One = stores. Two == compares."),
        code("Change health so the hero survives.", 'health = 0\nif health > 0:\n    print("Still alive!")\nelse:\n    print("Game over")',
             solution='health = 3\nif health > 0:\n    print("Still alive!")\nelse:\n    print("Game over")', expect="Still alive"),
    ], drills=[
        P('x = 5\nif x > 3:\n    print("big")\nelse:\n    print("small")', ["small", "big\nsmall"]),
        bug("Tap the broken line.", ['health = 0', 'if health = 0:', '    print("Game over")'], 1, "Use == to compare. A single = stores a value.", err=True),
        fill("Complete the condition.", 'health = 2\nif health ___ 0:\n    print("alive")', [">"], ["=", "=>"]),
    ]),
    lesson("L3-2", "The door", 40, [
        info("Mini-project", "Your hero meets two doors. elif adds extra choices between if and else.", "🚪"),
        code("Make the hero meet the goblin.", 'choice = "left"\nif choice == "left":\n    print("A coin! +1")\nelif choice == "right":\n    print("A goblin!")\nelse:\n    print("You stand still.")',
             solution='choice = "right"\nif choice == "left":\n    print("A coin! +1")\nelif choice == "right":\n    print("A goblin!")\nelse:\n    print("You stand still.")', expect="goblin"),
    ], drills=[
        order("Put the door code in order.", ['choice = "right"', 'if choice == "left":', '    print("coin")', 'else:', '    print("goblin")']),
        P('n = 7\nif n < 5:\n    print("a")\nelif n < 10:\n    print("b")\nelse:\n    print("c")', ["a", "c"]),
    ], project=True),
    lesson("L3-3", "And / Or", 30, [
        info("Combine questions", "and needs both parts true. or needs at least one. not flips the answer.", "🧠"),
        code("The gate needs a key AND level 3. Make the gate open.", 'has_key = True\nlevel = 2\nif has_key and level >= 3:\n    print("Gate opens!")\nelse:\n    print("Locked")',
             solution='has_key = True\nlevel = 3\nif has_key and level >= 3:\n    print("Gate opens!")\nelse:\n    print("Locked")', expect="Gate opens", hint="Raise the level."),
    ], drills=[
        P('print(True and False)', ["True", "None"]),
        P('print(not True)', ["True", "0"]),
        P('age = 12\nprint(age > 10 and age < 20)', ["False", "12"]),
    ]),
]))

LEVELS.append(level(4, "Loops", "Repeat without typing twice.", [
    lesson("L4-1", "Spawn enemies", 25, [
        info("for loops", "for repeats lines. range(3) counts 0, 1, 2.", "🔁"),
        code("Spawn 5 enemies instead of 3. The last one should be Enemy 4.", 'for i in range(3):\n    print("Enemy", i)',
             solution='for i in range(5):\n    print("Enemy", i)', expect="Enemy 4"),
    ], drills=[
        P('for i in range(3):\n    print(i)', ["1\n2\n3", "0 1 2"]),
        P('for i in range(1, 4):\n    print(i)', ["0\n1\n2\n3", "1\n2\n3\n4"]),
        fill("Repeat 4 times.", 'for i in ___(4):\n    print("boo")', ["range"], ["loop", "repeat"]),
        bug("Tap the broken line.", ['for i in range(3)', '    print(i)'], 0, "for lines must end with a colon.", err=True),
    ]),
    lesson("L4-2", "Wave counter", 45, [
        info("while loops", "while repeats as long as something is true. Make sure something inside changes.", "🌊"),
        code("Make it run 5 waves.", 'wave = 1\nwhile wave <= 3:\n    print(f"Wave {wave}!")\n    wave += 1',
             solution='wave = 1\nwhile wave <= 5:\n    print(f"Wave {wave}!")\n    wave += 1', expect="Wave 5!"),
    ], drills=[
        P('n = 3\nwhile n > 0:\n    print(n)\n    n -= 1', ["3\n2\n1\n0", "1\n2\n3"]),
        bug("Tap the line that causes an endless loop.", ['n = 3', 'while n > 0:', '    print(n)'], 2, "Nothing changes n, so the loop never ends. Add n -= 1.", err=True),
        order("Build the countdown loop.", ['n = 3', 'while n > 0:', '    print(n)', '    n -= 1']),
    ], project=True),
    lesson("L4-3", "Loop meets if", 35, [
        info("Teamwork", "Put an if inside a for loop to pick only some numbers. n % 2 == 0 means n is even.", "🤝"),
        code("Print only the even numbers from 1 to 8, as '2 even', '4 even' and so on.", 'for n in range(1, 9):\n    print(n, "even")',
             solution='for n in range(1, 9):\n    if n % 2 == 0:\n        print(n, "even")', exact="2 even\n4 even\n6 even\n8 even", hint="Add an if n % 2 == 0: line and indent the print."),
    ], drills=[
        P('for n in range(1, 6):\n    if n % 2 == 1:\n        print(n)', ["2\n4", "1\n2\n3\n4\n5"]),
        fill("Pick the multiples of 3.", 'for n in range(1, 8):\n    if n ___ 3 == 0:\n        print(n)', ["%"], ["//", "/"]),
    ]),
]))

LEVELS.append(level(5, "Pixels!", "Your first real game window.", [
    lesson("L5-1", "Open a window", 40, [
        info("Meet pygame", "pygame draws pixels. A game loop redraws the screen again and again.", "🎮"),
        code("Run it! Then change the colour numbers (0 to 255) and run again. Press back to stop.",
             game("", 'screen.fill((20, 20, 40))\npygame.draw.rect(screen, (255, 64, 160), (w // 4, h // 4, w // 2, h // 2))'), game=True),
    ], drills=[
        quiz("Which colour is (0, 255, 0)?", ["Red", "Green", "Blue"], 1, "Colours are (red, green, blue). Here only green is at full."),
        order("Put the game loop in order.", ['running = True', 'while running:', '    for event in pygame.event.get():', '        if event.type == pygame.QUIT:', '            running = False']),
        recall("Type the line that paints the whole screen dark blue.", 'screen.fill((20, 20, 40))'),
    ], seconds=120),
    lesson("L5-2", "The hero appears", 60, [
        info("Mini-project", "Time to see your hero. A hero can be a coloured rectangle for now.", "🧍"),
        code("Run it and see the green hero and the coin. Make the hero bigger.",
             game("hero = pygame.Rect(w // 2 - 30, h // 2 - 30, 60, 60)\ncoin = (w // 2 + 200, h // 2)",
                  "screen.fill((16, 24, 32))\npygame.draw.rect(screen, (60, 220, 120), hero)\npygame.draw.circle(screen, (255, 200, 60), coin, 18)"), game=True),
    ], drills=[
        fill("Draw a circle.", 'pygame.draw.___(screen, (255, 200, 60), (100, 100), 20)', ["circle"], ["rect", "line"]),
        P('import pygame\nr = pygame.Rect(10, 20, 30, 40)\nprint(r.width, r.height)', ["10 20", "40 30"]),
    ], project=True, seconds=120),
    lesson("L5-3", "Shapes and colours", 45, [
        info("Your toolbox", "draw.rect, draw.circle and draw.line cover most of what a small game needs.", "🎨"),
        code("Run it, then change the circle's radius and the line's thickness.",
             game("", "screen.fill((12, 12, 28))\npygame.draw.circle(screen, (255, 200, 60), (w // 2, h // 2), 80)\npygame.draw.line(screen, (255, 255, 255), (0, 0), (w, h), 6)\npygame.draw.rect(screen, (90, 160, 255), (40, h - 120, 160, 80))"), game=True),
    ], drills=[
        quiz("Which command draws a straight line?", ["draw.rect", "draw.line", "draw.circle"], 1, "line takes a start point, an end point and a width."),
        recall("Type the command that draws a white circle at (50, 50) with radius 10.", 'pygame.draw.circle(screen, (255, 255, 255), (50, 50), 10)'),
    ], seconds=120),
]))
