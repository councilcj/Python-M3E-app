"""Root helpers for PyDopamine scripts. LOCKED until you unlock Root Mode in the app.

    import rootlib
    print(rootlib.getprop("ro.product.model"))
    rootlib.adb_wifi(True)          # adb over Wi-Fi on port 5555

Root can break your device. Dangerous commands (wiping, formatting, flashing) are blocked here.
"""
import re
import subprocess

UNLOCKED = False  # set to True by the app after you complete the unlock steps

_BLOCK = [
    (r"\brm\s+(-\w+\s+)*(/|/\*|/system\b|/vendor\b|/product\b|/data|/data/\*|/sdcard|/storage)(\s|$)", "deletes system or user data"),
    (r"\bdd\b[^|;]*\bof=/dev/", "writes raw to a device"),
    (r">\s*/dev/(block|mmcblk|sd[a-z]|nvme)", "writes raw to a device"),
    (r"\bmkfs(\.\w+)?\b|\bformat\b|\bwipe\b|\bblkdiscard\b", "formats or wipes storage"),
    (r"\bfastboot\b|\bflash_image\b|\bflashing\b|\bmagiskboot\b", "flashes partitions"),
    (r"\bchmod\s+(-\w+\s+)*[0-7]*7[0-7]*\s+/(\s|$)|\bchown\s+-R\s+\S+\s+/(\s|$)", "changes permissions on the whole system"),
    (r"\breboot\s+(bootloader|edl|download)\b", "reboots into the bootloader"),
    (r":\(\)\s*\{", "fork bomb"),
]


def check(cmd):
    """Return None if the command looks acceptable, else the reason it is blocked."""
    for pattern, why in _BLOCK:
        if re.search(pattern, cmd):
            return why
    return None


def run(cmd, timeout=15):
    """Run a command as root. Returns (returncode, stdout, stderr)."""
    if not UNLOCKED:
        raise PermissionError("Root Mode is locked. Open Workshop > Root in the app and unlock it first.")
    why = check(cmd)
    if why:
        raise PermissionError(f"Blocked for safety: this command {why}.")
    p = subprocess.run(["su", "-c", cmd], capture_output=True, text=True, timeout=timeout)
    return p.returncode, p.stdout, p.stderr


def sh(cmd, timeout=15):
    rc, out, err = run(cmd, timeout)
    return (out + err).strip()


def getprop(name):
    return sh(f"getprop {name}")


def read(path):
    return sh(f"cat '{path}'")


def battery():
    return sh("dumpsys battery")


def ip():
    out = sh("ip -f inet addr show wlan0")
    m = re.search(r"inet (\d+\.\d+\.\d+\.\d+)", out)
    return m.group(1) if m else None


def adb_wifi(enable=True, port=5555):
    """Turn ADB over Wi-Fi on/off. Returns 'ip:port' when enabled."""
    if enable:
        sh(f"setprop service.adb.tcp.port {int(port)}; stop adbd; start adbd")
        return f"{ip() or '<phone-ip>'}:{int(port)}"
    sh("setprop service.adb.tcp.port -1; stop adbd; start adbd")
    return None
