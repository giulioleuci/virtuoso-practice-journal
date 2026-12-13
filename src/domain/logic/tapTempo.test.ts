import { expect, it } from "vitest";
import { BPM_MAX } from "@/domain/constants/noteValues";
import { tap } from "./tapTempo";

it("averages the intervals", () => {
  let s: { taps: number[]; bpm?: number } = { taps: [] };
  for (const at of [0, 500, 1000, 1500]) s = tap(s.taps, at);
  expect(s.bpm).toBe(120);
});
it("starts over after two seconds", () => expect(tap([0, 500], 2600)).toEqual({ taps: [2600] }));
it("keeps nine taps", () => {
  let s: { taps: number[]; bpm?: number } = { taps: [] };
  for (let i = 0; i < 20; i++) s = tap(s.taps, i * 600);
  expect(s.taps).toHaveLength(9);
  expect(s.bpm).toBe(100);
});
it("clamps to the BPM range", () => expect(tap([0], 100).bpm).toBe(BPM_MAX));
