#!/usr/bin/env python3
"""Builds the text fonts in app/src/main/res/font from the woff2 sources in assets/fonts-src.

Android falls back to its own fonts for missing glyphs, so the rhythm (U+E000-E0FF) and music-note glyphs are copied into every face.
`Atkinson` is size-matched like the web's `font-size-adjust: 0.54` (x1.089); `AtkinsonUI` is the unadjusted face used in controls.
Needs: pip install fonttools brotli
"""
from fontTools.ttLib import TTFont
from fontTools.pens.ttGlyphPen import TTGlyphPen
from fontTools.pens.transformPen import TransformPen
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC, OUT = ROOT / "assets/fonts-src", ROOT / "app/src/main/res/font"
BODY_ADJUST = 0.54 / 0.496


def graft(target, donor, factor):
    """Copy the donor's glyphs, `factor` times the size relative to the em."""
    scale = factor * target["head"].unitsPerEm / donor["head"].unitsPerEm
    glyphs = donor.getGlyphSet()
    order = list(target.getGlyphOrder())
    added = {}
    have = target.getBestCmap()
    for code, name in donor.getBestCmap().items():
        # Notes and accidentals always come from the donor, as in the web's font stack, where it stands first.
        if not (0xE000 <= code <= 0xE0FF and code not in have or 0x2669 <= code <= 0x266F or 0x1D15D <= code <= 0x1D164):
            continue
        new = f"m{code:X}"
        pen = TTGlyphPen(None)
        glyphs[name].draw(TransformPen(pen, (scale, 0, 0, scale, 0, 0)))
        glyph = pen.glyph()
        target["glyf"][new] = glyph
        glyph.recalcBounds(target["glyf"])
        target["hmtx"][new] = (round(donor["hmtx"][name][0] * scale), getattr(glyph, "xMin", 0))
        order.append(new)
        added[code] = new
    target.setGlyphOrder(order)
    target["glyf"].glyphOrder = order
    target["maxp"].numGlyphs = len(order)
    for table in target["cmap"].tables:
        if not table.isUnicode():
            continue
        for code, name in added.items():
            if code <= 0xFFFF or table.format in (12, 13):
                table.cmap[code] = name
    if any(code > 0xFFFF for code in added) and not any(t.format == 12 for t in target["cmap"].tables):
        from fontTools.ttLib.tables._c_m_a_p import CmapSubtable
        full = CmapSubtable.newSubtable(12)
        full.platformID, full.platEncID, full.language = 3, 10, 0
        full.cmap = {**target.getBestCmap(), **added}
        target["cmap"].tables.append(full)


def build(name, out, adjust=1.0):
    font = TTFont(SRC / f"{name}.woff2")
    font.getGlyphSet()
    graft(font, TTFont(SRC / "MusicalRhythms.woff2"), 1.5)
    graft(font, TTFont(SRC / "NotoMusic-Subset.woff2"), 1.0)
    # A smaller em with the same outlines renders everything larger.
    font["head"].unitsPerEm = round(font["head"].unitsPerEm / adjust)
    font.flavor = None
    font.save(OUT / f"{out}.ttf")
    print(out)


for weight in (400, 500, 600, 700):
    build(f"AtkinsonHyperlegibleNext-{weight}", f"atkinson_{weight}", BODY_ADJUST)
    build(f"AtkinsonHyperlegibleNext-{weight}", f"atkinsonui_{weight}")
for face, out in (("Regular", "cormorant_400"), ("Medium", "cormorant_500"), ("SemiBold", "cormorant_600"), ("Italic", "cormorant_400_italic")):
    build(f"CormorantGaramond-{face}", out)
for face, out in (("Regular", "manrope_400"), ("SemiBold", "manrope_600")):
    build(f"Manrope-{face}", out)
