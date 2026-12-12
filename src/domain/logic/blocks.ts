export type BlockPhase = { kind: "block" | "break"; index: number; round: number } | { kind: "done" };

/** After a block comes a break (when there is one) and then the next section's block, round after round; nothing follows the very last block. */
export function nextPhase(phase: BlockPhase, count: number, rounds: number, breakMinutes: number): BlockPhase {
  if (phase.kind === "done") return phase;
  const advance = (): BlockPhase => phase.index + 1 < count ? { kind: "block", index: phase.index + 1, round: phase.round } : { kind: "block", index: 0, round: phase.round + 1 };
  if (phase.kind === "break") return advance();
  if (phase.index === count - 1 && phase.round === rounds - 1) return { kind: "done" };
  return breakMinutes > 0 ? { kind: "break", index: phase.index, round: phase.round } : advance();
}
