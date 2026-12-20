import { expect, it } from "vitest";
import { barMuted, dropoutDecider, dropoutValue, parseDropout } from "./dropout";

it("round-trips both silent bar controls and off", () => {
  for (const value of ["off", "random:strong", "bars:3:2"]) expect(dropoutValue(parseDropout(value))).toBe(value);
});
it("never mutes the first bar and keeps the on/off cycle", () => {
  expect([0, 1, 2, 3, 4, 5].map((b) => barMuted(b, 2, 2))).toEqual([false, false, true, true, false, false]);
});
it("respects run and gap limits", () => {
  const decide = dropoutDecider({ kind: "random", strength: "medium" }, () => 0);
  expect([0, 1, 2, 3, 4, 5, 6].map(decide)).toEqual([false, true, true, false, false, true, true]);
});
it("plays every bar without dropout or when the dice say no", () => {
  expect([0, 1, 2].map(dropoutDecider(undefined))).toEqual([false, false, false]);
  expect([0, 1, 2].map(dropoutDecider({ kind: "random", strength: "strong" }, () => 0.99))).toEqual([false, false, false]);
});
