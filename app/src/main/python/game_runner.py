"""Entry point for GameActivity (runs on SDL's thread). Runs a user script, or a built-in demo."""
import os
import runpy
import sys
import time
import traceback

os.environ.setdefault("PYGAME_HIDE_SUPPORT_PROMPT", "1")
sys.dont_write_bytecode = True  # edited user modules must be re-read, not served from stale .pyc


def demo():
    import pygame
    pygame.init()
    screen = pygame.display.set_mode((0, 0))
    w, h = screen.get_size()
    start = time.monotonic()
    while time.monotonic() - start < 3.0:
        pygame.event.pump()
        screen.fill((20, 20, 30))
        pygame.draw.rect(screen, (255, 64, 160), (w // 4, h // 4, w // 2, h // 2))
        pygame.display.flip()
    pygame.quit()


def run(path=""):
    try:
        if path:
            folder = os.path.dirname(path)
            for name, mod in list(sys.modules.items()):
                f = getattr(mod, "__file__", None)
                if f and f.startswith(folder):
                    del sys.modules[name]
            os.chdir(folder)
            sys.path.insert(0, folder)
            runpy.run_path(path, run_name="__main__")
        else:
            demo()
        print("GAME_RESULT: OK", flush=True)
    except SystemExit:
        print("GAME_RESULT: OK (exit)", flush=True)
    except BaseException:
        print("GAME_RESULT: FAIL\n" + traceback.format_exc(), flush=True)
