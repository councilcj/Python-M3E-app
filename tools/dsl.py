"""Authoring helpers for curriculum.json. Predict answers are computed by running the code."""
import json
import os
import sys
import tempfile
import textwrap
import zlib

os.environ["PYGAME_HIDE_SUPPORT_PROMPT"] = "1"
sys.path.insert(0, os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "python"))
import runner  # noqa: E402


def info(title, body, emoji="✨"):
    assert body.count(". ") + body.count("! ") + body.count("? ") <= 2, f"info too long: {title}"
    return {"t": "info", "title": title, "body": body, "emoji": emoji}


def flip(front, back):
    return {"t": "flip", "front": front, "back": back}


def quiz(q, opts, ans, why):
    return {"t": "quiz", "q": q, "opts": opts, "ans": ans, "why": why}


def code(prompt, starter, solution=None, expect=None, exact=None, forbid=None, hint="Peek at the example above, then change one thing.",
         inputs=None, game=False, files=None):
    d = {"t": "code", "prompt": prompt, "starter": starter, "hint": hint, "game": game}
    if solution is not None:
        d["solution"] = solution
    if expect is not None:
        d["expect"] = expect
    if exact is not None:
        d["exact"] = exact
    if forbid is not None:
        d["forbid"] = forbid
    if files:
        d["files"] = files
    if inputs:
        d["inputs"] = inputs
    return d


def run(src, timeout=3.0, files=None, inputs=None):
    """Runs code in a fresh temp folder (like the app's lesson sandbox), with optional extra files."""
    d = tempfile.mkdtemp(prefix="lesson_")
    for name, text in (files or {}).items():
        os.makedirs(os.path.dirname(os.path.join(d, name)) or d, exist_ok=True)
        with open(os.path.join(d, name), "w") as f:
            f.write(text)
    return json.loads(runner.run_code(src, json.dumps(inputs or []), timeout, d))


def P(src, wrong, why="", files=None):
    """Predict-the-output: correct option is the REAL output; position is deterministic."""
    r = run(src, files=files)
    assert r["ok"], f"predict code failed: {src!r} {r['error']}"
    good = r["stdout"].strip()
    assert good not in wrong, f"wrong option equals answer for {src!r}"
    opts = list(wrong)
    pos = zlib.crc32(src.encode()) % (len(opts) + 1)
    opts.insert(pos, good)
    d = {"t": "predict", "code": src, "opts": opts, "ans": pos, "why": why or "Run it and see: that's what Python prints."}
    if files:
        d["files"] = files
    return d


def fill(prompt, src, blanks, extra=(), files=None):
    assert src.count("___") == len(blanks), f"blank count mismatch: {src!r}"
    d = {"t": "fill", "prompt": prompt, "code": src, "blanks": list(blanks), "extra": list(extra)}
    if files:
        d["files"] = files
    return d


def order(prompt, lines):
    return {"t": "order", "prompt": prompt, "lines": list(lines)}


def bug(prompt, lines, bad, why, err=False):
    return {"t": "bug", "prompt": prompt, "lines": list(lines), "bad": bad, "why": why, "err": err}


def recall(prompt, src):
    return {"t": "recall", "prompt": prompt, "code": src}


def lesson(id, title, xp, steps, drills=(), project=False, seconds=90):
    return {"id": id, "title": title, "xp": xp, "steps": list(steps), "drills": list(drills),
            "project": project, "seconds": seconds}


def level(n, name, blurb, lessons, boss_xp=60):
    return {"n": n, "name": name, "blurb": blurb, "lessons": list(lessons), "bossXp": boss_xp}


def game(setup, body, events=""):
    """Standard pygame skeleton so every lesson game looks familiar."""
    def ind(s, n):
        s = textwrap.dedent(s).strip("\n")
        return "\n".join((" " * n + l) if l.strip() else l for l in s.split("\n")) if s else ""
    out = ("import pygame\n\npygame.init()\nscreen = pygame.display.set_mode((0, 0))\n"
           "w, h = screen.get_size()\nclock = pygame.time.Clock()\n\n")
    if setup.strip():
        out += textwrap.dedent(setup).strip("\n") + "\n\n"
    out += ("running = True\nwhile running:\n    for event in pygame.event.get():\n"
            "        if event.type == pygame.QUIT:\n            running = False\n")
    if events.strip():
        out += ind(events, 8) + "\n"
    out += ind(body, 4) + "\n"
    out += "    pygame.display.flip()\n    clock.tick(60)\n\npygame.quit()\n"
    return out
