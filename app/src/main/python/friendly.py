"""Turn Python exceptions into short, kind, actionable explanations ("Friendly Errors")."""
import builtins
import difflib
import re


def _line_of(exc, tb):
    if isinstance(exc, SyntaxError) and exc.lineno:
        return exc.lineno
    line = 0
    while tb is not None:
        if tb.tb_frame.f_code.co_filename == "<lesson>":
            line = tb.tb_lineno
        tb = tb.tb_next
    return line


def _fix(kind, line, old="", new=""):
    return {"kind": kind, "line": line, "old": old, "new": new}


def _names(code):
    return set(re.findall(r"\b[A-Za-z_]\w*\b", code)) | set(dir(builtins))


def explain(exc_type, exc, tb, code, raw=""):
    line = _line_of(exc, tb)
    lines = code.split("\n")
    src = lines[line - 1] if 0 < line <= len(lines) else ""
    msg = str(exc)
    head, tip, fix = "Oops, something broke.", "Read the line shown and compare it to the lesson.", None

    if isinstance(exc, IndentationError):
        if "expected an indented block" in msg:
            head, tip = f"Line {line} needs to be indented.", "After a line ending in a colon, the next line starts with 4 spaces."
            fix = _fix("replace", line, src, "    " + src.lstrip()) if src.strip() else None
        elif "unexpected indent" in msg:
            head, tip = f"Line {line} has extra spaces at the start.", "Only lines inside an if/for/while are indented."
            fix = _fix("replace", line, src, src.lstrip())
        else:
            head, tip = f"The spacing on line {line} doesn't line up.", "Lines in the same block must start at the same column."
    elif isinstance(exc, SyntaxError):
        if "expected ':'" in msg:
            head, tip = f"You forgot a colon on line {line}.", "if, for, while and def lines must end with a colon."
            fix = _fix("append", line, "", ":")
        elif "was never closed" in msg:
            head, tip = "A bracket is still open.", "Every ( [ { needs a closing ) ] }. Check the line shown."
            ch = re.search(r"'(.)' was never closed", msg)
            closer = {"(": ")", "[": "]", "{": "}"}.get(ch.group(1)) if ch else None
            if closer:
                fix = _fix("append", line, "", closer)
        elif "unterminated string" in msg or "unterminated f-string" in msg:
            head, tip = f"A quote on line {line} was never closed.", "Text needs a quote at both ends."
            q = '"' if src.count('"') % 2 else "'"
            fix = _fix("append", line, "", q)
        elif "Maybe you meant '=='" in msg:
            head, tip = f"Use == to compare on line {line}.", "One = stores a value. Two == asks 'are these equal?'."
            fix = _fix("replace", line, " = ", " == ") if " = " in src else None
        elif "Missing parentheses in call to 'print'" in msg:
            head, tip = "print needs parentheses.", 'Write it like print("hi").'
        else:
            head, tip = f"Python couldn't read line {line}.", "Look for a missing quote, bracket, colon, or a typo."
    elif isinstance(exc, NameError):
        name = getattr(exc, "name", None) or ""
        close = difflib.get_close_matches(name, _names(code) - {name}, n=1, cutoff=0.6)
        head = f"I don't know what `{name}` is."
        if close:
            tip = f"Did you mean `{close[0]}`?"
            fix = _fix("replace", line, name, close[0])
        else:
            tip = "Create it first (name = value), or put quotes around it if it's text."
    elif isinstance(exc, ZeroDivisionError):
        head, tip = "You divided by zero.", "Computers can't do that. Check the number you divide by."
    elif isinstance(exc, IndexError):
        head, tip = "That list position doesn't exist.", "Lists start at 0, and the last item is len(list) - 1."
    elif isinstance(exc, KeyError):
        head, tip = f"No key {msg} in that dictionary.", "Check spelling, or use .get(key) to be safe."
    elif isinstance(exc, TypeError):
        if "can only concatenate str" in msg or "must be str" in msg:
            head, tip = "You mixed text and numbers.", "Use an f-string: f\"HP: {health}\", or str(number)."
        else:
            head, tip = "Those two things don't fit together.", "Check the types: text, whole numbers and lists don't always mix."
    elif isinstance(exc, ValueError):
        head, tip = "That value isn't allowed here.", "For int(...), the text must be digits only."
    elif isinstance(exc, AttributeError):
        head, tip = "That thing has no such part.", "Check spelling after the dot."
    elif isinstance(exc, ModuleNotFoundError):
        head, tip = f"No module named `{getattr(exc, 'name', '')}`.", "Check the import spelling."
    elif exc_type.__name__ == "_Timeout":
        head, tip = "Your code ran too long.", "A loop that never ends? Make sure something inside it changes."
    return {"line": line, "headline": head, "tip": tip, "fix": fix, "raw": raw}
