export const PITCHES = ["C", "C#", "Db", "D", "D#", "Eb", "E", "F", "F#", "Gb", "G", "G#", "Ab", "A", "A#", "Bb", "B"] as const;
export type Pitch = typeof PITCHES[number];

export const TECHNIQUE_FAMILIES = ["scale", "arpeggio", "cadence"] as const;
export type TechniqueFamily = typeof TECHNIQUE_FAMILIES[number];

export const SCALE_TYPES = ["major", "naturalMinor", "harmonicMinor", "melodicMinor", "chromatic", "majorPentatonic", "minorPentatonic", "blues", "wholeTone", "dorian", "mixolydian"] as const;
export const ARPEGGIO_TYPES = ["major", "minor", "diminished", "augmented", "dominant7", "major7", "minor7", "halfDiminished7", "diminished7"] as const;
export const CADENCE_TYPES = ["perfect", "plagal", "half", "deceptive"] as const;
export const TECHNIQUE_TYPES: Record<TechniqueFamily, readonly string[]> = { scale: SCALE_TYPES, arpeggio: ARPEGGIO_TYPES, cadence: CADENCE_TYPES };

/** A scale, arpeggio or cadence in a key, with the musician's variants (the subject's practice modifiers). */
export interface TechniqueSpec {
  family: TechniqueFamily;
  tonic: Pitch;
  type: string;
  /** Cadences only: the key's mode. */
  minor?: boolean;
  modifiers?: string[];
}

/** Circle of fifths from the top, clockwise. Index = steps away from C (major) or A (minor). */
export const MAJOR_CIRCLE: Pitch[] = ["C", "G", "D", "A", "E", "B", "F#", "Db", "Ab", "Eb", "Bb", "F"];
export const MINOR_CIRCLE: Pitch[] = ["A", "E", "B", "F#", "C#", "G#", "D#", "Bb", "F", "C", "G", "D"];

const MINOR_TYPES = new Set(["naturalMinor", "harmonicMinor", "melodicMinor", "minorPentatonic", "minor", "minor7"]);
export const isMinorSpec = (spec: TechniqueSpec): boolean => spec.family === "cadence" ? !!spec.minor : MINOR_TYPES.has(spec.type);

/** Signature (sharps positive, flats negative), relative key and the I-IV-V chords; undefined for a tonic off the circle. */
export function keyInfo(tonic: Pitch, minor: boolean): { signature: number; relative: Pitch; chords: { one: Pitch; four: Pitch; five: Pitch } } | undefined {
  const circle = minor ? MINOR_CIRCLE : MAJOR_CIRCLE;
  const i = circle.indexOf(tonic);
  if (i < 0) return undefined;
  return { signature: i <= 6 ? i : i - 12, relative: (minor ? MAJOR_CIRCLE : MINOR_CIRCLE)[i], chords: { one: tonic, four: circle[(i + 11) % 12], five: circle[(i + 1) % 12] } };
}
