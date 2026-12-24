#!/usr/bin/env python3
"""Draws every bitmap of the app icon from assets/icon.svg. Needs Inkscape.

The adaptive layers (`res/drawable/ic_launcher_*.xml`) are the same shapes written as vector drawables: after a change of the drawing, change them too.
"""
import re
import subprocess
import tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "app/src/main/res"
SOURCE = ROOT / "assets/icon.svg"


def draw(svg, size, file):
    subprocess.run(["inkscape", svg, "-w", str(size), "-h", str(size), "-o", file], check=True, capture_output=True)


# The drawing without its circle: a full square for the stores, which round it themselves, and a rounded one for launchers without adaptive icons.
SQUARE = re.sub(r"\s*<!-- Subtle outer rim -->\s*<circle[^>]*/>", "", SOURCE.read_text())
square = SQUARE.replace(' clip-path="url(#circle-clip)"', "")
rounded = SQUARE.replace('<circle cx="512" cy="512" r="504"/>', '<rect x="8" y="8" width="1008" height="1008" rx="180"/>')
assert len({SQUARE, square, rounded}) == 3, "assets/icon.svg changed shape"

draw(SOURCE, 1024, ROOT / "assets/icon.png")  # website, READMEs
draw(SOURCE, 128, RES / "drawable-nodpi/logo.png")
with tempfile.TemporaryDirectory() as folder:
    file = Path(folder) / "icon.svg"
    file.write_text(square)
    draw(file, 512, ROOT / "fastlane/metadata/android/en-US/images/icon.png")
    file.write_text(rounded)
    for density, size in {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}.items():
        draw(SOURCE, size, RES / f"mipmap-{density}/ic_launcher_round.png")
        draw(file, size, RES / f"mipmap-{density}/ic_launcher.png")
