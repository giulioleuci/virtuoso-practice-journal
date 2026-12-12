/** Metronome support ladder, most support to least. */
export const CLICK_LEVELS = ["all", "1-3", "first", "bar2", "bar4", "none"] as const;

/** Everything the click can be set to: the ladder plus a click that sounds only between the beats. */
export const CLICK_CHOICES = [...CLICK_LEVELS, "offbeat"] as const;

export type ClickLevel = typeof CLICK_CHOICES[number];

/** Beat subdivision: simple (2), compound (3), sixteenths (4), sextuplets (6), quarter-note triplets (3:2) or an irregular bar of 5 or 7 subdivisions grouped in 2s and 3s. */
export const METERS = ["simple", "compound", "sixteenths", "sextuplets", "3:2", "2+3", "3+2", "2+2+3", "3+2+2", "2+3+2"] as const;

export type Meter = typeof METERS[number];

/** Loudness of one beat; tapping a beat cycles through these in order. */
export const ACCENTS = ["strong", "medium", "weak", "mute"] as const;
export type BeatAccent = typeof ACCENTS[number];

export const ACCENT_PATTERNS = {
  backbeat: ["weak", "strong", "weak", "strong"],
  waltz: ["strong", "weak", "weak"],
  sixEight: ["strong", "weak", "weak", "medium", "weak", "weak"],
} as const;

export const BEAT_CHOICES = [1, 2, 3, 4, 5, 6, 7, 8, 9, 12] as const;

export const DROPOUT_STRENGTHS = ["light", "medium", "strong"] as const;
export type DropoutStrength = typeof DROPOUT_STRENGTHS[number];

/** Silent bars: a fixed on/off cycle of bars, or random bars of a given strength. */
export type Dropout = { kind: "bars"; on: number; off: number } | { kind: "random"; strength: DropoutStrength };

export const DROPOUT_BARS = [[1, 1], [2, 2], [4, 4], [3, 1]] as const;
