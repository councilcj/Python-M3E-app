import pygame

pygame.init()
screen = pygame.display.set_mode((0, 0))
w, h = screen.get_size()
clock = pygame.time.Clock()
font = pygame.font.Font(None, 64)
hero = pygame.image.load("assets/hero.png").convert_alpha()
hero = pygame.transform.scale(hero, (96, 96))

running = True
while running:
    for event in pygame.event.get():
        if event.type == pygame.QUIT:
            running = False
    screen.fill((16, 24, 32))
    screen.blit(hero, (w // 2 - 48, h // 2 - 48))
    text = font.render("Hello from PyDopamine!", True, (255, 200, 60))
    screen.blit(text, (w // 2 - text.get_width() // 2, h // 2 + 70))
    pygame.display.flip()
    clock.tick(60)

pygame.quit()
