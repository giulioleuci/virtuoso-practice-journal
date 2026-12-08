import { afterEach, expect, it, vi } from "vitest";
import { act, renderHook } from "@testing-library/react";
import { useMetronome } from "./useMetronome";

afterEach(() => { vi.unstubAllGlobals(); vi.useRealTimers(); });

const stubAudio = (tones: { hz: number; at: number }[], clock = { now: 0 }) => vi.stubGlobal("AudioContext", class {
  state = "running"; destination = {};
  get currentTime() { return clock.now; }
  resume() { return Promise.resolve(); }
  close() { return Promise.resolve(); }
  createGain() { return { gain: { setValueAtTime() {}, exponentialRampToValueAtTime() {} }, connect: (d: unknown) => d }; }
  createOscillator() { const osc = { frequency: { value: 0 }, type: "", connect: (g: unknown) => g, start: (at: number) => tones.push({ hz: osc.frequency.value, at }), stop() {} }; return osc; }
});

it("keeps every subdivision the same length across the 2s and 3s of an irregular bar", () => {
  const tones: { hz: number; at: number }[] = [];
  stubAudio(tones);
  vi.spyOn(document, "hidden", "get").mockReturnValue(true); // 1.5 s horizon: several bars at once
  const { result } = renderHook(() => useMetronome({ bpm: 600, beatsPerBar: 1, muted: false, meter: "2+2+3", subdivisionClicks: true }));
  act(() => result.current.toggle());
  const gaps = tones.slice(1).map((t, i) => t.at - tones[i].at);
  expect(gaps.length).toBeGreaterThan(10);
  gaps.forEach(g => expect(g).toBeCloseTo(0.05, 5)); // an eighth at 600 BPM
  act(() => result.current.toggle());
  vi.restoreAllMocks();
});

it("starts a new meter on a downbeat without stretching the beat already scheduled", () => {
  vi.useFakeTimers();
  const tones: { hz: number; at: number }[] = [];
  const clock = { now: 0 };
  stubAudio(tones, clock);
  const { result, rerender } = renderHook((props: { meter: "2+3" | "3+2" }) => useMetronome({ bpm: 600, beatsPerBar: 1, muted: false, ...props }), { initialProps: { meter: "2+3" } });
  act(() => result.current.toggle()); // beat 0 at 0.05 (accent); the next beat is due at 0.15
  rerender({ meter: "3+2" });
  clock.now = 0.06;
  act(() => { vi.advanceTimersByTime(25); });
  expect(tones.map(t => [t.hz, +t.at.toFixed(2)])).toEqual([[1600, 0.05], [1600, 0.15]]);
  act(() => result.current.toggle());
});

it("adds soft sine ticks between beats only when subdivision clicks are on", () => {
  const tones: { type: string; hz: number; at: number }[] = [];
  vi.stubGlobal("AudioContext", class {
    state = "running"; destination = {}; currentTime = 0;
    resume() { return Promise.resolve(); }
    close() { return Promise.resolve(); }
    createGain() { return { gain: { setValueAtTime() {}, exponentialRampToValueAtTime() {} }, connect: (d: unknown) => d }; }
    createOscillator() { const osc = { frequency: { value: 0 }, type: "", connect: (g: unknown) => g, start: (at: number) => tones.push({ type: osc.type, hz: osc.frequency.value, at }), stop() {} }; return osc; }
  });
  // At 600 BPM a 0.1 s horizon holds one compound beat (0.1 s), split in three.
  const { result, rerender } = renderHook((props: { subdivisionClicks: boolean }) => useMetronome({ bpm: 600, beatsPerBar: 1, muted: false, meter: "compound", ...props }), { initialProps: { subdivisionClicks: true } });
  act(() => result.current.toggle());
  expect(tones.map(t => t.type)).toEqual(["square", "sine", "sine"]);
  expect(tones[1].at - tones[0].at).toBeCloseTo(0.1 / 3, 5);
  act(() => result.current.toggle());
  tones.length = 0;
  rerender({ subdivisionClicks: false });
  act(() => result.current.toggle());
  expect(tones.every(t => t.type === "square")).toBe(true);
  act(() => result.current.toggle());
});
