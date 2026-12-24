#!/usr/bin/env python3
"""Draws every bitmap of the app icon from assets/icon.svg. Needs Inkscape.

The adaptive layers (`res/drawable/ic_launcher_*.xml`) are the same shapes written as vector drawables: after a change of the drawing, change them too.
"""
import re
import subprocess
import tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SOURCE = ROOT / "assets/icon.svg"


def draw(svg, size, file):
    subprocess.run(["inkscape", svg, "-w", str(size), "-h", str(size), "-o", file], check=True, capture_output=True)


# The drawing without its circle: a full square for the stores, which round it themselves.
RIMLESS = re.sub(r"\s*<!-- Subtle outer rim -->\s*<circle[^>]*/>", "", SOURCE.read_text())
square = RIMLESS.replace(' clip-path="url(#circle-clip)"', "")
assert len({SOURCE.read_text(), RIMLESS, square}) == 3, "assets/icon.svg changed shape"

draw(SOURCE, 1024, ROOT / "assets/icon.png")  # website, READMEs
draw(SOURCE, 128, ROOT / "app/src/main/res/drawable-nodpi/logo.png")
with tempfile.NamedTemporaryFile("w", suffix=".svg") as file:
    file.write(square)
    file.flush()
    draw(file.name, 512, ROOT / "fastlane/metadata/android/en-US/images/icon.png")
