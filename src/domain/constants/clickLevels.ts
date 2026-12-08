/** Metronome support ladder, most support to least. */
export const CLICK_LEVELS = ["all", "1-3", "first", "bar2", "bar4", "none"] as const;

export type ClickLevel = typeof CLICK_LEVELS[number];

/** Beat subdivision: simple (2), compound (3) or an irregular bar of 5 or 7 subdivisions grouped in 2s and 3s. */
export const METERS = ["simple", "compound", "2+3", "3+2", "2+2+3", "3+2+2", "2+3+2"] as const;

export type Meter = typeof METERS[number];
