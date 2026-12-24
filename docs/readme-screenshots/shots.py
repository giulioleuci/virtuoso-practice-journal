#!/usr/bin/env python3
"""Retakes the README screenshots on an emulator (1080x2400, 420 dpi) with the app installed.

    python3 docs/readme-screenshots/shots.py [name ...]     all of them, or only the named ones

It replaces the data of the debug app with fixture.json, a fictitious backup, moved to today. Needs Pillow and `adb`.
"""
import html, json, re, subprocess, sys, tempfile, time
from datetime import date, datetime, timedelta
from io import BytesIO
from pathlib import Path
from PIL import Image

HERE = Path(__file__).parent
APP = "com.virtuoso.practicejournal.rn.debug"


def moved(backup, day=None):
    """The backup with every day and weekday rule moved, so that the day it was made becomes `day` (today)."""
    delta = ((day or date.today()) - datetime.fromtimestamp(backup["exportedAt"] / 1000).date()).days
    turn = lambda n: (int(n) + delta) % 7

    def move(value, name=""):
        if name == "matrix":
            return {str(turn(k)): v for k, v in value.items()}
        if name == "dayOfWeek":
            return turn(value)
        if name == "reminderDays":
            return [turn(n) for n in value]
        if isinstance(value, dict):
            return {k: move(v, k) for k, v in value.items()}
        if isinstance(value, list):
            return [move(v) for v in value]
        if isinstance(value, str) and re.fullmatch(r"\d{4}-\d\d-\d\d", value):
            return str(date.fromisoformat(value) + timedelta(delta))
        return value

    return {**backup, "data": move(backup["data"])}


def adb(*args):
    return subprocess.run(["adb", *args], capture_output=True, check=True).stdout


def nodes():
    """What is on screen: its words, its box and its state."""
    for _ in range(4):
        if b"dumped" in adb("shell", "uiautomator", "dump", "/sdcard/ui.xml"):
            break
    else:
        sys.exit("the screen never settles")
    for tag in re.findall(r"<node [^>]*>", adb("exec-out", "cat", "/sdcard/ui.xml").decode()):
        node = dict(re.findall(r'([\w-]+)="([^"]*)"', tag))
        x1, y1, x2, y2 = map(int, re.findall(r"-?\d+", node["bounds"]))
        if x2 > x1 and y2 > y1:
            yield html.unescape(node["content-desc"] or node["text"] or node.get("hint", "")), (x1, y1, x2, y2)


def find(label, seconds=8, which=0):
    """The first thing whose words match the pattern `label`, or the one at `which`."""
    end = time.time() + seconds
    while True:
        boxes = [box for words, box in nodes() if re.search(label, words)]
        if len(boxes) > which:
            return boxes[which]
        if time.time() > end:
            return None


def tap(label, which=0):
    box = find(label, which=which)
    if not box:
        sys.exit(f"not on screen: {label}")
    adb("shell", "input", "tap", str((box[0] + box[2]) // 2), str((box[1] + box[3]) // 2))
    time.sleep(1.2)


def drag(dy):
    adb("shell", "input", "swipe", "1060", "1300", "1060", str(1300 - dy), "600")
    time.sleep(1)


def reach(label, top=None):
    """Scrolls down until `label` shows, and on to `top` pixels from the top."""
    for _ in range(25):
        box = find(label, 0)
        if box and box[1] < 2000:
            if top is not None and box[1] - top > 60:
                drag(min(box[1] - top, 1000))
                continue
            return
        drag(900)
    sys.exit(f"never reached: {label}")


def back():
    adb("shell", "input", "keyevent", "4")
    time.sleep(1)


def launch():
    adb("shell", "am", "force-stop", APP)
    adb("shell", "monkey", "-p", APP, "-c", "android.intent.category.LAUNCHER", "1")
    find("^Today$", 30)
    time.sleep(2)


def shot(name):
    time.sleep(1)
    image = Image.open(BytesIO(adb("exec-out", "screencap", "-p"))).convert("RGB")
    image.resize((412, 915), Image.LANCZOS).save(HERE / f"{name}.png", optimize=True)
    print(name)


def load():
    with tempfile.TemporaryDirectory() as folder:
        file = Path(folder) / "journal.json"
        file.write_text(json.dumps(moved(json.loads((HERE / "fixture.json").read_text()))))
        adb("push", file, "/sdcard/Download/journal.json")
    adb("shell", "content", "call", "--uri", "content://media", "--method", "scan_volume", "--arg", "external_primary")
    adb("shell", "pm", "clear", APP)
    adb("shell", "pm", "grant", APP, "android.permission.POST_NOTIFICATIONS")
    adb("shell", "monkey", "-p", APP, "-c", "android.intent.category.LAUNCHER", "1")
    find("^Welcome$", 30)
    tap("^Continue$")
    back()  # the keyboard
    tap("^Skip name$")
    tap("^Continue$")  # every part of the app stays on
    tap("^Piano$")
    tap("^Begin$")
    find("^Hello", 20)
    tap("^More$")
    tap("^Settings$")
    reach("^Import backup$")
    tap("^Import backup$")
    tap("^Import backup$", 1)  # under the dialog's title
    tap("^journal.json$")
    find("^Data imported", 30)


def clock():
    """Stops and restarts the practice clock: while it runs, the screen is never still enough to be read."""
    adb("shell", "input", "tap", "710", "202")
    time.sleep(1)


def practise(title):
    launch()
    reach(rf"^Start practice: {title}", 700)
    tap(rf"^Start practice: {title}")
    time.sleep(3)
    clock()
    find("Finish", 10)


def today():
    launch()
    shot("today")


def methods_hint():
    launch()
    reach("^Last time you also used", 700)
    shot("methods-hint")


def library():
    launch()
    tap("^Library$")
    shot("library")


def routine():
    launch()
    tap("^Plan$")
    tap("^Routines$")
    tap("^Edit.*Adaptive workshop")
    shot("routine")


def metronome():
    launch()
    tap("^Metronome$")
    shot("metronome")


def library_editor():
    launch()
    tap("^Library$")
    tap("^More: Ballade")
    tap("^Edit$")
    back()  # the keyboard
    reach("Introduction$")
    tap("Introduction$")
    reach("Introduction$", 890)
    shot("library-editor")


def teacher_questions():
    launch()
    tap("^Library$")
    tap("^Ask the teacher: Ballade")
    tap("^New question$")
    adb("shell", "input", "text", "Should%sthe%spedal%schange%son%sthe%sdownbeat%sof%sbar%s36?")
    back()
    tap("inner-voice")
    shot("teacher-questions")


def teacher_answers():
    launch()
    tap("^Teacher's answers$")
    shot("teacher-answers")


def repertoire():
    launch()
    tap("^Library$")
    tap("^Repertoire$")
    shot("repertoire")
    tap("^Performances$")
    shot("events")


def practice():
    practise("Ballade — first theme")
    if find("^Ignore$", 2):
        tap("^Ignore$")
    clock()
    shot("practice")
    clock()
    tap("^Add method")
    tap("^Hands apart$")
    back()
    tap("^Outcome")
    tap("^With methods$")
    tap("^3 — ")
    clock()
    shot("methods-practice")
    clock()
    tap("Last sessions$")
    shot("recent-sessions")


def merge():
    practise("Ballade — Intro")
    clock()
    shot("merge-hint")
    clock()
    tap("^Together from here on$")
    time.sleep(6)
    clock()
    shot("merge-done")


SCREENS = [today, methods_hint, library, routine, metronome, library_editor, teacher_questions, teacher_answers, repertoire, practice, merge]

if __name__ == "__main__":
    asked = {name.replace("-", "_") for name in sys.argv[1:]}
    if not asked:
        load()
    for screen in SCREENS:
        if not asked or screen.__name__ in asked:
            screen()
