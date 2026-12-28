from dsl import *

LEVELS = []

LEVELS.append(level(11, "Classes I", "Blueprints for things.", [
    lesson("L11-1", "Blueprints", 45, [
        info("Classes", "A class is a blueprint. Every object you make from it gets its own copy of the data.", "📐"),
        info("self and __init__", "__init__ runs when you create an object. self means 'this particular object'.", "🧬"),
        code("Create a second hero named Bo and print Bo's name.",
             'class Hero:\n    def __init__(self, name):\n        self.name = name\n        self.hp = 10\n\nada = Hero("Ada")\nprint(ada.name, ada.hp)',
             solution='class Hero:\n    def __init__(self, name):\n        self.name = name\n        self.hp = 10\n\nada = Hero("Ada")\nprint(ada.name, ada.hp)\nbo = Hero("Bo")\nprint(bo.name)', expect="Bo"),
    ], drills=[
        P('class Hero:\n    def __init__(self, name):\n        self.name = name\n\nada = Hero("Ada")\nprint(ada.name)', ["name", "Hero"]),
        fill("The special setup method.", 'class Hero:\n    def ___(self, name):\n        self.name = name\n\nada = Hero("Ada")\nprint(ada.name)', ["__init__"], ["__start__", "init"]),
        bug("Tap the line with the mistake.", ['class Hero:', '    def __init__(name):', '        self.name = name', 'ada = Hero("Ada")'], 1, "Methods need self as the first parameter.", err=True),
        order("Build the class.", ['class Hero:', '    def __init__(self, name):', '        self.name = name']),
    ]),
    lesson("L11-2", "Methods", 50, [
        info("Actions", "A method is a function inside a class. It can change the object through self.", "💥"),
        code("Write the heal method so this prints 12.",
             'class Hero:\n    def __init__(self, name):\n        self.name = name\n        self.hp = 10\n\n    def hit(self, dmg):\n        self.hp -= dmg\n\nada = Hero("Ada")\nada.hit(3)\nada.heal(5)\nprint(ada.hp)',
             solution='class Hero:\n    def __init__(self, name):\n        self.name = name\n        self.hp = 10\n\n    def hit(self, dmg):\n        self.hp -= dmg\n\n    def heal(self, amount):\n        self.hp += amount\n\nada = Hero("Ada")\nada.hit(3)\nada.heal(5)\nprint(ada.hp)', exact="12",
             hint="Copy hit, rename it heal, and use += instead."),
    ], drills=[
        P('class Hero:\n    def __init__(self):\n        self.hp = 10\n    def hit(self, d):\n        self.hp -= d\n\nh = Hero()\nh.hit(4)\nh.hit(1)\nprint(h.hp)', ["9", "6"]),
        recall("Type the hit method.", '    def hit(self, dmg):\n        self.hp -= dmg'),
    ]),
    lesson("L11-3", "Player class", 75, [
        info("Mini-project", "Move the hero's data and actions into a Player class. Same game, tidier code.", "🧍"),
        code("Run it. Then change the Player's radius or colour inside the class.",
             game("class Player:\n    def __init__(self, x, y):\n        self.x = x\n        self.y = y\n        self.r = 30\n\n    def follow(self, tx, ty):\n        self.x += (tx - self.x) * 0.15\n        self.y += (ty - self.y) * 0.15\n\n    def draw(self, surface):\n        pygame.draw.circle(surface, (60, 220, 120), (int(self.x), int(self.y)), self.r)\n\nplayer = Player(w / 2, h / 2)",
                  "mx, my = pygame.mouse.get_pos()\nscreen.fill((16, 24, 32))\nplayer.follow(mx, my)\nplayer.draw(screen)"), game=True),
    ], drills=[
        quiz("Inside a method, what does self.x mean?", ["A global variable", "This object's own x", "The class name"], 1, "self.x is the x stored in this particular object."),
    ], project=True, seconds=120),
]))

LEVELS.append(level(12, "Classes II", "Many enemies, one blueprint.", [
    lesson("L12-1", "Enemy swarm", 70, [
        info("Many objects", "One Enemy class can make as many enemies as you like. Keep them in a list.", "👾"),
        code("Run it and tap to spawn more enemies. Change the speeds.",
             game("class Enemy:\n    def __init__(self, x, y, speed):\n        self.x = x\n        self.y = y\n        self.speed = speed\n\n    def update(self):\n        self.x += self.speed\n        if self.x > w - 20 or self.x < 20:\n            self.speed = -self.speed\n\n    def draw(self):\n        pygame.draw.circle(screen, (255, 80, 120), (int(self.x), int(self.y)), 20)\n\nenemies = [Enemy(100, h // 4, 4), Enemy(300, h // 2, -6), Enemy(500, h * 3 // 4, 8)]",
                  "screen.fill((12, 12, 28))\nfor enemy in enemies:\n    enemy.update()\n    enemy.draw()",
                  events="if event.type == pygame.MOUSEBUTTONDOWN:\n    enemies.append(Enemy(event.pos[0], event.pos[1], 5))"), game=True),
    ], drills=[
        P('class E:\n    def __init__(self, n):\n        self.n = n\n\nlist_ = [E(1), E(2), E(3)]\nprint(len(list_))', ["1", "6"]),
        recall("Type the loop that updates every enemy.", 'for enemy in enemies:\n    enemy.update()'),
    ], seconds=120),
    lesson("L12-2", "Family trees", 45, [
        info("Inheritance", "class Slime(Enemy) means a Slime gets everything an Enemy has. It can replace parts with its own.", "🌳"),
        code("Make the Bat squeak. Give it its own speak method.",
             'class Enemy:\n    def speak(self):\n        print("Grr")\n\nclass Slime(Enemy):\n    def speak(self):\n        print("Blorp")\n\nclass Bat(Enemy):\n    pass\n\nfor e in [Slime(), Bat()]:\n    e.speak()',
             solution='class Enemy:\n    def speak(self):\n        print("Grr")\n\nclass Slime(Enemy):\n    def speak(self):\n        print("Blorp")\n\nclass Bat(Enemy):\n    def speak(self):\n        print("Squeak")\n\nfor e in [Slime(), Bat()]:\n    e.speak()', expect="Squeak"),
    ], drills=[
        P('class Enemy:\n    def speak(self):\n        print("Grr")\nclass Slime(Enemy):\n    pass\nSlime().speak()', ["Slime", "Nothing"]),
        fill("Inherit from Enemy.", 'class Enemy:\n    pass\n\nclass Bat(___):\n    pass', ["Enemy"], ["Bat", "object"]),
    ]),
    lesson("L12-3", "Chasers", 80, [
        info("Mini-project", "Give enemies a brain: each frame they move a little toward the hero.", "🏃"),
        code("Survive! Change the chasers' speeds to tune the difficulty.",
             game("class Chaser:\n    def __init__(self, x, y, speed):\n        self.x = x\n        self.y = y\n        self.speed = speed\n\n    def chase(self, tx, ty):\n        dx = tx - self.x\n        dy = ty - self.y\n        dist = max(1, (dx * dx + dy * dy) ** 0.5)\n        self.x += dx / dist * self.speed\n        self.y += dy / dist * self.speed\n\nchasers = [Chaser(50, 50, 2.5), Chaser(w - 50, 80, 3.2), Chaser(w / 2, h - 40, 2)]\nx, y = w / 2, h / 2\ncaught = 0",
                  "mx, my = pygame.mouse.get_pos()\nx += (mx - x) * 0.2\ny += (my - y) * 0.2\nscreen.fill((16, 24, 32))\nfor c in chasers:\n    c.chase(x, y)\n    pygame.draw.circle(screen, (255, 80, 120), (int(c.x), int(c.y)), 22)\n    if abs(c.x - x) < 40 and abs(c.y - y) < 40:\n        caught += 1\n        c.x, c.y = 30, 30\npygame.draw.circle(screen, (60, 220, 120), (int(x), int(y)), 28)\nfor i in range(min(caught, 20)):\n    pygame.draw.rect(screen, (255, 80, 120), (20 + i * 26, 20, 20, 20))"), game=True),
    ], drills=[
        quiz("Why use max(1, dist)?", ["To go faster", "To never divide by zero", "To make it bigger"], 1, "If an enemy is exactly on the hero the distance is 0, and dividing by 0 would crash."),
    ], project=True, seconds=150),
]))

LEVELS.append(level(13, "Sprites", "Pygame's toolbox for game objects.", [
    lesson("L13-1", "Sprites and groups", 60, [
        info("Sprite", "A Sprite has an image and a rect. A Group holds many sprites and draws them all at once.", "🖼️"),
        code("Run it. Change the number of coins (the 6 in range(1, 6)).",
             game("class Coin(pygame.sprite.Sprite):\n    def __init__(self, x, y):\n        super().__init__()\n        self.image = pygame.Surface((30, 30))\n        self.image.fill((255, 200, 60))\n        self.rect = self.image.get_rect(center=(x, y))\n\ncoins = pygame.sprite.Group()\nfor i in range(1, 6):\n    coins.add(Coin(w // 6 * i, h // 2))",
                  "screen.fill((16, 24, 32))\ncoins.draw(screen)"), game=True),
    ], drills=[
        quiz("What does coins.draw(screen) do?", ["Draws one coin", "Draws every sprite in the group", "Makes a new coin"], 1, "A group draws all of its sprites with a single call."),
        fill("Add a sprite to the group.", 'coins = pygame.sprite.Group()\ncoins.___(Coin(100, 100))', ["add"], ["append", "push"]),
    ], seconds=120),
    lesson("L13-2", "Eat the coins", 70, [
        info("spritecollide", "pygame.sprite.spritecollide(player, coins, True) finds every coin touching the player and removes them.", "😋"),
        code("Run it and eat all the coins. They come back when you finish!",
             game("class Coin(pygame.sprite.Sprite):\n    def __init__(self, x, y):\n        super().__init__()\n        self.image = pygame.Surface((30, 30))\n        self.image.fill((255, 200, 60))\n        self.rect = self.image.get_rect(center=(x, y))\n\nclass Player(pygame.sprite.Sprite):\n    def __init__(self):\n        super().__init__()\n        self.image = pygame.Surface((56, 56))\n        self.image.fill((60, 220, 120))\n        self.rect = self.image.get_rect(center=(w // 2, h // 2))\n\nplayer = Player()\nplayers = pygame.sprite.Group(player)\ncoins = pygame.sprite.Group()\nfor i in range(1, 9):\n    coins.add(Coin(w // 9 * i, h // 3 + (i % 3) * 120))\ncollected = 0",
                  "player.rect.center = pygame.mouse.get_pos()\nhits = pygame.sprite.spritecollide(player, coins, True)\ncollected += len(hits)\nif len(coins) == 0:\n    for i in range(1, 9):\n        coins.add(Coin(w // 9 * i, h // 3 + (i % 3) * 120))\nscreen.fill((16, 24, 32))\ncoins.draw(screen)\nplayers.draw(screen)\nfor i in range(min(collected, 20)):\n    pygame.draw.rect(screen, (255, 200, 60), (20 + i * 26, 20, 20, 20))"), game=True),
    ], drills=[
        P('hits = [1, 2, 3]\nprint(len(hits))', ["1", "3 hits"]),
        recall("Type the line that eats the coins.", 'hits = pygame.sprite.spritecollide(player, coins, True)'),
    ], project=True, seconds=150),
    lesson("L13-3", "Shoot the glitches", 100, [
        info("Mini-project", "Tap to fire a bullet sprite upward. groupcollide removes both a bullet and the glitch it hits.", "🔫"),
        code("Shoot all the glitches. Then make the bullets faster.",
             game("class Bullet(pygame.sprite.Sprite):\n    def __init__(self, x, y):\n        super().__init__()\n        self.image = pygame.Surface((8, 22))\n        self.image.fill((255, 255, 255))\n        self.rect = self.image.get_rect(center=(x, y))\n\n    def update(self):\n        self.rect.y -= 14\n        if self.rect.bottom < 0:\n            self.kill()\n\nclass Glitch(pygame.sprite.Sprite):\n    def __init__(self, x, y):\n        super().__init__()\n        self.image = pygame.Surface((46, 46))\n        self.image.fill((255, 80, 120))\n        self.rect = self.image.get_rect(center=(x, y))\n\nbullets = pygame.sprite.Group()\nglitches = pygame.sprite.Group()\nfor i in range(1, 7):\n    glitches.add(Glitch(w // 7 * i, h // 5))\nplayer_x = w // 2\nkills = 0",
                  "mx, my = pygame.mouse.get_pos()\nplayer_x += (mx - player_x) * 0.2\nbullets.update()\nkills += len(pygame.sprite.groupcollide(bullets, glitches, True, True))\nscreen.fill((12, 12, 28))\nglitches.draw(screen)\nbullets.draw(screen)\npygame.draw.rect(screen, (60, 220, 120), (int(player_x) - 28, h - 70, 56, 40))\nfor i in range(min(kills, 20)):\n    pygame.draw.rect(screen, (255, 80, 120), (20 + i * 26, 20, 20, 20))",
                  events="if event.type == pygame.MOUSEBUTTONDOWN:\n    bullets.add(Bullet(int(player_x), h - 80))"), game=True),
    ], drills=[
        quiz("What does self.kill() do inside a Sprite?", ["Ends the game", "Removes it from all groups", "Hides the window"], 1, "kill() takes the sprite out of every group it belongs to."),
    ], project=True, seconds=160),
], boss_xp=100))

LEVELS.append(level(14, "Polish", "Make it feel like a real game.", [
    lesson("L14-1", "Health bar", 70, [
        info("Show the danger", "A bar whose width is health / max shows how close you are to losing. Add a short cooldown so one touch doesn't hurt five times.", "❤️"),
        code("Play it. Make the health bar longer or give yourself more health.",
             game("x, y = w / 2, h / 2\nhero = pygame.Rect(0, 0, 60, 60)\nenemy = pygame.Rect(100, 200, 60, 60)\ndx, dy = 6, 4\nhealth = 5\nhit_timer = 0",
                  "mx, my = pygame.mouse.get_pos()\nx += (mx - x) * 0.15\ny += (my - y) * 0.15\nhero.center = (int(x), int(y))\nenemy.x += dx\nenemy.y += dy\nif enemy.left < 0 or enemy.right > w:\n    dx = -dx\nif enemy.top < 0 or enemy.bottom > h:\n    dy = -dy\nif hero.colliderect(enemy) and hit_timer == 0:\n    health -= 1\n    hit_timer = 60\nif hit_timer > 0:\n    hit_timer -= 1\nif health <= 0:\n    health = 5\nscreen.fill((16, 24, 32))\npygame.draw.rect(screen, (60, 220, 120), hero)\npygame.draw.rect(screen, (255, 80, 120), enemy)\npygame.draw.rect(screen, (60, 60, 70), (20, 20, 300, 24))\npygame.draw.rect(screen, (255, 80, 80), (20, 20, 300 * health / 5, 24))"), game=True),
    ], drills=[
        P('health = 3\nmax_health = 5\nprint(300 * health / max_health)', ["180", "900"]),
        order("Cooldown logic.", ['if hit_timer > 0:', '    hit_timer -= 1']),
    ], seconds=150),
    lesson("L14-2", "Game over", 80, [
        info("States", "A variable like state can be 'play' or 'over'. Your code does different things in each state.", "🚦"),
        code("Get hit 3 times to see Game Over. Tap to restart.",
             game("x, y = w / 2, h / 2\nhero = pygame.Rect(0, 0, 60, 60)\nenemy = pygame.Rect(100, 200, 60, 60)\ndx, dy = 6, 4\nhealth = 3\nhit_timer = 0\nstate = \"play\"",
                  "if state == \"play\":\n    mx, my = pygame.mouse.get_pos()\n    x += (mx - x) * 0.15\n    y += (my - y) * 0.15\n    hero.center = (int(x), int(y))\n    enemy.x += dx\n    enemy.y += dy\n    if enemy.left < 0 or enemy.right > w:\n        dx = -dx\n    if enemy.top < 0 or enemy.bottom > h:\n        dy = -dy\n    if hero.colliderect(enemy) and hit_timer == 0:\n        health -= 1\n        hit_timer = 60\n    if hit_timer > 0:\n        hit_timer -= 1\n    if health <= 0:\n        state = \"over\"\n    screen.fill((16, 24, 32))\n    pygame.draw.rect(screen, (60, 220, 120), hero)\n    pygame.draw.rect(screen, (255, 80, 120), enemy)\n    for i in range(health):\n        pygame.draw.rect(screen, (255, 80, 80), (20 + i * 40, 20, 32, 24))\nelse:\n    screen.fill((90, 0, 20))\n    pygame.draw.rect(screen, (255, 255, 255), (w // 2 - 120, h // 2 - 20, 240, 40))",
                  events="if event.type == pygame.MOUSEBUTTONDOWN and state == \"over\":\n    state = \"play\"\n    health = 3"), game=True),
    ], drills=[
        P('state = "play"\nhealth = 0\nif health <= 0:\n    state = "over"\nprint(state)', ["play", "health"]),
        fill("Check the state.", 'state = "over"\nif state ___ "over":\n    print("restart?")', ["=="], ["=", "is not"]),
    ], seconds=150),
    lesson("L14-3", "Juice!", 80, [
        info("Game feel", "Tiny bursts of particles make pickups feel great. Each particle has a position, a speed and a life.", "✨"),
        info("One-line filter", "particles = [p for p in particles if p[4] > 0] keeps only the living ones. Copy it for now, we'll learn it later.", "🧹"),
        code("Collect coins and watch the sparks. Change how many particles spawn.",
             game("import random\n\nx, y = w / 2, h / 2\nhero = pygame.Rect(0, 0, 60, 60)\ncoin = pygame.Rect(w // 2 + 200, h // 2, 30, 30)\nparticles = []",
                  "mx, my = pygame.mouse.get_pos()\nx += (mx - x) * 0.15\ny += (my - y) * 0.15\nhero.center = (int(x), int(y))\nif hero.colliderect(coin):\n    for i in range(14):\n        particles.append([coin.centerx, coin.centery, random.uniform(-7, 7), random.uniform(-7, 7), 30])\n    coin.center = (random.randint(60, w - 60), random.randint(60, h - 60))\nfor p in particles:\n    p[0] += p[2]\n    p[1] += p[3]\n    p[4] -= 1\nparticles = [p for p in particles if p[4] > 0]\nscreen.fill((16, 24, 32))\npygame.draw.rect(screen, (60, 220, 120), hero)\npygame.draw.circle(screen, (255, 200, 60), coin.center, 15)\nfor p in particles:\n    pygame.draw.circle(screen, (255, 230, 120), (int(p[0]), int(p[1])), 2 + p[4] // 8)"), game=True),
    ], drills=[
        quiz("Why does each particle have a 'life' number?", ["So it can be removed when it runs out", "To make it blue", "To make the game faster"], 0, "Counting down life lets you delete old particles."),
    ], project=True, seconds=150),
]))

CAPSTONE = game(
    "import random\n\nx, y = w / 2, h / 2\nhero = pygame.Rect(0, 0, 56, 56)\ncoin = pygame.Rect(w // 2 + 200, h // 2, 30, 30)\n"
    "glitches = [pygame.Rect(80, 80, 44, 44), pygame.Rect(w - 160, 120, 44, 44), pygame.Rect(w // 2, h - 140, 44, 44)]\n"
    "speeds = [[5, 4], [-6, 3], [4, -5]]\nscore = 0\nhealth = 5\nhit_timer = 0\nstate = \"play\"",
    "if state == \"play\":\n    mx, my = pygame.mouse.get_pos()\n    x += (mx - x) * 0.15\n    y += (my - y) * 0.15\n    hero.center = (int(x), int(y))\n"
    "    for i in range(len(glitches)):\n        g = glitches[i]\n        g.x += speeds[i][0]\n        g.y += speeds[i][1]\n"
    "        if g.left < 0 or g.right > w:\n            speeds[i][0] = -speeds[i][0]\n        if g.top < 0 or g.bottom > h:\n            speeds[i][1] = -speeds[i][1]\n"
    "        if g.colliderect(hero) and hit_timer == 0:\n            health -= 1\n            hit_timer = 60\n"
    "    if hit_timer > 0:\n        hit_timer -= 1\n    if hero.colliderect(coin):\n        score += 1\n        coin.center = (random.randint(60, w - 60), random.randint(60, h - 60))\n"
    "    if health <= 0:\n        state = \"over\"\n    screen.fill((16, 24, 32))\n    pygame.draw.rect(screen, (60, 220, 120), hero)\n"
    "    pygame.draw.circle(screen, (255, 200, 60), coin.center, 15)\n    for g in glitches:\n        pygame.draw.rect(screen, (255, 80, 120), g)\n"
    "    for i in range(health):\n        pygame.draw.rect(screen, (255, 80, 80), (20 + i * 40, 20, 32, 24))\n"
    "    for i in range(min(score, 20)):\n        pygame.draw.rect(screen, (255, 200, 60), (20 + i * 26, 60, 20, 20))\n"
    "else:\n    screen.fill((90, 0, 20))\n    pygame.draw.rect(screen, (255, 255, 255), (w // 2 - 120, h // 2 - 20, 240, 40))",
    events="if event.type == pygame.MOUSEBUTTONDOWN and state == \"over\":\n    state = \"play\"\n    health = 5\n    score = 0")

LEVELS.append(level(15, "Your Game", "Ship something that's yours.", [
    lesson("L15-1", "Plan it", 60, [
        info("One goal, one risk, one reward", "Great small games are simple. The player wants one thing, something threatens it, and success feels good.", "🧭"),
        quiz("Which game idea is the best size for your first project?", ["An open world RPG with 50 quests", "Dodge glitches and collect coins", "A multiplayer battle royale"], 1, "Small and finished beats big and abandoned."),
        code("Write your plan as a dictionary. Fill in all three values.", 'plan = {"goal": "", "risk": "", "reward": ""}\nprint(plan)',
             solution='plan = {"goal": "collect gems", "risk": "lava", "reward": "new level"}\nprint(plan)', forbid="''", hint="Put words between the empty quotes."),
    ], drills=[
        P('plan = {"goal": "coins"}\nplan["risk"] = "glitch"\nprint(len(plan))', ["1", "3"]),
        quiz("What makes a first game finishable?", ["A huge map", "A small, clear goal", "Lots of menus"], 1, "Finishing small games is how you get good."),
    ], project=True),
    lesson("L15-2", "The full engine", 120, [
        info("Everything you learned", "This is a complete game: input, movement, bouncing, collisions, health, score and states. You know every line of it.", "🏗️"),
        code("Run it. Then change three things: a colour, a speed, and the starting health.", CAPSTONE, game=True),
    ], drills=[
        recall("Type the check that ends the game.", 'if health <= 0:\n    state = "over"'),
        order("Reset the game after Game Over.", ['if event.type == pygame.MOUSEBUTTONDOWN and state == "over":', '    state = "play"', '    health = 5', '    score = 0']),
        quiz("Which structure holds many enemies in order?", ["A list", "A single int", "A string"], 0, "A list holds many things in order."),
    ], project=True, seconds=180),
    lesson("L15-3", "Make it yours", 150, [
        info("Your turn", "Add one new rule to the engine. Maybe coins make you faster, or a fourth glitch appears at score 10.", "🚀"),
        flip("Variables · loops · if · functions · lists · dicts · classes · sprites", "You have all of these. You are a game developer."),
        code("Add your own rule, then run it. Anything counts!", CAPSTONE, game=True),
    ], drills=[
        quiz("Which keyword defines a function?", ["func", "def", "fn"], 1, "def, short for define."),
        quiz("What does == do?", ["Stores a value", "Compares two values", "Repeats code"], 1, "One = stores. Two == compares."),
    ], project=True, seconds=240),
], boss_xp=200))
