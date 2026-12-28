from dsl import *

LEVELS = []

LEVELS.append(level(6, "Moves", "Make it react to your finger.", [
    lesson("L6-1", "Follow my finger", 50, [
        info("Input", "Touching the screen acts like a mouse. pygame.mouse.get_pos() tells you where.", "👆"),
        code("Run it and drag your finger. Change the speed number to make the hero faster.",
             game("x, y = w / 2, h / 2\nspeed = 0.12",
                  "mx, my = pygame.mouse.get_pos()\nx += (mx - x) * speed\ny += (my - y) * speed\nscreen.fill((16, 24, 32))\npygame.draw.circle(screen, (60, 220, 120), (int(x), int(y)), 30)"), game=True),
    ], drills=[
        P('x = 0\nx += (10 - x) * 0.5\nprint(x)', ["10.0", "0"]),
        quiz("Which command tells you where the finger is?", ["pygame.mouse.get_pos()", "pygame.finger()", "mouse.where"], 0, "get_pos() returns (x, y)."),
        recall("Type the line that moves x a bit toward the mouse.", 'x += (mx - x) * speed'),
    ], seconds=120),
    lesson("L6-2", "Bounce!", 60, [
        info("Mini-project", "Add a speed to the position every frame. When you hit an edge, flip the speed.", "🏀"),
        code("Run the bouncing ball. Make it faster by changing dx and dy.",
             game("x, y = w / 2, h / 2\ndx, dy = 7, 5\nr = 30",
                  "x += dx\ny += dy\nif x > w - r or x < r:\n    dx = -dx\nif y > h - r or y < r:\n    dy = -dy\nscreen.fill((12, 12, 28))\npygame.draw.circle(screen, (255, 120, 60), (int(x), int(y)), r)"), game=True),
    ], drills=[
        P('x = 0\nfor _ in range(3):\n    x += 5\nprint(x)', ["5", "3"]),
        P('dx = 4\ndx = -dx\nprint(dx)', ["4", "0"]),
        fill("Flip the direction.", 'dx = 4\ndx = ___dx\nprint(dx)', ["-"], ["+", "*"]),
    ], project=True, seconds=120),
    lesson("L6-3", "Stay in bounds", 35, [
        info("min and max", "min(a, b) gives the smaller one. max(a, b) gives the bigger one. Together they act like walls.", "🧱"),
        code("Use min() so x can never be bigger than 100.", 'x = 130\nprint(x)', solution='x = 130\nx = min(x, 100)\nprint(x)', exact="100", hint="x = min(x, 100)"),
    ], drills=[
        P('print(max(3, 9))', ["3", "12"]),
        P('print(min(5, 2))', ["5", "7"]),
        P('x = -4\nx = max(x, 0)\nprint(x)', ["-4", "4"]),
    ]),
]))

LEVELS.append(level(7, "Functions", "Your own commands.", [
    lesson("L7-1", "Make a command", 30, [
        info("Reusable code", "def gives a name to a few lines. Then you can run them any time by using the name with ().", "🛠️"),
        code("Call cheer() three times, so it prints Woo! three times.", 'def cheer():\n    print("Woo!")\n\ncheer()',
             solution='def cheer():\n    print("Woo!")\n\ncheer()\ncheer()\ncheer()', exact="Woo!\nWoo!\nWoo!"),
    ], drills=[
        P('def hi():\n    print("hi")\nhi()\nhi()', ["hi", "hi hi"]),
        bug("Tap the broken line.", ['def hi()', '    print("hi")'], 0, "def lines need a colon too.", err=True),
        order("Define it, then use it.", ['def cheer():', '    print("Woo!")', 'cheer()']),
    ]),
    lesson("L7-2", "Inputs and outputs", 40, [
        info("Parameters", "Put names in the () to give a function inputs. return sends an answer back.", "📮"),
        code("Finish the function so it returns n times 2.", 'def double(n):\n    pass\n\nprint(double(4))',
             solution='def double(n):\n    return n * 2\n\nprint(double(4))', exact="8", hint="Replace pass with return n * 2"),
    ], drills=[
        P('def add(a, b):\n    return a + b\nprint(add(2, 3))', ["23", "None"]),
        P('def f():\n    print(1)\nx = f()\nprint(x)', ["1", "None"]),
        bug("Tap the line that forgot something.", ['def double(n):', '    n * 2', 'print(double(4))'], 1, "No return, so you get None back. Write return n * 2.", err=False),
        fill("Send the answer back.", 'def square(n):\n    ___ n * n\n\nprint(square(5))', ["return"], ["print", "give"]),
    ]),
    lesson("L7-3", "Heal spell", 45, [
        info("Mini-project", "Your hero can't have more than 10 health. A heal function should respect that.", "💚"),
        code("Use min() so heal(8, 5) gives 10, not 13.", 'def heal(hp, amount):\n    return hp + amount\n\nprint(heal(8, 5))',
             solution='def heal(hp, amount):\n    return min(hp + amount, 10)\n\nprint(heal(8, 5))', exact="10"),
    ], drills=[
        P('def heal(hp, amount):\n    return min(hp + amount, 10)\nprint(heal(2, 3))', ["10", "23"]),
        recall("Type the heal function from memory.", 'def heal(hp, amount):\n    return min(hp + amount, 10)'),
    ], project=True),
    lesson("L7-4", "Draw with functions", 55, [
        info("Mini-project", "A draw_hero function lets you draw the hero anywhere with one line.", "🪞"),
        code("Run it. Then add a third draw_hero(...) call somewhere new.",
             game("def draw_hero(x, y):\n    pygame.draw.circle(screen, (60, 220, 120), (int(x), int(y)), 30)\n\nx, y = w / 2, h / 2",
                  "mx, my = pygame.mouse.get_pos()\nx += (mx - x) * 0.15\ny += (my - y) * 0.15\nscreen.fill((16, 24, 32))\ndraw_hero(x, y)\ndraw_hero(w - x, h - y)"), game=True),
    ], drills=[
        quiz("What does return do?", ["Prints a value", "Sends a value back to the caller", "Repeats the function"], 1, "print shows a value. return hands it back so you can use it."),
    ], project=True, seconds=120),
]))

LEVELS.append(level(8, "Lists", "Your inventory.", [
    lesson("L8-1", "Backpack", 30, [
        info("Lists", "A list holds many things in order. Counting starts at 0, so items[0] is the first one.", "🎒"),
        flip('items[0]', "The FIRST item (counting starts at 0)"),
        code("Add a potion with append, then print the list.", 'items = ["sword", "shield"]\nprint(items)',
             solution='items = ["sword", "shield"]\nitems.append("potion")\nprint(items)', expect="potion", hint='items.append("potion")'),
    ], drills=[
        P('items = ["sword", "shield"]\nprint(items[0])', ["shield", "0"]),
        P('items = ["a"]\nitems.append("b")\nprint(len(items))', ["1", "b"]),
        P('items = ["a", "b", "c"]\nprint(items[-1])', ["a", "b"]),
        fill("Add to the list.", 'items = []\nitems.___("gem")\nprint(items)', ["append"], ["add", "push"]),
    ]),
    lesson("L8-2", "Loop the loot", 40, [
        info("Loop over a list", "for item in loot: runs once for every thing in the list. item is the current one.", "💰"),
        code("Print each item as 'Found: gem' (and so on).", 'loot = ["gem", "coin", "key"]\nfor item in loot:\n    print(item)',
             solution='loot = ["gem", "coin", "key"]\nfor item in loot:\n    print("Found:", item)', expect="Found: key"),
    ], drills=[
        P('for n in [1, 2, 3]:\n    print(n * 2)', ["1\n2\n3", "2 4 6"]),
        order("Loop over the loot.", ['loot = ["gem", "key"]', 'for item in loot:', '    print(item)']),
        bug("Tap the broken line.", ['items = ["a"]', 'print(items[1])'], 1, "The list only has position 0. Position 1 doesn't exist.", err=True),
    ], project=True),
    lesson("L8-3", "Coin shower", 55, [
        info("Mini-project", "Tap to drop coins. Every tap adds a position to the coins list, and the loop draws them all.", "🪙"),
        code("Run it and tap around. Change the coin colour.",
             game("coins = [(w // 5, h // 3), (w // 2, h // 2), (w * 4 // 5, h // 3)]",
                  "screen.fill((16, 24, 32))\nfor c in coins:\n    pygame.draw.circle(screen, (255, 200, 60), c, 22)",
                  events="if event.type == pygame.MOUSEBUTTONDOWN:\n    coins.append(event.pos)"), game=True),
    ], drills=[
        recall("Type the line that adds a position to the list.", 'coins.append(event.pos)'),
    ], project=True, seconds=120),
]))

LEVELS.append(level(9, "Dicts", "Stat sheets.", [
    lesson("L9-1", "Stat sheet", 35, [
        info("Dictionaries", "A dictionary stores things by name. hero['hp'] looks up the value stored under 'hp'.", "📒"),
        code("The hero takes 3 damage. Subtract 3 from hp, then print it.", 'hero = {"name": "Ada", "hp": 10}\nprint(hero["hp"])',
             solution='hero = {"name": "Ada", "hp": 10}\nhero["hp"] -= 3\nprint(hero["hp"])', exact="7"),
    ], drills=[
        P('hero = {"name": "Ada", "hp": 10}\nprint(hero["name"])', ["hp", "10"]),
        P('d = {"a": 1}\nd["b"] = 2\nprint(len(d))', ["1", "3"]),
        bug("Tap the broken line.", ['hero = {"hp": 10}', 'print(hero["mp"])'], 1, "There's no key called mp. Check the spelling, or use .get().", err=True),
        fill("Read a value.", 'hero = {"hp": 10}\nprint(hero[___])', ['"hp"'], ['hp', '"10"']),
    ]),
    lesson("L9-2", "Enemy types", 45, [
        info("Loop a dictionary", "for name, hp in enemies.items(): gives you each key and its value.", "👾"),
        code("Add a dragon with 20 hp.", 'enemies = {"slime": 3, "bat": 5}\nfor name, hp in enemies.items():\n    print(name, hp)',
             solution='enemies = {"slime": 3, "bat": 5, "dragon": 20}\nfor name, hp in enemies.items():\n    print(name, hp)', expect="dragon 20"),
    ], drills=[
        P('print({"a": 1}.get("b", 0))', ["None", "1"]),
        P('e = {"slime": 3, "bat": 5}\nfor name, hp in e.items():\n    print(name)', ["3\n5", "slime bat"]),
    ], project=True),
    lesson("L9-3", "Rainbow enemies", 55, [
        info("Mini-project", "Store each enemy's colour in a dictionary and draw them all with one loop.", "🌈"),
        code("Run it. Add a fourth enemy with your own colour.",
             game('enemies = {"slime": (60, 220, 120), "bat": (160, 90, 255), "fire": (255, 120, 60)}',
                  "screen.fill((12, 12, 28))\nx = w // 4\nfor name, color in enemies.items():\n    pygame.draw.circle(screen, color, (x, h // 2), 40)\n    x += w // 4"), game=True),
    ], drills=[
        quiz("What does enemies.items() give you in a for loop?", ["Only the keys", "Each key and its value", "A number"], 1, "for name, color in enemies.items() unpacks both."),
    ], project=True, seconds=120),
]))

LEVELS.append(level(10, "Collide!", "Things that touch.", [
    lesson("L10-1", "Boxes that touch", 40, [
        info("Rects", "A Rect is a box: x, y, width, height. a.colliderect(b) is True when two boxes overlap.", "📦"),
        code("Move the enemy to x=40 so it touches the hero.", 'import pygame\n\nhero = pygame.Rect(0, 0, 50, 50)\nenemy = pygame.Rect(200, 0, 50, 50)\nprint(hero.colliderect(enemy))',
             solution='import pygame\n\nhero = pygame.Rect(0, 0, 50, 50)\nenemy = pygame.Rect(40, 0, 50, 50)\nprint(hero.colliderect(enemy))', expect="True"),
    ], drills=[
        P('import pygame\na = pygame.Rect(0, 0, 10, 10)\nb = pygame.Rect(5, 5, 10, 10)\nprint(a.colliderect(b))', ["False", "None"]),
        P('import pygame\na = pygame.Rect(0, 0, 10, 10)\nb = pygame.Rect(50, 50, 10, 10)\nprint(a.colliderect(b))', ["True", "None"]),
        fill("Check for a touch.", 'import pygame\nhero = pygame.Rect(0, 0, 50, 50)\nenemy = pygame.Rect(10, 10, 50, 50)\nprint(hero.___(enemy))', ["colliderect"], ["touch", "hit"]),
    ]),
    lesson("L10-2", "Coin pickup", 60, [
        info("Mini-project", "When the hero touches the coin, count it and move the coin somewhere new.", "🪙"),
        code("Run it. Collect coins. Make the coins smaller to make it harder.",
             game("import random\n\nx, y = w / 2, h / 2\nhero = pygame.Rect(0, 0, 60, 60)\ncoin = pygame.Rect(w // 2 + 200, h // 2, 30, 30)\ncollected = 0",
                  "mx, my = pygame.mouse.get_pos()\nx += (mx - x) * 0.15\ny += (my - y) * 0.15\nhero.center = (int(x), int(y))\nif hero.colliderect(coin):\n    collected += 1\n    coin.center = (random.randint(60, w - 60), random.randint(60, h - 60))\nscreen.fill((16, 24, 32))\npygame.draw.rect(screen, (60, 220, 120), hero)\npygame.draw.circle(screen, (255, 200, 60), coin.center, 15)\nfor i in range(min(collected, 20)):\n    pygame.draw.rect(screen, (255, 200, 60), (20 + i * 26, 20, 20, 20))"), game=True),
    ], drills=[
        recall("Type the touch check.", 'if hero.colliderect(coin):\n    collected += 1'),
        order("Collect and respawn.", ['if hero.colliderect(coin):', '    collected += 1', '    coin.center = (200, 200)']),
    ], project=True, seconds=120),
    lesson("L10-3", "Glitch Garden v0.1", 90, [
        info("Mini-project", "Your first real game. Collect coins, dodge the glitch bug. If it touches you, your coins reset.", "🐛"),
        code("Play it! Then change the glitch's speed, size or colour.",
             game("import random\n\nx, y = w / 2, h / 2\nhero = pygame.Rect(0, 0, 60, 60)\ncoin = pygame.Rect(w // 2 + 200, h // 2, 30, 30)\nglitch = pygame.Rect(100, 100, 50, 50)\ngx, gy = 6, 4\ncollected = 0",
                  "mx, my = pygame.mouse.get_pos()\nx += (mx - x) * 0.15\ny += (my - y) * 0.15\nhero.center = (int(x), int(y))\nglitch.x += gx\nglitch.y += gy\nif glitch.left < 0 or glitch.right > w:\n    gx = -gx\nif glitch.top < 0 or glitch.bottom > h:\n    gy = -gy\nif hero.colliderect(coin):\n    collected += 1\n    coin.center = (random.randint(60, w - 60), random.randint(60, h - 60))\nif hero.colliderect(glitch):\n    collected = 0\nscreen.fill((16, 24, 32))\npygame.draw.rect(screen, (60, 220, 120), hero)\npygame.draw.circle(screen, (255, 200, 60), coin.center, 15)\npygame.draw.rect(screen, (255, 80, 120), glitch)\nfor i in range(min(collected, 20)):\n    pygame.draw.rect(screen, (255, 200, 60), (20 + i * 26, 20, 20, 20))"), game=True),
    ], drills=[
        quiz("What does collected = 0 do when the glitch touches you?", ["Ends the game", "Resets your coin count", "Makes the glitch faster"], 1, "Setting a variable back to 0 is how you reset it."),
    ], project=True, seconds=150, ),
], boss_xp=90))
