from dsl import *

LEVELS = []

LEVELS.append(level(22, "Time and Motion", "Smooth movement on every phone, fast or slow.", [
    lesson("L22-1", "Delta time", 70, [
        info("Frame rate changes", "A fast phone runs more frames per second than a slow one. Multiply speed by dt (seconds since the last frame) so everyone moves the same distance.", "⏱️"),
        code("Run it. The ball moves 300 pixels per second. Change SPEED and watch the FPS counter.",
             game("font = pygame.font.Font(None, 44)\nSPEED = 300\nx = 0.0",
                  "dt = clock.get_time() / 1000\nx += SPEED * dt\nif x > w:\n    x = 0\nscreen.fill((12, 12, 28))\npygame.draw.circle(screen, (255, 120, 60), (int(x), h // 2), 30)\nfps = font.render(\"FPS \" + str(int(clock.get_fps())), True, (255, 255, 255))\nscreen.blit(fps, (20, 20))"), game=True),
    ], drills=[
        P('speed = 300\ndt = 0.5\nprint(speed * dt)', ["300", "0.5"]),
        quiz("Why multiply movement by dt?", ["So speed doesn't depend on frame rate", "To make the game faster", "To save memory"], 0, "dt makes movement per second, not per frame."),
        fill("Convert milliseconds to seconds.", 'ms = 16\ndt = ms / ___\nprint(dt)', ["1000"], ["100", "60"]),
        recall("Type the line that moves x by speed over time.", 'x += SPEED * dt'),
    ], seconds=150),
    lesson("L22-2", "Timers and cooldowns", 75, [
        info("get_ticks", "pygame.time.get_ticks() is the number of milliseconds since the game started. Compare it to the last time something happened to build timers.", "⏲️"),
        code("Enemies spawn every 800 ms. Change SPAWN_MS to make them come faster or slower.",
             game("import random\n\nSPAWN_MS = 800\nlast_spawn = 0\nenemies = []",
                  "now = pygame.time.get_ticks()\nif now - last_spawn > SPAWN_MS:\n    last_spawn = now\n    enemies.append([random.randint(40, w - 40), 0])\nfor e in enemies:\n    e[1] += 5\nenemies = [e for e in enemies if e[1] < h]\nscreen.fill((12, 12, 28))\nfor e in enemies:\n    pygame.draw.circle(screen, (255, 80, 120), (e[0], e[1]), 20)"), game=True),
    ], drills=[
        P('last = 1000\nnow = 1900\nprint(now - last > 800)', ["False", "900"]),
        order("A cooldown check.", ['now = pygame.time.get_ticks()', 'if now - last_shot > 300:', '    last_shot = now', '    shoot()']),
        quiz("What does get_ticks() return?", ["Milliseconds since the game started", "The frame number", "The FPS"], 0, "It's a clock in milliseconds."),
    ], project=True, seconds=150),
    lesson("L22-3", "Vectors", 75, [
        info("Vector2", "A Vector2 holds x and y together. v.length() is its size and v.normalize() shrinks it to length 1, which gives a pure direction.", "🧭"),
        code("Print the length of v.", 'from pygame.math import Vector2\n\nv = Vector2(3, 4)\nprint(v)',
             solution='from pygame.math import Vector2\n\nv = Vector2(3, 4)\nprint(v.length())', exact="5.0"),
        code("Run it: the orange ball moves straight toward your finger at a steady speed.",
             game("from pygame.math import Vector2\n\npos = Vector2(100, 100)\nSPEED = 4",
                  "target = Vector2(pygame.mouse.get_pos())\ndirection = target - pos\nif direction.length() > SPEED:\n    pos += direction.normalize() * SPEED\nscreen.fill((16, 24, 32))\npygame.draw.circle(screen, (255, 120, 60), (int(pos.x), int(pos.y)), 28)"), game=True),
    ], drills=[
        P('from pygame.math import Vector2\nprint(Vector2(1, 2) + Vector2(2, 3))', ["[1, 2, 2, 3]", "[3, 5, 0]"]),
        P('from pygame.math import Vector2\nprint(Vector2(0, 5).normalize())', ["[0, 5]", "[5, 0]"]),
        quiz("What does normalize() give you?", ["The same direction with length 1", "A random vector", "The vector's x value"], 0, "Great for 'move this way at speed S'."),
    ], seconds=150),
]))

LEVELS.append(level(23, "Controls Everywhere", "Touch on your phone, keys on a computer.", [
    lesson("L23-1", "Keyboard and touch together", 70, [
        info("get_pressed", "pygame.key.get_pressed() tells you which keys are held right now. Your exported Windows, Mac and Linux games need it, so support keys and touch.", "⌨️"),
        code("Run it. On a computer the arrow keys or WASD move the hero. On a phone, touch and hold.",
             game("x, y = w / 2, h / 2\nSPEED = 6",
                  "keys = pygame.key.get_pressed()\nif keys[pygame.K_LEFT] or keys[pygame.K_a]:\n    x -= SPEED\nif keys[pygame.K_RIGHT] or keys[pygame.K_d]:\n    x += SPEED\nif keys[pygame.K_UP] or keys[pygame.K_w]:\n    y -= SPEED\nif keys[pygame.K_DOWN] or keys[pygame.K_s]:\n    y += SPEED\nif pygame.mouse.get_pressed()[0]:\n    mx, my = pygame.mouse.get_pos()\n    x += (mx - x) * 0.1\n    y += (my - y) * 0.1\nscreen.fill((16, 24, 32))\npygame.draw.circle(screen, (60, 220, 120), (int(x), int(y)), 30)"), game=True),
    ], drills=[
        fill("Check the left arrow.", 'if keys[pygame.___]:\n    x -= 5', ["K_LEFT"], ["K_a", "LEFT"]),
        quiz("Why support both keys and touch?", ["Your game then works on every platform you export to", "Touch is faster", "pygame needs both"], 0, "Phones have no keyboard; computers often have no touchscreen."),
        quiz("What does get_pressed() tell you?", ["Which keys are held right now", "Which keys were pressed once", "The mouse position"], 0, "Use events for single presses and get_pressed for held keys."),
    ], seconds=150),
    lesson("L23-2", "On-screen buttons", 85, [
        info("Touch buttons", "A button is just a Rect. Use rect.collidepoint(x, y) with the touch position to see if it is being pressed.", "🔘"),
        code("Hold the left and right buttons to move the hero. Make the buttons bigger.",
             game("font = pygame.font.Font(None, 56)\nleft_btn = pygame.Rect(30, h - 150, 120, 120)\nright_btn = pygame.Rect(170, h - 150, 120, 120)\nx = w / 2\nhero = pygame.Rect(0, h - 120, 60, 60)",
                  "if pygame.mouse.get_pressed()[0]:\n    mx, my = pygame.mouse.get_pos()\n    if left_btn.collidepoint(mx, my):\n        x -= 8\n    if right_btn.collidepoint(mx, my):\n        x += 8\nx = max(0, min(x, w - 60))\nhero.x = int(x)\nscreen.fill((16, 24, 32))\npygame.draw.rect(screen, (60, 220, 120), hero)\npygame.draw.rect(screen, (70, 70, 90), left_btn)\npygame.draw.rect(screen, (70, 70, 90), right_btn)\nscreen.blit(font.render(\"<\", True, (255, 255, 255)), (left_btn.x + 40, left_btn.y + 40))\nscreen.blit(font.render(\">\", True, (255, 255, 255)), (right_btn.x + 40, right_btn.y + 40))"), game=True),
    ], drills=[
        P('import pygame\nbtn = pygame.Rect(0, 0, 100, 100)\nprint(btn.collidepoint(50, 50), btn.collidepoint(150, 50))', ["False False", "True True"]),
        recall("Type the check that sees if a touch is inside a button.", 'if left_btn.collidepoint(mx, my):\n    x -= 8'),
        quiz("What does collidepoint(x, y) answer?", ["Is this point inside the rect?", "How big is the rect?", "Where is the rect?"], 0, "It returns True or False."),
    ], project=True, seconds=160),
    lesson("L23-3", "Swipes and multi-touch", 95, [
        info("Touch events", "FINGERDOWN, FINGERMOTION and FINGERUP report every finger with x and y between 0 and 1. A swipe is just where a press started compared to where it ended.", "👆"),
        code("Swipe left or right to change lanes. The corner counter shows how many fingers are down.",
             game("font = pygame.font.Font(None, 48)\nlane = 1\nfingers = {}\nswipe_start = None",
                  "lane_w = w // 3\nscreen.fill((16, 24, 32))\nfor i in range(3):\n    pygame.draw.rect(screen, (30, 40, 56) if i % 2 == 0 else (24, 32, 46), (i * lane_w, 0, lane_w, h))\npygame.draw.circle(screen, (60, 220, 120), (lane * lane_w + lane_w // 2, h - 140), 40)\nscreen.blit(font.render(\"Touches: \" + str(len(fingers)), True, (255, 255, 255)), (20, 20))",
                  events="if event.type == pygame.FINGERDOWN:\n    fingers[event.finger_id] = (event.x * w, event.y * h)\nif event.type == pygame.FINGERUP:\n    fingers.pop(event.finger_id, None)\nif event.type == pygame.MOUSEBUTTONDOWN:\n    swipe_start = event.pos\nif event.type == pygame.MOUSEBUTTONUP and swipe_start:\n    dx = event.pos[0] - swipe_start[0]\n    if dx > 60:\n        lane = min(2, lane + 1)\n    elif dx < -60:\n        lane = max(0, lane - 1)\n    swipe_start = None"), game=True),
    ], drills=[
        P('lane = 1\ndx = 90\nif dx > 60:\n    lane = min(2, lane + 1)\nprint(lane)', ["1", "3"]),
        P('fingers = {}\nfingers[1] = (10, 20)\nfingers[2] = (30, 40)\nfingers.pop(1)\nprint(len(fingers))', ["2", "0"]),
        quiz("How do you detect a swipe?", ["Compare where the touch started and ended", "Count the frames", "Use the keyboard"], 0, "End position minus start position gives the swipe direction."),
    ], project=True, seconds=180),
], boss_xp=110))

LEVELS.append(level(24, "Animation", "Bring characters to life.", [
    lesson("L24-1", "Sprite sheets", 80, [
        info("Frames", "A sprite sheet is one image holding many frames. subsurface cuts one frame out, and get_ticks() // 150 picks which frame to show.", "🎞️"),
        code("The code draws its own 4-frame sheet, then cycles through it. Change 150 to make it faster or slower.",
             game("sheet = pygame.Surface((128, 32), pygame.SRCALPHA)\nfor i in range(4):\n    pygame.draw.circle(sheet, (255, 120, 60), (i * 32 + 16, 16), 6 + i * 3)\nframes = [sheet.subsurface((i * 32, 0, 32, 32)) for i in range(4)]",
                  "frame = (pygame.time.get_ticks() // 150) % 4\nimg = pygame.transform.scale(frames[frame], (160, 160))\nscreen.fill((16, 24, 32))\nscreen.blit(img, (w // 2 - 80, h // 2 - 80))"), game=True),
    ], drills=[
        P('print((1000 // 150) % 4)', ["6", "1"]),
        P('print((450 // 150) % 4)', ["0", "450"]),
        quiz("What does % 4 do to the frame number?", ["Wraps it back to 0 after 3", "Makes it 4 times bigger", "Divides by 4"], 0, "Modulo makes the frames loop."),
        fill("Cut one frame out of the sheet.", 'import pygame\nsheet = pygame.Surface((128, 32))\nframe = sheet.___((0, 0, 32, 32))\nprint(frame.get_size())', ["subsurface"], ["cut", "crop"]),
    ], project=True, seconds=150),
    lesson("L24-2", "An Animation class", 100, [
        info("Reusable animation", "Put the frame list and the timing in a class. Then any character can have its own animation, and flip turns it to face the other way.", "🚶"),
        code("Touch left or right of the character: it walks that way and turns around.",
             game("class Animation:\n    def __init__(self, frames, ms):\n        self.frames = frames\n        self.ms = ms\n\n    def image(self, now):\n        return self.frames[(now // self.ms) % len(self.frames)]\n\nsheet = pygame.Surface((128, 32), pygame.SRCALPHA)\nfor i in range(4):\n    pygame.draw.rect(sheet, (60, 220, 120), (i * 32 + 8, 4 + (i % 2) * 3, 16, 24))\n    pygame.draw.rect(sheet, (255, 255, 255), (i * 32 + 18, 8, 4, 4))\nframes = [pygame.transform.scale(sheet.subsurface((i * 32, 0, 32, 32)), (128, 128)) for i in range(4)]\nwalk = Animation(frames, 120)\nx = w / 2\nfacing_right = True",
                  "mx, my = pygame.mouse.get_pos()\nif pygame.mouse.get_pressed()[0]:\n    if mx > x + 10:\n        x += 5\n        facing_right = True\n    elif mx < x - 10:\n        x -= 5\n        facing_right = False\nimg = walk.image(pygame.time.get_ticks())\nif not facing_right:\n    img = pygame.transform.flip(img, True, False)\nscreen.fill((16, 24, 32))\nscreen.blit(img, (int(x) - 64, h // 2 - 64))"), game=True),
    ], drills=[
        P('frames = ["a", "b", "c"]\nprint(frames[(5) % len(frames)])', ["a", "b"]),
        quiz("Why make an Animation class?", ["Each character can reuse the same timing code", "pygame requires it", "It makes images smaller"], 0, "One class, many animated characters."),
        recall("Type the call that flips an image left-right.", 'img = pygame.transform.flip(img, True, False)'),
    ], project=True, seconds=180),
]))

LEVELS.append(level(25, "Tiles and Worlds", "Build levels from a map.", [
    lesson("L25-1", "Maps from text", 70, [
        info("Tile maps", "A level can be a list of strings: # for wall, . for floor. Loop over rows and columns to turn it into a world.", "🗺️"),
        code("Count the # walls in the map and print the total.", 'LEVEL = [\n    "#####",\n    "#..@#",\n    "#.#.#",\n    "#####",\n]\nprint(len(LEVEL))',
             solution='LEVEL = [\n    "#####",\n    "#..@#",\n    "#.#.#",\n    "#####",\n]\nwalls = 0\nfor row in LEVEL:\n    walls += row.count("#")\nprint(walls)', exact="15"),
        code("Run it. The map is drawn from text. Edit the # and . characters to redesign the level.",
             game("LEVEL = [\n    \"##############\",\n    \"#............#\",\n    \"#.####..####.#\",\n    \"#.#........#.#\",\n    \"#.#........#.#\",\n    \"#.####..####.#\",\n    \"#............#\",\n    \"##############\",\n]\nTILE = min(w // 14, h // 8)",
                  "screen.fill((12, 12, 28))\nfor r, row in enumerate(LEVEL):\n    for c, ch in enumerate(row):\n        rect = (c * TILE, r * TILE, TILE - 2, TILE - 2)\n        if ch == \"#\":\n            pygame.draw.rect(screen, (90, 90, 140), rect)\n        else:\n            pygame.draw.rect(screen, (24, 28, 44), rect)"), game=True),
    ], drills=[
        P('row = "#..#"\nprint(row.count("#"))', ["1", "4"]),
        P('for r, row in enumerate(["ab", "cd"]):\n    print(r, row[1])', ["0 a\n1 c", "ab\ncd"]),
        quiz("What do enumerate(LEVEL) and the nested loops give you?", ["The row and column of every tile", "The level's name", "Only the walls"], 0, "r is the row number, c is the column."),
        fill("Pixel position of a tile.", 'TILE = 40\nc = 3\nx = c * ___\nprint(x)', ["TILE"], ["40 + c", "c"]),
    ], seconds=180),
    lesson("L25-2", "Walls you can't walk through", 100, [
        info("Collision with walls", "Turn every # into a Rect. Move on one axis at a time, and if you hit a wall, undo that move. That lets you slide along walls.", "🧱"),
        code("Touch somewhere and the hero walks toward it, but can't pass through walls.",
             game("LEVEL = [\n    \"##############\",\n    \"#............#\",\n    \"#.####..####.#\",\n    \"#.#........#.#\",\n    \"#.#........#.#\",\n    \"#.####..####.#\",\n    \"#............#\",\n    \"##############\",\n]\nTILE = min(w // 14, h // 8)\nwalls = []\nfor r, row in enumerate(LEVEL):\n    for c, ch in enumerate(row):\n        if ch == \"#\":\n            walls.append(pygame.Rect(c * TILE, r * TILE, TILE, TILE))\nplayer = pygame.Rect(TILE * 1 + 4, TILE * 1 + 4, TILE - 12, TILE - 12)",
                  "mx, my = pygame.mouse.get_pos()\ndx = 0\ndy = 0\nif mx > player.centerx + 6:\n    dx = 4\nelif mx < player.centerx - 6:\n    dx = -4\nif my > player.centery + 6:\n    dy = 4\nelif my < player.centery - 6:\n    dy = -4\nplayer.x += dx\nfor wall in walls:\n    if player.colliderect(wall):\n        player.x -= dx\nplayer.y += dy\nfor wall in walls:\n    if player.colliderect(wall):\n        player.y -= dy\nscreen.fill((12, 12, 28))\nfor wall in walls:\n    pygame.draw.rect(screen, (90, 90, 140), wall)\npygame.draw.rect(screen, (60, 220, 120), player)"), game=True),
    ], drills=[
        quiz("Why move on x and y separately?", ["So you can slide along a wall instead of sticking", "It's faster", "pygame requires it"], 0, "Undoing only the blocked axis keeps the other one moving."),
        order("Move x, then undo if blocked.", ['player.x += dx', 'for wall in walls:', '    if player.colliderect(wall):', '        player.x -= dx']),
        recall("Type the line that builds a wall Rect from row r and column c.", 'walls.append(pygame.Rect(c * TILE, r * TILE, TILE, TILE))'),
    ], project=True, seconds=200),
    lesson("L25-3", "A scrolling camera", 110, [
        info("World vs screen", "The world can be bigger than the screen. Keep a camera_x that follows the player, and subtract it when you draw.", "🎥"),
        code("Touch and hold to run right or left through a wide world. The camera follows.",
             game("WORLD_W = w * 3\nplayer = pygame.Rect(200, h - 160, 50, 80)\ncamera_x = 0\ntrees = [pygame.Rect(i * 260 + 100, h - 300, 40, 140) for i in range(w * 3 // 260)]",
                  "if pygame.mouse.get_pressed()[0]:\n    mx, my = pygame.mouse.get_pos()\n    if mx > w // 2:\n        player.x += 8\n    else:\n        player.x -= 8\nplayer.x = max(0, min(player.x, WORLD_W - player.width))\ncamera_x = max(0, min(player.centerx - w // 2, WORLD_W - w))\nscreen.fill((20, 30, 60))\npygame.draw.rect(screen, (30, 90, 50), (0, h - 80, w, 80))\nfor t in trees:\n    pygame.draw.rect(screen, (40, 120, 70), (t.x - camera_x, t.y, t.width, t.height))\npygame.draw.rect(screen, (255, 200, 60), (player.x - camera_x, player.y, player.width, player.height))"), game=True),
    ], drills=[
        P('player_x = 1500\nw = 800\ncamera_x = player_x - w // 2\nprint(camera_x)', ["1500", "400"]),
        P('print(max(0, min(-50, 1000)))', ["-50", "1000"]),
        quiz("Why subtract camera_x when drawing?", ["To shift the world so the player stays on screen", "To make things bigger", "To change colours"], 0, "Moving the camera right moves everything left on screen."),
    ], project=True, seconds=200),
], boss_xp=120))

LEVELS.append(level(26, "Gravity", "Jump, fall and land on things.", [
    lesson("L26-1", "Falling and jumping", 80, [
        info("Gravity", "Each frame add a little to vy (vertical speed), then add vy to y. Jumping is just setting vy to a negative number.", "🪂"),
        code("Tap to jump. Change GRAVITY and JUMP to feel different worlds.",
             game("GRAVITY = 0.8\nJUMP = 18\nhero = pygame.Rect(w // 2, 0, 60, 60)\ny = 0.0\nvy = 0.0\nFLOOR = h - 100",
                  "vy += GRAVITY\ny += vy\nif y + hero.height >= FLOOR:\n    y = FLOOR - hero.height\n    vy = 0\nhero.y = int(y)\non_ground = y + hero.height >= FLOOR\nscreen.fill((16, 24, 32))\npygame.draw.rect(screen, (60, 80, 100), (0, FLOOR, w, h - FLOOR))\npygame.draw.rect(screen, (60, 220, 120), hero)",
                  events="if event.type == pygame.MOUSEBUTTONDOWN and on_ground:\n    vy = -JUMP"), game=True),
    ], drills=[
        P('vy = 0\nfor _ in range(3):\n    vy += 2\nprint(vy)', ["2", "3"]),
        P('y = 100\nvy = -10\ny += vy\nprint(y)', ["110", "-10"]),
        quiz("How do you make a jump?", ["Set vy to a negative number", "Add to gravity", "Set y to 0"], 0, "Negative vy moves up the screen."),
        fill("Gravity pulls vy down each frame.", 'GRAVITY = 1\nvy = 0\nvy ___ GRAVITY\nprint(vy)', ["+="], ["-=", "*="]),
    ], seconds=180),
    lesson("L26-2", "Platforms", 110, [
        info("Landing", "If you're falling (vy > 0) and your feet were above a platform last frame but are inside it now, put your feet on its top and stop falling.", "🧗"),
        code("Touch to jump and steer toward your finger. Land on the platforms.",
             game("GRAVITY = 0.8\nJUMP = 19\nhero = pygame.Rect(w // 2, 0, 50, 60)\nx = float(hero.x)\ny = 0.0\nvy = 0.0\non_ground = False\nplatforms = [pygame.Rect(0, h - 60, w, 60), pygame.Rect(w // 4, h - 260, 260, 24), pygame.Rect(w // 2, h - 420, 260, 24)]",
                  "mx, my = pygame.mouse.get_pos()\nx += (mx - hero.centerx) * 0.08\nx = max(0, min(x, w - hero.width))\nhero.x = int(x)\nvy += GRAVITY\ny += vy\nhero.y = int(y)\non_ground = False\nfor p in platforms:\n    if vy > 0 and hero.colliderect(p) and hero.bottom - vy <= p.top + 2:\n        hero.bottom = p.top\n        y = float(hero.y)\n        vy = 0\n        on_ground = True\nscreen.fill((16, 24, 32))\nfor p in platforms:\n    pygame.draw.rect(screen, (90, 110, 150), p)\npygame.draw.rect(screen, (60, 220, 120), hero)",
                  events="if event.type == pygame.MOUSEBUTTONDOWN and on_ground:\n    vy = -JUMP"), game=True),
    ], drills=[
        quiz("Why check vy > 0 when landing?", ["So jumping up through a platform doesn't snap you onto it", "To go faster", "It's required by pygame"], 0, "Only a falling player can land."),
        order("Land on a platform.", ['if vy > 0 and hero.colliderect(p):', '    hero.bottom = p.top', '    vy = 0', '    on_ground = True']),
        recall("Type the line that puts the hero's feet on the platform top.", 'hero.bottom = p.top'),
    ], project=True, seconds=200),
    lesson("L26-3", "Coins and spikes", 130, [
        info("Mini-project", "Put it together: platforms to jump between, coins to collect, spikes that reset you. This is a real platformer.", "🍄"),
        code("Collect all the coins without touching the red spikes. Make the level your own.",
             game("GRAVITY = 0.8\nJUMP = 19\nfont = pygame.font.Font(None, 48)\nhero = pygame.Rect(80, 0, 50, 60)\nx = float(hero.x)\ny = 0.0\nvy = 0.0\non_ground = False\nscore = 0\nplatforms = [pygame.Rect(0, h - 60, w, 60), pygame.Rect(w // 5, h - 240, 240, 24), pygame.Rect(w // 2, h - 380, 240, 24)]\ncoins = [pygame.Rect(w // 5 + 100, h - 290, 30, 30), pygame.Rect(w // 2 + 100, h - 430, 30, 30), pygame.Rect(w - 160, h - 110, 30, 30)]\nspikes = [pygame.Rect(w // 3, h - 100, 60, 40)]",
                  "mx, my = pygame.mouse.get_pos()\nx += (mx - hero.centerx) * 0.08\nx = max(0, min(x, w - hero.width))\nhero.x = int(x)\nvy += GRAVITY\ny += vy\nhero.y = int(y)\non_ground = False\nfor p in platforms:\n    if vy > 0 and hero.colliderect(p) and hero.bottom - vy <= p.top + 2:\n        hero.bottom = p.top\n        y = float(hero.y)\n        vy = 0\n        on_ground = True\nfor c in coins[:]:\n    if hero.colliderect(c):\n        coins.remove(c)\n        score += 1\nfor s in spikes:\n    if hero.colliderect(s):\n        x, y, vy = 80.0, 0.0, 0.0\n        score = 0\nscreen.fill((16, 24, 32))\nfor p in platforms:\n    pygame.draw.rect(screen, (90, 110, 150), p)\nfor c in coins:\n    pygame.draw.circle(screen, (255, 200, 60), c.center, 15)\nfor s in spikes:\n    pygame.draw.polygon(screen, (255, 80, 80), [(s.left, s.bottom), (s.centerx, s.top), (s.right, s.bottom)])\npygame.draw.rect(screen, (60, 220, 120), hero)\nscreen.blit(font.render(\"Coins: \" + str(score), True, (255, 255, 255)), (20, 20))",
                  events="if event.type == pygame.MOUSEBUTTONDOWN and on_ground:\n    vy = -JUMP"), game=True),
    ], drills=[
        P('coins = [1, 2, 3]\nfor c in coins[:]:\n    if c == 2:\n        coins.remove(c)\nprint(coins)', ["[1, 2, 3]", "[2]"]),
        quiz("Why loop over coins[:] when removing from coins?", ["Removing from a list while looping over it skips items; a copy is safe", "It's faster", "It sorts the list"], 0, "[:] makes a copy to loop over."),
        recall("Type the line that gives each spike its triangle.", 'pygame.draw.polygon(screen, (255, 80, 80), [(s.left, s.bottom), (s.centerx, s.top), (s.right, s.bottom)])'),
    ], project=True, seconds=240),
], boss_xp=140))
