"""Run lesson/IDE code in-process with captured output, fake input(), and a hard timeout."""
import os
import builtins
import ctypes
import io
import json
import sys
import threading
import traceback
os.environ.setdefault("PYGAME_HIDE_SUPPORT_PROMPT", "1")
sys.dont_write_bytecode = True  # edited user modules must be re-read, not served from stale .pyc

from friendly import explain

MAX_CHARS = 60000


class _Timeout(BaseException):
    pass


class _Cap(io.StringIO):
    def write(self, s):
        if self.tell() > MAX_CHARS:
            raise _Timeout()
        return super().write(s)


def _forget_modules(cwd):
    """Drop modules imported from the lesson folder so edited files are re-read next run."""
    import importlib
    importlib.invalidate_caches()
    if cwd in sys.path:
        sys.path.remove(cwd)
    for name, mod in list(sys.modules.items()):
        f = getattr(mod, "__file__", None)
        if f and f.startswith(cwd):
            del sys.modules[name]


def run_code(code, inputs_json, timeout, cwd=""):
    inputs = list(json.loads(inputs_json))
    out = _Cap()
    res = {"ok": True, "error": None}

    def fake_input(prompt=""):
        out.write(str(prompt))
        v = inputs.pop(0) if inputs else ""
        out.write(v + "\n")
        return v

    def target():
        if cwd:
            os.chdir(cwd)
            sys.path.insert(0, cwd)
        env = {"__name__": "__main__", "__builtins__": dict(vars(builtins))}
        env["__builtins__"]["input"] = fake_input
        try:
            exec(compile(code, "<lesson>", "exec"), env)
        except BaseException as e:  # noqa: BLE001 - we report everything
            res["ok"] = False
            res["error"] = explain(type(e), e, e.__traceback__, code,
                                   raw="".join(traceback.format_exception_only(type(e), e)).strip())

    # Syntax errors are reported without running anything.
    try:
        compile(code, "<lesson>", "exec")
    except SyntaxError as e:
        err = explain(type(e), e, None, code, raw=f"{type(e).__name__}: {e}")
        return json.dumps({"ok": False, "stdout": "", "error": err})

    old_out, old_err = sys.stdout, sys.stderr
    sys.stdout = sys.stderr = out
    try:
        t = threading.Thread(target=target, daemon=True)
        t.start()
        t.join(timeout)
        if t.is_alive():
            ctypes.pythonapi.PyThreadState_SetAsyncExc(ctypes.c_ulong(t.ident), ctypes.py_object(_Timeout))
            t.join(1.0)
    finally:
        sys.stdout, sys.stderr = old_out, old_err
    if cwd:
        _forget_modules(cwd)
    return json.dumps({"ok": res["ok"], "stdout": out.getvalue()[:MAX_CHARS], "error": res["error"]})
