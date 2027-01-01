#!/usr/bin/env python3
"""Assemble + validate the curriculum. Usage: python3 tools/build_curriculum.py  (needs: pip install pygame-ce)"""
import ast
import json
import math
import os
import sys
import tempfile
import types

os.environ.update(SDL_VIDEODRIVER="dummy", SDL_AUDIODRIVER="dummy", PYGAME_HIDE_SUPPORT_PROMPT="1")
sys.path.insert(0, os.path.dirname(__file__))
from dsl import run  # noqa: E402
from content import part1, part2, part3, part4, part5, part6, part7  # noqa: E402
import pygame  # noqa: E402

OUT = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "assets", "curriculum.json")
errors = []


def bad(where, msg):
    errors.append(f"{where}: {str(msg)[:300]}")


def is_game(src):
    return "pygame.display" in src or "pygame.mouse" in src


def run_game(src, frames, pinned=None, files=None):
    work = tempfile.mkdtemp(prefix="game_")
    for name, text in (files or {}).items():
        os.makedirs(os.path.dirname(os.path.join(work, name)) or work, exist_ok=True)
        open(os.path.join(work, name), "w").write(text)
    old_cwd = os.getcwd()
    os.chdir(work)
    sys.path.insert(0, work)
    orig = (pygame.display.set_mode, pygame.display.flip, pygame.mouse.get_pos, pygame.time.Clock, pygame.time.get_ticks)
    st = {"n": 0}

    def set_mode(*a, **k):
        return orig[0]((800, 480))

    def flip():
        orig[1]()
        st["n"] += 1
        if st["n"] % 70 == 10:
            pygame.event.post(pygame.event.Event(pygame.MOUSEBUTTONDOWN, pos=(130, 230), button=1))
        if st["n"] % 70 == 12:
            pygame.event.post(pygame.event.Event(pygame.MOUSEBUTTONUP, pos=(260, 230), button=1))
        if st["n"] % 70 == 40:
            pygame.event.post(pygame.event.Event(pygame.MOUSEBUTTONDOWN, pos=(400, 255), button=1))
        if st["n"] % 70 == 42:
            pygame.event.post(pygame.event.Event(pygame.MOUSEBUTTONUP, pos=(400, 255), button=1))
        if st["n"] % 70 == 20:
            pygame.event.post(pygame.event.Event(pygame.FINGERDOWN, touch_id=0, finger_id=1, x=0.3, y=0.5, dx=0.0, dy=0.0, pressure=1.0))
        if st["n"] % 70 == 24:
            pygame.event.post(pygame.event.Event(pygame.FINGERUP, touch_id=0, finger_id=1, x=0.3, y=0.5, dx=0.0, dy=0.0, pressure=0.0))
        if st["n"] % 70 == 30:
            pygame.event.post(pygame.event.Event(pygame.KEYDOWN, key=pygame.K_SPACE, mod=0, unicode=" ", scancode=44))
        if st["n"] % 70 == 33:
            pygame.event.post(pygame.event.Event(pygame.KEYUP, key=pygame.K_SPACE, mod=0, scancode=44))
        if st["n"] >= frames:
            pygame.event.post(pygame.event.Event(pygame.QUIT))

    def get_pos():
        if pinned:
            return pinned
        n = st["n"]
        return (400 + int(300 * math.sin(n / 9)), 240 + int(150 * math.cos(n / 6)))

    pygame.display.set_mode, pygame.display.flip, pygame.mouse.get_pos = set_mode, flip, get_pos
    pygame.time.Clock = lambda: types.SimpleNamespace(tick=lambda fps=0: 16, get_time=lambda: 16, get_fps=lambda: 60.0)
    pygame.time.get_ticks = lambda: st["n"] * 16
    try:
        exec(compile(src, "<game>", "exec"), {"__name__": "__main__"})
        return None
    except BaseException as e:  # noqa: BLE001
        return f"{type(e).__name__}: {e}"
    finally:
        pygame.display.set_mode, pygame.display.flip, pygame.mouse.get_pos, pygame.time.Clock, pygame.time.get_ticks = orig
        os.chdir(old_cwd)
        if work in sys.path:
            sys.path.remove(work)
        for n, m in list(sys.modules.items()):
            f = getattr(m, "__file__", None)
            if f and f.startswith(work):
                del sys.modules[n]
        try:
            pygame.quit()
        except Exception:
            pass


def check_game(where, src, files=None):
    for label, frames, pin in (("moving", 240, None), ("pinned", 420, (130, 230))):
        e = run_game(src, frames, pin, files)
        if e:
            bad(where, f"game crashed ({label}): {e}")
            return


def passes(step, out):
    if "forbid" in step and step["forbid"] in out["stdout"]:
        return False
    if "exact" in step:
        return out["stdout"].strip() == step["exact"]
    if "expect" in step:
        return step["expect"].lower() in out["stdout"].lower()
    return True


def validate_step(where, s, drill):
    t = s["t"]
    if t == "code":
        if s["game"]:
            check_game(where + " starter", s["starter"], s.get("files"))
            return
        if "solution" not in s:
            bad(where, "code step has no solution")
            return
        sol = run(s["solution"], files=s.get("files"), inputs=s.get("inputs"))
        if not sol["ok"] or not passes(s, sol):
            bad(where, f"solution fails: {sol['error'] and sol['error']['headline']} out={sol['stdout']!r}")
        st = run(s["starter"], files=s.get("files"), inputs=s.get("inputs"))
        if ("expect" in s or "exact" in s or "forbid" in s) and st["ok"] and passes(s, st):
            bad(where, "starter already passes")
    elif t == "predict":
        if len(set(s["opts"])) != len(s["opts"]):
            bad(where, "duplicate options")
        if run(s["code"], files=s.get("files"))["stdout"].strip() != s["opts"][s["ans"]]:
            bad(where, "predict answer mismatch")
    elif t == "quiz":
        if not (0 <= s["ans"] < len(s["opts"])):
            bad(where, "quiz ans out of range")
    elif t == "fill":
        src = s["code"]
        for b in s["blanks"]:
            src = src.replace("___", b, 1)
        try:
            ast.parse(src)
        except SyntaxError as e:
            bad(where, f"filled code has syntax error: {e}")
            return
        if not is_game(src) and not ("pygame." in src and "import pygame" not in src):
            r = run(src, files=s.get("files"))
            if not r["ok"]:
                bad(where, f"filled code fails: {r['error']['headline']}")
        elif "set_mode" not in src and "pygame.display" not in src:
            pass
    elif t == "order":
        src = "\n".join(s["lines"])
        try:
            ast.parse(src)
        except SyntaxError as e:
            bad(where, f"ordered lines have syntax error: {e}")
    elif t == "bug":
        src = "\n".join(s["lines"])
        if not (0 <= s["bad"] < len(s["lines"])):
            bad(where, "bad index out of range")
        if s["err"]:
            r = run(src, 0.5)
            if r["ok"]:
                bad(where, "bug marked err but code runs fine")
    elif t == "recall":
        import textwrap
        try:
            ast.parse(textwrap.dedent(s["code"]))
        except SyntaxError as e:
            bad(where, f"recall code has syntax error: {e}")
    elif t not in ("info", "flip"):
        bad(where, f"unknown step type {t}")
    if drill and t in ("code", "info", "flip"):
        bad(where, f"{t} is not allowed as a drill")


levels = part1.LEVELS + part2.LEVELS + part3.LEVELS + part4.LEVELS + part5.LEVELS + part6.LEVELS + part7.LEVELS
ids, total_xp, nsteps, ndrills = set(), 0, 0, 0
for lv in levels:
    pool = 0
    for ls in lv["lessons"]:
        if ls["id"] in ids:
            bad(ls["id"], "duplicate id")
        ids.add(ls["id"])
        total_xp += ls["xp"]
        for i, s in enumerate(ls["steps"]):
            nsteps += 1
            validate_step(f"{ls['id']} step {i} ({s['t']})", s, False)
        for i, s in enumerate(ls["drills"]):
            ndrills += 1
            pool += 1
            validate_step(f"{ls['id']} drill {i} ({s['t']})", s, True)
    if pool < 5:
        bad(f"level {lv['n']}", f"only {pool} drills for the boss fight (need 5+)")
    total_xp += lv["bossXp"]

if errors:
    print(f"{len(errors)} PROBLEM(S):")
    for e in errors:
        print(" -", e)
    sys.exit(1)

os.makedirs(os.path.dirname(OUT), exist_ok=True)
with open(OUT, "w", encoding="utf-8") as f:
    json.dump({"version": 2, "levels": levels}, f, ensure_ascii=False, separators=(",", ":"))
print(f"OK: {len(levels)} levels, {len(ids)} lessons, {nsteps} steps, {ndrills} drills, {total_xp} lesson+boss XP, "
      f"{os.path.getsize(OUT) // 1024} KB -> {os.path.relpath(OUT)}")
