"""Interactive Python console for the Terminal tab (one persistent session)."""
import code
import contextlib
import ctypes
import io
import json
import os
import runpy
import sys
import threading

_console = None


def start(cwd=""):
    global _console
    if cwd:
        os.chdir(cwd)
        if cwd not in sys.path:
            sys.path.insert(0, cwd)
    _console = code.InteractiveConsole({"__name__": "__console__"})
    return "Python " + sys.version.split()[0]


def send(line, timeout=10.0):
    if _console is None:
        start()
    buf = io.StringIO()
    result = {"more": False}

    def target():
        with contextlib.redirect_stdout(buf), contextlib.redirect_stderr(buf):
            try:
                if line.startswith("%run "):
                    runpy.run_path(line[5:].strip(), run_name="__main__")
                else:
                    result["more"] = _console.push(line)
            except SystemExit:
                pass
            except BaseException as e:  # noqa: BLE001
                print(f"{type(e).__name__}: {e}")

    t = threading.Thread(target=target, daemon=True)
    t.start()
    t.join(timeout)
    if t.is_alive():
        ctypes.pythonapi.PyThreadState_SetAsyncExc(ctypes.c_ulong(t.ident), ctypes.py_object(KeyboardInterrupt))
        t.join(1.0)
        buf.write("\n[stopped: took longer than %ds]\n" % int(timeout))
        _console.resetbuffer()
        result["more"] = False
    return json.dumps({"out": buf.getvalue(), "more": result["more"]})
