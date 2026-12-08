import { CLICK_LEVELS, type ClickLevel, type Meter } from "../constants/clickLevels";

export const clickRank = (level: ClickLevel | undefined): number => level ? CLICK_LEVELS.indexOf(level) : 0;

/** Does the metronome sound on this beat? `beat` is 0-based from start. */
export function audible(beat: number, beatsPerBar: number, level: ClickLevel | undefined): boolean {
  const pos = beat % beatsPerBar;
  switch (level) {
    case "1-3": return pos === 0 || (beatsPerBar === 4 && pos === 2);
    case "first": return pos === 0;
    case "bar2": return beat % (beatsPerBar * 2) === 0;
    case "bar4": return beat % (beatsPerBar * 4) === 0;
    case "none": return false;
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
export const meterGroups = (meter: Meter = "simple"): number[] => meter === "simple" ? [2] : meter === "compound" ? [3] : meter.split("+").map(Number);

/** An irregular meter fixes the bar to its groups; otherwise the chosen beats per bar apply. */
export const barBeats = (meter: Meter | undefined, beatsPerBar: number): number => meter && meter.includes("+") ? meterGroups(meter).length : beatsPerBar;

/** Subdivisions of beat `beat` (0-based). */
export const beatSubdivisions = (meter: Meter | undefined, beat: number): number => { const groups = meterGroups(meter); return groups[((beat % groups.length) + groups.length) % groups.length]; };

/** Seconds of beat `beat`. BPM counts beats; in irregular bars it counts the two-subdivision beat, so a group of three lasts one and a half. */
export const beatSeconds = (meter: Meter | undefined, beat: number, bpm: number): number =>
  beatSubdivisions(meter, beat) * 60 / bpm / (meter === "compound" ? 3 : 2);
