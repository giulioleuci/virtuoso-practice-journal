import { expect, it } from "vitest";
import { accentAt, audible, barBeats, beatSeconds, beatSubdivisions, clickRank, countInBeats, nextAccent, stepClick } from "./click";

const pattern = (level: Parameters<typeof audible>[2], bpb: number, beats = 16) => Array.from({ length: beats }, (_, b) => audible(b, bpb, level) ? 1 : 0).join("");
it("plays the ladder patterns", () => {
  expect(pattern(undefined, 4, 4)).toBe("1111");
  expect(pattern("1-3", 4, 8)).toBe("10101010");
  expect(pattern("1-3", 3, 6)).toBe("100100"); // not quadruple: behaves as downbeat only
  expect(pattern("first", 3, 6)).toBe("100100");
  expect(pattern("bar2", 4)).toBe("1000000010000000");
  expect(pattern("bar4", 2)).toBe("1000000010000000");
  expect(pattern("none", 4, 4)).toBe("0000");
});
it("steps up and down the ladder", () => {
  expect(stepClick(undefined, "up")).toBe("first");
  expect(stepClick("1-3", "up")).toBe("first");
  expect(stepClick("bar4", "up")).toBe("none");
  expect(stepClick("none", "up")).toBeUndefined();
  expect(stepClick("first", "down", 4)).toBe("1-3");
  expect(stepClick("first", "down", 3)).toBe("all");
  expect(stepClick("first", "down")).toBe("all");
  expect(stepClick("all", "down")).toBeUndefined();
  expect(clickRank(undefined)).toBe(0);
  expect(clickRank("none")).toBe(5);
});

it("times beats by meter: simple and compound keep the beat, irregular groups last 2 or 3 half-beats", () => {
  expect(beatSeconds("simple", 0, 60)).toBe(1);
  expect(beatSeconds("compound", 5, 60)).toBe(1);
  expect([0, 1, 2].map(beat => beatSeconds("2+3", beat, 60))).toEqual([1, 1.5, 1]);
  expect([0, 1, 2, 3].map(beat => beatSubdivisions("3+2+2", beat))).toEqual([3, 2, 2, 3]);
  expect(barBeats("2+2+3", 4)).toBe(3);
  expect(barBeats("compound", 4)).toBe(4);
});

it("treats offbeat as full support and keeps it off the ladder", () => {
  expect(clickRank("offbeat")).toBe(0);
  expect(stepClick("offbeat", "up")).toBeUndefined();
  expect(stepClick("offbeat", "down")).toBeUndefined();
  expect(audible(1, 4, "offbeat")).toBe(false);
});
it("gives sixteenths, sextuplets and 3:2 one beat per BPM", () => {
  expect(beatSeconds("sixteenths", 0, 60)).toBe(1);
  expect(beatSeconds("sextuplets", 0, 60)).toBe(1);
  expect(beatSeconds("3:2", 0, 60)).toBe(1);
  expect(beatSubdivisions("sixteenths", 0)).toBe(4);
  expect(beatSubdivisions("sextuplets", 0)).toBe(6);
  expect(beatSeconds("2+3", 1, 60)).toBe(1.5);
});
it("falls back to a strong downbeat when accents do not match the bar", () => {
  const backbeat = ["weak", "strong", "weak", "strong"] as const;
  expect(accentAt(5, 4, backbeat)).toBe("strong");
  expect(accentAt(0, 3, backbeat)).toBe("strong");
  expect(accentAt(1, 3, undefined)).toBe("weak");
});
it("cycles accents and counts in four beats for one-beat bars", () => {
  expect(nextAccent("weak")).toBe("mute");
  expect(nextAccent("mute")).toBe("strong");
  expect([countInBeats(0, 4), countInBeats(1, 1), countInBeats(2, 3)]).toEqual([0, 4, 6]);
});
