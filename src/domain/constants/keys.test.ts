import { expect, it } from "vitest";
import { isMinorSpec, keyInfo, MAJOR_CIRCLE, MINOR_CIRCLE } from "./keys";

it("gives the signature, relative key and primary chords from the circle", () => {
  expect(keyInfo("D", false)).toEqual({ signature: 2, relative: "B", chords: { one: "D", four: "G", five: "A" } });
  expect(keyInfo("F", false)!.signature).toBe(-1);
  expect(keyInfo("A", true)).toEqual({ signature: 0, relative: "C", chords: { one: "A", four: "D", five: "E" } });
});
it("has no key data for pitches off the circle", () => expect(keyInfo("G#", false)).toBeUndefined());
it("keeps the two circles aligned: each minor shares its signature with the major above", () => {
  MAJOR_CIRCLE.forEach((major, i) => expect(keyInfo(MINOR_CIRCLE[i], true)!.relative).toBe(major));
});
it("tells minor scales, arpeggios and cadences apart", () => {
  expect(isMinorSpec({ family: "scale", tonic: "A", type: "harmonicMinor" })).toBe(true);
  expect(isMinorSpec({ family: "arpeggio", tonic: "A", type: "dominant7" })).toBe(false);
  expect(isMinorSpec({ family: "cadence", tonic: "A", type: "perfect", minor: true })).toBe(true);
});
