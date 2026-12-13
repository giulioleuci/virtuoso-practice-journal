import { expect, it } from "vitest";
import { nextPhase, type BlockPhase } from "./blocks";

const walk = (count: number, rounds: number, breakMinutes: number) => {
  const seen: string[] = [];
  let phase: BlockPhase = { kind: "block", index: 0, round: 0 };
  while (phase.kind !== "done") { seen.push(`${phase.kind}${phase.index}r${phase.round}`); phase = nextPhase(phase, count, rounds, breakMinutes); }
  return seen;
};

it("repeats the blocks for each round and ends after the last", () => {
  expect(walk(2, 2, 0)).toEqual(["block0r0", "block1r0", "block0r1", "block1r1"]);
});
it("puts a break after every block except the very last", () => {
  expect(walk(2, 1, 5)).toEqual(["block0r0", "break0r0", "block1r0"]);
  expect(walk(1, 2, 1)).toEqual(["block0r0", "break0r0", "block0r1"]);
});
it("stays done", () => expect(nextPhase({ kind: "done" }, 2, 1, 0)).toEqual({ kind: "done" }));
