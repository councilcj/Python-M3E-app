"""Milestone 0 smoke test: prove `import pygame` + SDL's Android video path work in-app.

Invoked from Kotlin (MainActivity.runPython -> main.run) on SDL's own thread.
stdout/stderr go to logcat under tag `python.stdout` / `python.stderr` (Chaquopy).
Success marker to grep for:  M0_RESULT: OK
"""
import time
import traceback

RUN_SECONDS = 3.0
RECT_COLOR = (255, 64, 160)
BG_COLOR = (20, 20, 30)


def run():
    try:
        import pygame

        print(f"M0: pygame {pygame.version.ver}, SDL {pygame.version.SDL}", flush=True)
        pygame.init()
        print(f"M0: SDL video driver = {pygame.display.get_driver()}", flush=True)

        screen = pygame.display.set_mode((0, 0))  # native window size
        width, height = screen.get_size()
        rect = pygame.Rect(width // 4, height // 4, width // 2, height // 2)
        clock = pygame.time.Clock()

        start = time.monotonic()
        frames = 0
        while time.monotonic() - start < RUN_SECONDS:
            pygame.event.pump()
            screen.fill(BG_COLOR)
            pygame.draw.rect(screen, RECT_COLOR, rect)
            pygame.display.flip()
            clock.tick(60)
            frames += 1

        print(f"M0_RESULT: OK frames={frames} size={width}x{height} "
              f"driver={pygame.display.get_driver()}", flush=True)
        pygame.quit()
    except BaseException:
        print("M0_RESULT: FAIL\n" + traceback.format_exc(), flush=True)
        raise
