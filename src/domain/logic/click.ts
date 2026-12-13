import { ACCENTS, CLICK_LEVELS, type BeatAccent, type ClickLevel, type Meter } from "../constants/clickLevels";

export const clickRank = (level: ClickLevel | undefined): number => Math.max(0, CLICK_LEVELS.indexOf(level as never)); // offbeat is not on the ladder: full support

/** Does the metronome sound on this beat? `beat` is 0-based from start. */
export function audible(beat: number, beatsPerBar: number, level: ClickLevel | undefined): boolean {
  const pos = beat % beatsPerBar;
  switch (level) {
    case "1-3": return pos === 0 || (beatsPerBar === 4 && pos === 2);
    case "first": return pos === 0;
    case "bar2": return beat % (beatsPerBar * 2) === 0;
    case "bar4": return beat % (beatsPerBar * 4) === 0;
    case "none": case "offbeat": return false;
    default: return true;
  }
}

const UP: Partial<Record<ClickLevel, ClickLevel>> = { all: "first", "1-3": "first", first: "bar2", bar2: "bar4", bar4: "none" };
const DOWN: Partial<Record<ClickLevel, ClickLevel>> = { none: "bar4", bar4: "bar2", bar2: "first", "1-3": "all" };

/** One step along the ladder; undefined = no step. */
export function stepClick(level: ClickLevel | undefined, direction: "up" | "down", beatsPerBar?: number): ClickLevel | undefined {
  const l = level ?? "all";
  if (direction === "up") return UP[l];
  return l === "first" ? (beatsPerBar === 4 ? "1-3" : "all") : DOWN[l];
}

/** Subdivisions of each beat in the meter's cycle: one beat for simple/compound, one per group for irregular bars. */
const GROUPS: Partial<Record<Meter, number[]>> = { simple: [2], compound: [3], sixteenths: [4], sextuplets: [6], "3:2": [1] };
export const meterGroups = (meter: Meter = "simple"): number[] => GROUPS[meter] ?? meter.split("+").map(Number);

/** An irregular meter fixes the bar to its groups; otherwise the chosen beats per bar apply. */
export const barBeats = (meter: Meter | undefined, beatsPerBar: number): number => meter && meter.includes("+") ? meterGroups(meter).length : beatsPerBar;

/** Subdivisions of beat `beat` (0-based). */
export const beatSubdivisions = (meter: Meter | undefined, beat: number): number => { const groups = meterGroups(meter); return groups[((beat % groups.length) + groups.length) % groups.length]; };

/** Seconds of beat `beat`. BPM counts beats; in irregular bars it counts the two-subdivision beat, so a group of three lasts one and a half. */
export const beatSeconds = (meter: Meter | undefined, beat: number, bpm: number): number =>
  beatSubdivisions(meter, beat) * 60 / bpm / (meter?.includes("+") ? 2 : meterGroups(meter)[0]);

/** Loudness of beat `beat`; accents that do not match the bar fall back to a strong downbeat over weak beats. */
export const accentAt = (beat: number, beatsPerBar: number, accents?: readonly BeatAccent[]): BeatAccent =>
  accents?.length === beatsPerBar ? accents[beat % beatsPerBar] : beat % beatsPerBar === 0 ? "strong" : "weak";

export const nextAccent = (a: BeatAccent): BeatAccent => ACCENTS[(ACCENTS.indexOf(a) + 1) % ACCENTS.length];

/** Beats of a count-in: whole bars, or four beats when the bar has a single beat. */
export const countInBeats = (bars: number, beatsPerBar: number): number => bars <= 0 ? 0 : beatsPerBar === 1 ? 4 : bars * beatsPerBar;
