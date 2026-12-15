import { expect, it } from "vitest";
import { RHYTHM_GLYPHS } from "./rhythmGlyphs";

it("glyphs are unique, contiguous private-use characters matching the font's unicode-range", () => {
  const chars = RHYTHM_GLYPHS.flatMap((c) => c.glyphs.map(([g]) => g.codePointAt(0)!));
  expect(chars).toEqual(chars.map((_, i) => 0xe000 + i));
  expect(chars.length).toBe(148);
});
