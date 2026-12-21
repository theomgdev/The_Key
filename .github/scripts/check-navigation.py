"""Exercise real first-run controls on a fresh, disposable CI emulator before demo seeding."""
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
from pathlib import Path

lang, directory = sys.argv[1:]
out = Path(directory) / "navigation"
out.mkdir(exist_ok=True)
pkg = "com.cahitkarahan.thekey.debug"
activity = pkg + "/com.cahitkarahan.thekey.MainActivity"
tr = lang == "tr"
begin = "Başlayalım" if tr else "Let's begin"
back = "Geri" if tr else "Back"
forward = "Devam" if tr else "Continue"
finish = "Günüme başla" if tr else "Start my day"


def shell(*args):
    return subprocess.check_output(["adb", "shell", *map(str, args)], timeout=30)


def capture(name):
    (out / (name + ".png")).write_bytes(
        subprocess.check_output(["adb", "exec-out", "screencap", "-p"], timeout=20))


def visible(label, enabled=True):
    # Use actual visible bounds. A button below the fold must fail even if it exists.
    for _ in range(4):
        time.sleep(0.5)
        path = "/data/local/tmp/tk-navigation.xml"
        shell("rm", "-f", path)
        if b"dumped" not in shell("uiautomator", "dump", path):
            continue
        xml = shell("cat", path)
        (out / "last.xml").write_bytes(xml)
        for node in ET.fromstring(xml).iter("node"):
            if node.get("package") != pkg or label not in (node.get("text"), node.get("content-desc")):
                continue
            if node.get("enabled") != str(enabled).lower():
                continue
            x, y, r, b = map(int, re.findall(r"-?\d+", node.get("bounds")))
            if 0 <= x < r <= width and 0 <= y < b <= height:
                print("Visible:", label, node.get("bounds"), "enabled:", enabled, flush=True)
                return (x + r) // 2, (y + b) // 2
    raise AssertionError(f"Missing visible {label!r} with enabled={enabled}")


def tap(label):
    shell("input", "tap", *visible(label))


def swipe(reverse=False):
    time.sleep(0.7)
    x = width // 5 if reverse else width * 4 // 5
    y = height // 3
    shell("input", "swipe", x, y, width - x, y, 300)


def run():
    shell("am", "start", "-W", "-n", activity, "--es", "tk_lang", lang)
    visible(begin)
    capture("welcome")
    swipe()
    visible(forward, False)
    swipe()  # A swipe without a selected area must stay on step two.
    visible(forward, False)
    swipe(reverse=True)
    tap(begin)
    tap("Sağlık" if tr else "Health")
    tap("Para" if tr else "Money")
    tap(forward)
    for value in ("WalkGoal", "FirstWalk"):
        visible(forward, False)
        shell("input", "text", value)
        visible(forward)
        capture(value)
        if value == "WalkGoal":
            try:
                shell("settings", "put", "system", "font_scale", "2.0")
                time.sleep(2)
                visible(value)
                visible(forward)
                capture("large-text")
            finally:
                shell("settings", "put", "system", "font_scale", "1.0")
                time.sleep(2)
        tap(forward)
    visible(finish)
    swipe()  # No implicit save.
    tap(back)
    visible("FirstWalk")
    tap(forward)
    capture("preferences")
    tap(finish)
    visible("FirstWalk")
    shell("am", "force-stop", pkg)
    shell("am", "start", "-W", "-n", activity)
    visible("FirstWalk")
    tap("Hedefler" if tr else "Goals")
    visible("+ Para hedefi" if tr else "+ Money goal")
    capture("goals")
    tap("Bakış" if tr else "Review")
    tap("Haftalık değerlendirmeyi başlat" if tr else "Start weekly review")
    for step in range(1, 7):
        visible(f"Adım {step} / 6" if tr else f"Step {step} of 6")
        if step < 5:
            tap("İleri" if tr else "Next")
        elif step == 5:
            tap("Bitir" if tr else "Finish")
        else:
            tap("Tamam" if tr else "Done")


width, height = map(int, re.findall(rb"(\d+)x(\d+)", shell("wm", "size"))[-1])
try:
    run()
except Exception:
    capture("failure")
    raise
