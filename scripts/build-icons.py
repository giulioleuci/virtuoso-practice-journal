#!/usr/bin/env python3
"""Builds the icon font: the Material Symbols the app uses, plus a metronome, drawn as text by the names in `core/ui/Icons.kt`.

Usage: npm pack material-symbols && tar xzf material-symbols-*.tgz
       python3 scripts/build-icons.py package/material-symbols-rounded.woff2
Weight 400 is the outlined face, 700 the filled one. Needs: pip install fonttools brotli
"""
import re
import sys
from pathlib import Path
from fontTools.pens.transformPen import TransformPen
from fontTools.pens.ttGlyphPen import TTGlyphPen
from fontTools.subset import Options, Subsetter
from fontTools.ttLib import TTFont
from fontTools.varLib.instancer import instantiateVariableFont

ROOT = Path(__file__).resolve().parent.parent
METRONOME = 0xF8F0
used = {int(code, 16) for code in re.findall(r"'\\u([0-9A-F]{4})'", (ROOT / "app/src/main/kotlin/com/virtuoso/practicejournal/core/ui/Icons.kt").read_text())} - {METRONOME}


def metronome(font):
    """A trapezoid body and a swinging arm."""
    pen = TTGlyphPen(None)
    for shape in (
        [(200, 120), (366, 840), (594, 840), (760, 120)],
        [(301, 200), (659, 200), (530, 760), (430, 760)],
        [(452, 296), (640, 672), (712, 636), (524, 260)],
    ):
        pen.moveTo(shape[0])
        for point in shape[1:]:
            pen.lineTo(point)
        pen.closePath()
    font["glyf"]["metronome"] = pen.glyph()
    font["glyf"]["metronome"].recalcBounds(font["glyf"])
    font["hmtx"]["metronome"] = (960, 200)
    font.setGlyphOrder(font.getGlyphOrder() if "metronome" in font.getGlyphOrder() else [*font.getGlyphOrder(), "metronome"])
    for table in font["cmap"].tables:
        if table.isUnicode():
            table.cmap[METRONOME] = "metronome"


def enlarge(font, by=1.14):
    """Material Symbols leave more air around the drawing than the icons of the web app: grow each about its centre."""
    glyphs = font.getGlyphSet()
    drawn = {}
    for name in font.getGlyphOrder():
        drawn[name] = TTGlyphPen(None)
        glyphs[name].draw(TransformPen(drawn[name], (by, 0, 0, by, 480 * (1 - by), 480 * (1 - by))))
    for name, pen in drawn.items():
        font["glyf"][name] = pen.glyph()
        font["glyf"][name].recalcBounds(font["glyf"])
        font["hmtx"][name] = (960, font["glyf"][name].xMin if font["glyf"][name].numberOfContours else 0)


for weight, fill in ((400, 0), (700, 1)):
    font = TTFont(sys.argv[1])
    subset = Subsetter(Options(layout_features=[], notdef_outline=True))
    subset.populate(unicodes=used)
    subset.subset(font)
    font = instantiateVariableFont(font, {"FILL": fill, "GRAD": 0, "opsz": 24, "wght": 400})
    metronome(font)
    enlarge(font)
    # The line box is exactly the icon's square.
    font["hhea"].ascent, font["hhea"].descent, font["hhea"].lineGap = 960, 0, 0
    os2 = font["OS/2"]
    os2.sTypoAscender, os2.sTypoDescender, os2.sTypoLineGap, os2.usWinAscent, os2.usWinDescent = 960, 0, 0, 960, 0
    font.flavor = None
    font.save(ROOT / f"app/src/main/res/font/icons_{weight}.ttf")
