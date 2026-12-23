import { afterEach, expect, it, vi } from "vitest";
import { act, renderHook } from "@testing-library/react";
import { useMetronome } from "./useMetronome";

afterEach(() => { vi.unstubAllGlobals(); vi.useRealTimers(); vi.restoreAllMocks(); });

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

// Hidden tab: 1.5 s horizon, so a 600 BPM click (0.1 s a beat) schedules several bars at once.
const start = (settings: Partial<Parameters<typeof useMetronome>[0]> = {}) => {
  const tones: { hz: number; at: number }[] = [];
  stubAudio(tones);
  vi.spyOn(document, "hidden", "get").mockReturnValue(true);
  const hook = renderHook(() => useMetronome({ bpm: 600, beatsPerBar: 4, muted: false, ...settings }));
  act(() => hook.result.current.toggle());
  return { tones, hook };
};

it("plays strong, medium, weak and silent beats as written", () => {
  const { tones } = start({ accents: ["strong", "medium", "weak", "mute"] });
  expect(tones.slice(0, 4).map((t) => t.hz)).toEqual([1600, 1350, 1100, 1600]);
});
it("sounds only the offbeats on the offbeat level", () => {
  const { tones } = start({ click: "offbeat", subdivisionClicks: false });
  expect(tones.every((t) => t.hz === 1100)).toBe(true);
  expect(+tones[0].at.toFixed(2)).toBe(0.1);
});
it("counts in one bar first", () => {
  const { tones } = start({ countIn: 1 });
  expect(tones.slice(0, 5).map((t) => t.hz)).toEqual([880, 880, 880, 880, 1600]);
});
it("silences whole bars but keeps scheduling", () => {
  const { tones } = start({ beatsPerBar: 2, dropout: { kind: "bars", on: 1, off: 1 } });
  expect(tones.slice(0, 4).map((t) => +t.at.toFixed(2))).toEqual([0.05, 0.15, 0.45, 0.55]);
});
it("spreads three clicks over two beats in 3:2", () => {
  const { tones } = start({ meter: "3:2", beatsPerBar: 1 });
  expect(tones.filter((t) => t.hz === 660).slice(0, 3).map((t) => +t.at.toFixed(3))).toEqual([0.05, 0.117, 0.183]);
});
it("plays a second voice every N beats", () => {
  const { tones } = start({ polyBeats: 3 });
  expect(tones.filter((t) => t.hz === 660).slice(0, 2).map((t) => +t.at.toFixed(2))).toEqual([0.05, 0.35]);
});
it("counts in again after restart", () => {
  const { tones, hook } = start({ countIn: 1 });
  const before = tones.length;
  act(() => hook.result.current.restart());
  expect(tones[before].hz).toBe(880);
});
it("clears pending pulses on stop and forgets timers that already fired", () => {
  vi.useFakeTimers();
  stubAudio([]);
  vi.spyOn(document, "hidden", "get").mockReturnValue(false);
  const clear = vi.spyOn(window, "clearTimeout");
  const { result } = renderHook(() => useMetronome({ bpm: 60, beatsPerBar: 4, muted: true }));
  act(() => result.current.toggle());
  act(() => vi.advanceTimersByTime(60));
  expect(result.current.pulse).toBe(1);
  clear.mockClear();
  act(() => result.current.toggle());
  expect(clear).not.toHaveBeenCalled();
  act(() => result.current.toggle());
  act(() => result.current.toggle());
  expect(clear).toHaveBeenCalled();
  expect(vi.getTimerCount()).toBe(0);
});

it("plays a cue while stopped", () => {
  const tones: { hz: number; at: number }[] = [];
  stubAudio(tones);
  const { result } = renderHook(() => useMetronome({ bpm: 600, beatsPerBar: 4, muted: false }));
  act(() => result.current.cue());
  expect(tones.map((t) => t.hz)).toEqual([1320, 1320]);
});

it("keeps clicking in the background, where Android stops the timers", () => {
  vi.useFakeTimers();
  const at: number[] = [];
  const ended: (() => void)[] = [];
  const clock = { now: 0 };
  vi.stubGlobal("AudioContext", class {
    state = "running"; destination = {};
    get currentTime() { return clock.now; }
    resume() { return Promise.resolve(); }
    close() { return Promise.resolve(); }
    createGain() { return { gain: { setValueAtTime() {}, exponentialRampToValueAtTime() {} }, connect: (d: unknown) => d }; }
    createOscillator() { return { frequency: { value: 0 }, connect: (g: unknown) => g, start: (when: number) => at.push(when), stop() {}, set onended(done: () => void) { ended.push(done); } }; }
  });
  const { result } = renderHook(() => useMetronome({ bpm: 60, beatsPerBar: 4, muted: false }));
  act(() => result.current.toggle());
  vi.spyOn(document, "hidden", "get").mockReturnValue(true);
  vi.spyOn(document, "visibilityState", "get").mockReturnValue("hidden");
  act(() => { document.dispatchEvent(new Event("visibilitychange")); });
  for (let half = 1; half <= 8; half++) { clock.now = half / 2; act(() => ended.pop()!()); } // no timer runs
  for (const beat of [1, 2, 3, 4]) expect(at.some((when) => Math.abs(when - beat - 0.05) < 1e-6)).toBe(true);
  act(() => result.current.toggle());
  const count = at.length;
  act(() => ended.pop()!());
  expect(at).toHaveLength(count);
});
