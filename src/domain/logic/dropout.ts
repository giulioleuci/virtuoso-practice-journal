import type { Dropout, DropoutStrength } from "../constants/clickLevels";

/** Fixed pattern: `on` bars play, then `off` bars are silent. */
export const barMuted = (bar: number, on: number, off: number): boolean => bar % (on + off) >= on;

export const DROPOUT_PRESETS: Record<DropoutStrength, { probability: number; maxRun: number; minGap: number }> = {
  light: { probability: 0.2, maxRun: 1, minGap: 3 },
  medium: { probability: 0.35, maxRun: 2, minGap: 2 },
  strong: { probability: 0.5, maxRun: 3, minGap: 1 },
};

/** Call once per bar, in order. Random mode never mutes bar 0, caps a run of silent bars and plays a minimum gap between runs. */
export function dropoutDecider(dropout: Dropout | undefined, rand: () => number = Math.random): (bar: number) => boolean {
  if (!dropout) return () => false;
  if (dropout.kind === "bars") return (bar) => barMuted(bar, dropout.on, dropout.off);
  const { probability, maxRun, minGap } = DROPOUT_PRESETS[dropout.strength];
  let run = 0;
  let gap = Infinity; // no gap is required before the first run
  return (bar) => {
    const muted = bar > 0 && run < maxRun && (run > 0 || gap >= minGap) && rand() < probability;
    if (muted) { run++; gap = 0; } else { gap = run > 0 ? 1 : gap + 1; run = 0; }
    return muted;
  };
}
