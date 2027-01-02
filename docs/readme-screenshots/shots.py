#!/usr/bin/env python3
"""Retakes the screenshots of the READMEs and the landing page on an emulator (1080x2400, 420 dpi) with the app installed.

    python3 docs/readme-screenshots/shots.py [language ...] [name ...]     all of them, or only the named ones

It replaces the data of the debug app with fixture.json, a fictitious backup, moved to today; <language>.json holds
its texts in that language. There is one image per screen and language, landing-page/shots/<language>/<name>.webp,
shown by both.
Needs Pillow and `adb`.
"""
import html, json, re, subprocess, sys, tempfile, threading, time
from datetime import date, datetime, timedelta
from http.server import BaseHTTPRequestHandler, HTTPServer
from io import BytesIO
from pathlib import Path
from PIL import Image, ImageDraw

HERE = Path(__file__).parent
SHOTS = HERE.parents[1] / "landing-page" / "shots"
APP = "io.virtuoso.debug"
LANGUAGES = ["en", "it"]
language = "en"  # of what is on screen: the app starts in English and takes the journal's when it is imported


def texts(code):
    """What the app and the journal say in a language, by key and by English text."""
    def flat(tree, path=""):
        for key, value in tree.items():
            yield from flat(value, f"{path}{key}.") if isinstance(value, dict) else [(path + key, value)]

    own = HERE / f"{code}.json"
    app = json.loads((HERE.parents[1] / f"app/src/main/resources/i18n/{code}.json").read_text())
    return dict(flat(app)) | (json.loads(own.read_text()) if own.exists() else {})


TEXTS = {code: texts(code) for code in LANGUAGES}


def t(text):
    """A text of the app (by key) or of the journal (by its English), as a pattern."""
    return re.escape(TEXTS[language].get(text, text))


def moved(backup, code):
    """The backup with every day and weekday rule moved, so that the day it was made becomes today, and its texts in `code`."""
    words = TEXTS[code]
    delta = (date.today() - datetime.fromtimestamp(backup["exportedAt"] / 1000).date()).days
    turn = lambda n: (int(n) + delta) % 7

    def move(value, name=""):
        if name == "matrix":
            return {str(turn(k)): v for k, v in value.items()}
        if name == "dayOfWeek":
            return turn(value)
        if name == "reminderDays":
            return [turn(n) for n in value]
        if name == "lang":
            return code
        if name == "contextKey":  # holds the names of the layers, sorted
            key = [sorted(move(v)) if isinstance(v, list) and v and isinstance(v[0], str) else v for v in json.loads(value)]
            return json.dumps(key, ensure_ascii=False, separators=(",", ":"))
        if isinstance(value, dict):
            return {k: move(v, k) for k, v in value.items()}
        if isinstance(value, list):
            return [move(v) for v in value]
        if isinstance(value, str) and re.fullmatch(r"\d{4}-\d\d-\d\d", value):
            return str(date.fromisoformat(value) + timedelta(delta))
        return words.get(value, value) if isinstance(value, str) else value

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
    """The first thing whose words match the pattern `label`, or the one at `which` (-1: the last, as in a sheet over the page)."""
    end = time.time() + seconds
    while True:
        boxes = [box for words, box in nodes() if re.search(label, words)]
        if len(boxes) > max(which, 0):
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
    if not find(f"^{t('nav.today')}$", 30):
        sys.exit("the app never opened")
    time.sleep(2)


def shot(name, box=None, size=(864, 1920), corners=0):
    """The screen, or the `box` of it with its round `corners` cut away."""
    time.sleep(1)
    image = Image.open(BytesIO(adb("exec-out", "screencap", "-p"))).convert("RGB").crop(box)
    if corners:
        mask = Image.new("L", image.size)
        ImageDraw.Draw(mask).rounded_rectangle((0, 0, image.width - 1, image.height - 1), corners, 255)
        image.putalpha(mask)
    image.resize(size or image.size, Image.LANCZOS).save(SHOTS / language / f"{name}.webp", quality=82, method=6)
    print(language, name)


def load(code):
    global language
    language = "en"
    with tempfile.TemporaryDirectory() as folder:
        file = Path(folder) / "journal.json"
        file.write_text(json.dumps(moved(json.loads((HERE / "fixture.json").read_text()), code)))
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
    tap("^Continue$")  # and every holiday off
    tap("^Piano$")
    tap("^Begin$")
    find("^More$", 20)
    tap("^More$")
    tap("^Settings$")
    reach("^Import backup$")
    tap("^Import backup$")
    tap("^Import backup$", 1)  # under the dialog's title
    tap("^journal.json$")
    done = {TEXTS[c]["toast.importedClips"].split(".")[0] for c in ("en", code)}
    if not find("|".join(done), 30):
        sys.exit("the journal was not imported")
    language = code


def quiet():
    """A status bar without the emulator's own icons."""
    adb("shell", "settings", "put", "global", "sysui_demo_allowed", "1")
    adb("shell", "settings", "put", "system", "font_scale", "1.0")  # the images are all at the normal text size
    for command in ("exit", "enter", "clock -e hhmm 1000", "battery -e level 100 -e plugged false", "network -e wifi show -e level 4 -e fully true",
                    "network -e mobile hide", "notifications -e visible false"):
        adb("shell", f"am broadcast -a com.android.systemui.demo -e command {command}")


BALLADE = "Ballade No. 1 in G minor, Op. 23"
QUESTION = "Should the pedal change on the downbeat of bar 36?"


def clock():
    """Stops and restarts the practice clock: while it runs, the screen is never still enough to be read."""
    adb("shell", "input", "tap", "710", "202")
    time.sleep(1)


def practise(title):
    start = f"^{t('diary.startPractice')}: {t(title)}"
    launch()
    reach(start, 700)
    tap(start)
    time.sleep(3)
    clock()
    find(t("practice.finishLog"), 10)


def today():
    launch()
    shot("today")


def methods_hint():
    launch()
    reach(f"^{t('methods.hintAdded')}", 700)
    shot("methods-hint")


def library():
    launch()
    tap(f"^{t('nav.library')}$")
    shot("library")


def routine():
    launch()
    tap(f"^{t('nav.planShort')}$")
    tap(f"^{t('plan.tab.routines')}$")
    tap(f"^{t('common.edit')}.*{t('Adaptive workshop — technique and repertoire')}")
    shot("routine")
    for part in ("groups", "materials", "when"):
        tap(f"^{t(f'routine.{part}')}")
        shot(f"routine-{part}")
        back()


def metronome():
    launch()
    tap(f"^{t('practice.metronome')}$")
    shot("metronome")
    tap(f"^{t('practice.clickOptions')}: ")
    tap("^4$")
    tap(f"^{t('meter.sixteenths')}")
    shot("metronome-options")
    drag(1000)
    tap(f"^{t('practice.moreClickOptions')}$")
    drag(1000)  # to the end of the sheet
    drag(1000)
    shot("metronome-more")


def library_editor():
    launch()
    tap(f"^{t('nav.library')}$")
    tap(f"^{t('common.more')}: {t(BALLADE)}")
    tap(f"^{t('common.edit')}$")
    back()  # the keyboard
    reach(f"{t('mm. 1–8 — Introduction')} · ")
    tap(f"{t('mm. 1–8 — Introduction')} · ")
    reach(f"{t('mm. 1–8 — Introduction')} · ", 890)
    shot("library-editor")


def sections():
    launch()
    tap(f"^{t('nav.library')}$")
    tap(f"^{t(BALLADE)}")
    tap(f"^{t('item.tab.segments')}")
    shot("sections")


def homework():
    launch()
    tap(TEXTS[language]["diary.homework_plural"].split("}} ")[1])
    shot("homework")


def prepare_lesson():
    launch()
    tap(f"^{t('nav.lessons')}$")
    tap(f"^{t('lessons.prepare')}$")
    shot("prepare-lesson")


def tuner():
    adb("shell", "pm", "grant", APP, "android.permission.RECORD_AUDIO")
    launch()
    tap(f"^{t('tuner.title')}$")
    tap(f"^{t('tuner.pitch')}: ")
    shot("tuner")


def teacher_questions():
    launch()
    tap(f"^{t('nav.library')}$")
    tap(f"^{t('library.askTeacher')}: {t(BALLADE)}")
    tap(f"^{t('help.newQuestion')}$")
    adb("shell", "input", "text", TEXTS[language].get(QUESTION, QUESTION).replace(" ", "%s"))
    back()
    tap(t("How do you shape the inner-voice crescendo in mm. 28–32 without losing the bass line?"))
    shot("teacher-questions")


def teacher_answers():
    launch()
    tap(f"^{t('teacherAnswers.openLabel')}: ")
    shot("teacher-answers")


def repertoire():
    launch()
    tap(f"^{t('nav.library')}$")
    tap(f"^{t('repertoire.tab')}$")
    shot("repertoire")
    tap(f"^{t('nav.more')}$")
    tap(f"^{t('nav.performances')}$")
    shot("events")


def rehearsal():
    """The exam with 2 studies drawn out of 5 and 2 scales out of 24, then its dress rehearsal; the journal is loaded again at the end."""
    def draw(name, wanted):
        reach(f"^{t('draw.add')}$", 1200)
        tap(f"^{t('draw.add')}$")
        tap(f"^{t('common.name')}$", which=-1)
        typed(TEXTS[language][name])
        tap(f"^{t('draw.count')}$", which=-1)
        adb("shell", "input", "keyevent", "123", "67")
        typed("2")
        tap(f"^{t('routine.materials')}$")
        tap(f"^{t('pick.search')}$")
        typed(wanted)
        tap(f"^{wanted} ", which=-1)
        tap(f"^{t('filters.clearSearch')}$")

    def done():
        tap(f"^{t('schedule.done')}$", which=-1)

    launch()
    tap(f"^{t('nav.more')}$")
    tap(f"^{t('nav.performances')}$")
    tap(f"^{t('End-of-year exam')}")
    tap(f"^{t('event.editProgramme')}$")
    draw("library.kind.study", "Czerny")
    for study in ("Chopin Op. 25 No. 2", "Clementi Gradus No. 12", "Cramer Op. 84 No. 1", "Moscheles Op. 70 No. 3"):
        tap(f"^{t('newMaterial.title')}$")
        tap(f"^{t('common.title')}$", which=-1)
        adb("shell", "input", "text", study.replace(" ", "%s"))  # "Add" stays above the keyboard: a back could close the sheet
        tap(f"^{t('common.add')}$", which=-1)
    done()
    time.sleep(8)  # "Added" goes
    shot("draw")
    done()
    draw("template.scales", "24")
    done()
    done()
    tap(f"^{t('common.save')}$")
    tap(f"^{t('rehearsal.title')}$")
    shot("rehearsal-start")
    start = find(f"^{t('practice.start')}$")
    for _ in range(2):  # "Next piece" takes the place of "Start"; the running time leaves nothing still enough to be read
        adb("shell", "input", "tap", str((start[0] + start[2]) // 2), str((start[1] + start[3]) // 2))
        time.sleep(4)
    shot("rehearsal")
    load(language)


def practice():
    practise("Ballade — first theme (slow, voicing)")
    if find(f"^{t('common.ignore')}$", 2):
        tap(f"^{t('common.ignore')}$")
    clock()
    shot("practice")
    clock()
    tap(f"^{t('methods.add')}")
    tap(f"^{t('Hands apart')}$")
    back()
    tap(f"^{t('practice.outcome')}")
    tap(f"^{t('methods.with')}$")
    tap(f"^{TEXTS[language]['rating.outOf'].replace('{{value}}', '3')}$")  # of the quality, the first
    clock()
    shot("methods-practice")
    clock()
    tap(f"{t('methods.lastRuns')}$")
    shot("recent-sessions")


def merge():
    practise("Ballade — Intro + First theme (slow run-through)")
    clock()
    shot("merge-hint")
    clock()
    tap(f"^{t('mergeHint.apply')}$")
    time.sleep(6)
    clock()
    shot("merge-done")
    clock()  # the widget shows it too, and would never be still


def tablet():
    """Today on a 10 inch tablet, lying on its side."""
    try:
        adb("shell", "wm", "size", "1920x1200")
        adb("shell", "wm", "density", "240")
        quiet()  # a new size draws the status bar again, its icons twice
        launch()
        shot("tablet", size=None)
    finally:
        adb("shell", "wm", "size", "reset")
        adb("shell", "wm", "density", "reset")
        quiet()


def widget():
    """The widget in the middle of a practice, cut out of the home screen: added from Settings unless it is there already."""
    task = f"^{t('widget.practice')}: {t('Ballade — first theme (slow, voicing)')}"
    launch()
    adb("shell", "input", "keyevent", "3")
    if not find(task, 4):
        launch()
        tap(f"^{t('nav.more')}$")
        tap(f"^{t('nav.settings')}$")
        box = find(f"^{t('widget.add')}")
        adb("shell", "input", "tap", "985", str(box[1] + 100))
        tap("^Add to home screen$")  # the launcher speaks the language of the phone
        adb("shell", "input", "keyevent", "3")
    # The clock cannot be dumped while it runs: Pause is tapped by where it is from the middle of the widget, with or without the row of the methods.
    box = max((box for words, box in nodes() if words == "Virtuoso"), key=lambda b: (b[2] - b[0]) * (b[3] - b[1]))
    tap(task)
    time.sleep(2)
    adb("shell", "input", "tap", "290", str((box[1] + box[3]) // 2 + 26))
    time.sleep(1)
    if not find(f"^{t('widget.methods')} · ", 0):
        tap(f"^{t('widget.methods')}$")
        tap(f"^{t('Hands apart')}$")
        tap(f"^{t('common.back')}$")
    tap(f"^{t('methods.without')}$")
    tap(f"^{t('session.confidenceLabel')}: 4 ")
    tap(f"^{t('rating.relaxation')}: 3 ")
    shot("widget", box, None, 76)
    tap(f"{t('widget.tasks')}$")


def typed(text):
    adb("shell", "input", "text", text.replace(" ", "%s"))
    back()  # the keyboard


PORT = 8099
THEME, NOCTURNE = "Ballade — first theme (slow, voicing)", "Nocturne in B♭ minor, Op. 9 No. 1"
WISH = "Clementi Sonatina Op. 36 No. 1, three days a week. Nocturne Op. 9 No. 1 at 120"


def example(asked):
    """What a model could answer to what the app `asked`: written here, so that the images need no key and say the same each time."""
    def word(text):
        return TEXTS[language].get(text, text)

    if "allowed" in asked:
        nocturne = next(m for m in asked["materials"] if m["title"] == word(NOCTURNE))
        return {"reading": word("A sonatina to begin, and a new tempo for the Nocturne."), "suggestions": [
            {"kind": "change_item", "target": nocturne["id"], "bpm": 120, "note": nocturne["target"].split()[1], "why": word("You ask for 120 in the Nocturne.")},
            {"kind": "item", "ref": "n1", "subject": nocturne["subject"], "type": "piece", "title": word("Sonatina in C major"), "composer": "Clementi", "catalogue": "Op. 36 No. 1",
             "sections": [{"label": word("First movement")}, {"label": word("Second movement")}], "why": word("It is not in your library yet.")},
            {"kind": "series", "material": "n1", "parts": [word("First movement")], "weekdays": [1, 3, 5], "minutes": 15, "why": word("Three days a week, as you wrote.")},
        ]}
    if "tasks" in asked:
        task = next(x for x in asked["tasks"] if x["title"] == word(THEME))
        line = task["lines"][0]["id"]
        return {"reading": word("Begin with the first theme of the Ballade, while you are fresh."), "proposals": [
            {"kind": "start", "task": task["id"], "why": word("It is the slow work that needs the most attention.")},
            {"kind": "minutes", "task": task["id"], "line": line, "minutes": 20, "why": word("A set time leaves room for the rest of the day.")},
            {"kind": "ask", "line": line, "text": word("Which notes of the inner voice should come out in the first theme?"), "why": word("Voicing is easier to settle at the lesson.")},
        ]}
    return {"ok": True}


class Provider(BaseHTTPRequestHandler):
    def do_POST(self):
        user = json.loads(self.rfile.read(int(self.headers["Content-Length"])))["messages"][-1]["content"]
        content = json.dumps(example(json.loads(user) if user.startswith("{") else {}))
        body = json.dumps({"choices": [{"finish_reason": "stop", "message": {"role": "assistant", "content": content}}]}).encode()
        self.send_response(200)
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def log_message(self, *_):
        pass


def maestro():
    """Maestro AI connected to `example`. It stays switched on, so whatever shows Today comes before."""
    def write(row, field, text):
        reach(f"^{row}$")
        tap(f"^{row}$")
        tap(f"^{t(field)}$", which=-1)
        adb("shell", "input", "keyevent", "123", *["67"] * 30)  # to the end, and delete
        typed(text)
        tap(f"^{t('common.save')}$", which=-1)

    server = HTTPServer(("127.0.0.1", PORT), Provider)
    threading.Thread(target=server.serve_forever, daemon=True).start()
    adb("reverse", f"tcp:{PORT}", f"tcp:{PORT}")
    try:
        launch()
        tap(f"^{t('nav.more')}$")
        tap(f"^{t('nav.settings')}$")
        reach(f"^{t('features.maestro')}$", 700)
        if not find(f"^{t('maestro.name')}$", 0):
            tap(f"^{t('features.maestro')}$", 1)  # the switch, after its words
        tap(f"^{t('maestro.name')}$")
        write(f"{t('maestro.other')} · {t('maestro.address')}", "maestro.address", f"http://127.0.0.1:{PORT}")
        texts_of = t("maestro.job.main")  # the first of the four jobs, the one that cannot be without a model
        reach(f"^{t('maestro.provider')}: {texts_of}$")
        tap(f"^{t('maestro.provider')}: {texts_of}$")
        tap(f"^{t('maestro.other')}$")
        reach(f"^{t('maestro.model')}$")
        write(t("maestro.model"), "maestro.modelId", "example-model")
        reach(f"^{t('maestro.test')}: {texts_of}$")
        tap(f"^{t('maestro.test')}: {texts_of}$")
        reach(f"^{t('maestro.consent.adult')}$")
        tap(f"^{t('maestro.consent.adult')}$")
        tap(f"^{t('maestro.consent.agree')}$")
        find(f"^{t('maestro.stand.works')}", 15)

        launch()
        tap(f"{t('maestro.today')}$")
        find(f"^{t('maestro.do.start')}$", 15)
        shot("maestro-advice")
        launch()
        tap(f"^{t('nav.planShort')}$")
        tap(f"^{t('maestro.text.title')}$")
        tap(f"^{t('maestro.text.words')}$", which=-1)
        typed(TEXTS[language].get(WISH, WISH))
        tap(f"^{t('maestro.text.options')}$")
        shot("maestro-text")
        reach(f"^{t('maestro.text.run')}$")
        tap(f"^{t('maestro.text.run')}$")
        reach(f"^{t('maestro.new.item')}$")
        reach(f"^{TEXTS[language]['maestro.text.found'].split(':')[0]}: ", 340)
        shot("maestro-changes")
    finally:
        server.shutdown()
        adb("reverse", "--remove", f"tcp:{PORT}")


def quickstart():
    """The first steps of docs/user/<language>/quick, walked on an empty app: it erases the journal, so it comes last."""
    def word(text):  # as typed and as shown, not as a pattern
        return TEXTS[language].get(text, text)

    def done():
        tap(f"^({t('schedule.done')}|{t('common.done')})$")

    def rename(group, name):
        box = find(f"^{group}$")
        adb("shell", "input", "tap", str(box[2] - 60), str((box[1] + box[3]) // 2))
        adb("shell", "input", "keyevent", "123", *["67"] * 30)  # to the end, and delete
        typed(word(name))

    adb("shell", "pm", "clear", APP)
    adb("shell", "pm", "grant", APP, "android.permission.POST_NOTIFICATIONS")
    adb("shell", "monkey", "-p", APP, "-c", "android.intent.category.LAUNCHER", "1")
    find("^Welcome$", 30)
    if language != "en":
        tap("English \\(US\\)")
        tap("Italiano")
    tap(f"^{t('onb.continue')}$")
    back()  # the keyboard
    tap(f"^{t('onb.skipName')}$")
    tap(f"^{t('onb.continue')}$")
    tap(f"^{t('onb.continue')}$")
    tap(f"^{t('preset.piano')}$")
    shot("quick-subject")
    tap(f"^{t('onb.finish')}$")

    piece, scales = "Clair de lune", ["technique.scale.major", "technique.scale.melodicMinor"]
    titles = [word("technique.all.scale").replace("{{type}}", word(kind)) for kind in scales]
    majors, minors = [title[0].upper() + title[1:] for title in titles]
    tap(f"^{t('nav.library')}$")
    tap(f"^{t('library.add')}")
    tap(f"^{t('common.title')}$")
    typed(piece)
    tap(f"^{t('library.saveToLibrary')}$")
    tap(f"^{t('common.more')}: {piece}")
    tap(f"^{t('repertoire.add')}$")
    time.sleep(5)  # the toast covers the bar
    tap(f"^{t('library.add')}")
    tap(f"^{t('library.kind.piece')}$")
    tap(f"^{t('library.kind.technique')}$")
    drag(400)
    tap(f"^{t('technique.row')}$")
    tap(f"^{t('technique.family.scale')}$")
    back()  # the keyboard
    drag(700)
    tap(f"^{t('technique.everyKey')}$")
    tap(f"^{t('technique.type')}$", 1)  # under its label
    tap(f"^{t(scales[1])}$")
    back()  # the list
    shot("quick-scales")
    tap(f"^{t('technique.create')}$")
    time.sleep(5)

    tap(f"^{t('nav.planShort')}$")
    tap(f"^{t('plan.tab.routines')}$")
    tap(f"^{t('plan.newRoutine')}")
    tap(f"^{t('studyRoutine.name')}$")
    typed(word("Scale practice"))
    tap(f"^{t('routine.groups')}")
    rename(t("routine.groupDaily"), "Major scales")
    tap(f"^{t('routine.inRotation')}$")
    tap(f"^{t('routine.addGroup')}$")
    drag(900)
    rename(re.escape(word("routine.groupName").replace("{{n}}", "2")), "Melodic minor scales")
    drag(600)
    tap(f"^{t('routine.inRotation')}$")
    done()
    tap(f"^{t('routine.materials')}")
    sections = word("routine.sectionsCount").split()[0]
    tap(f"^{re.escape(majors)}: {sections} ")
    tap(f"^{t('common.selectAll')}$")
    tap(f"^{re.escape(majors)}: {sections} ")
    tap(f"^{t('Melodic minor scales')} ")
    tap(f"^{re.escape(minors)}: {sections} ")
    tap(f"^{t('common.selectAll')}$")
    done()
    tap(f"^{t('routine.when')}")
    for day in range(7):
        tap(f"(?i)^{t(f'weekday.{day}')}$")  # lower case in Italian
    done()
    tap(f"^{t('routine.create')}$")

    tap(f"^{t('plan.tab.series')}$")
    tap(f"^{t('plan.newSeries')}")
    tap(f"^{piece}$")
    shot("quick-series")
    tap(f"^{t('common.save')}$")

    tap(f"^{t('nav.more')}$")
    tap(f"^{t('nav.performances')}$")
    tap(f"^{t('performances.new')}")
    tap(f"^{t('common.name')}$")
    typed(word("End-of-Year Exam"))
    tap(f"^{t('performances.kind.concert')}$")
    tap(f"^{t('performances.kind.exam')}$")
    today = date.today()
    june = date(today.year + (today.month >= 6), 6, 15)
    tap(f"{today:%Y}$")
    for _ in range((june.year - today.year) * 12 + june.month - today.month):
        tap("^Next month$")  # the calendar speaks the language of the phone
    tap(f"^15 June {june.year}$")
    tap("^OK$")
    tap(f"^{t('tasks.pickSubject')}$")
    tap(f"^{t('preset.piano')}$")
    drag(900)
    tap(f"^{piece}$")
    tap(f"^{re.escape(majors)}$")
    drag(700)
    tap(f"^{re.escape(minors)}$")
    shot("quick-exam")
    tap(f"^{t('common.save')}$")

    tap(f"^{t('nav.today')}$")
    time.sleep(5)
    shot("quick-today")


SCREENS = [today, methods_hint, library, routine, metronome, library_editor, sections, homework, prepare_lesson, tuner, teacher_questions, teacher_answers, repertoire, rehearsal, practice, merge, widget, tablet, maestro, quickstart]

if __name__ == "__main__":
    names = {name.replace("-", "_") for name in sys.argv[1:] if name not in LANGUAGES}
    for code in [code for code in LANGUAGES if code in sys.argv[1:]] or LANGUAGES:
        quiet()
        load(code)
        for screen in SCREENS:
            if not names or screen.__name__ in names:
                screen()
