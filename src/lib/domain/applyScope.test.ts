import { expect, it } from "vitest";
import { inRange, scopeProblem, scopeRange } from "./applyScope";

it("turns each mode into the days it reaches", () => {
  expect(scopeRange({ mode: "next" }, "2026-12-14")).toEqual({ from: "2026-12-15" });
  expect(scopeRange({ mode: "current" }, "2026-12-14")).toEqual({ from: "2026-12-14" });
  expect(scopeRange({ mode: "only" }, "2026-12-14")).toEqual({ from: "2026-12-14", to: "2026-12-14" });
  expect(scopeRange({ mode: "custom", from: "2026-12-20", to: "2026-12-24" }, "2026-12-14")).toEqual({ from: "2026-12-20", to: "2026-12-24" });
});

it("includes both ends of a range and leaves an open end open", () => {
  const range = { from: "2026-12-15", to: "2026-12-16" };
  expect([inRange("2026-12-14", range), inRange("2026-12-15", range), inRange("2026-12-16", range), inRange("2026-12-17", range)]).toEqual([false, true, true, false]);
  expect(inRange("2999-01-01", { from: "2026-12-15" })).toBe(true);
});

it("flags a custom range with no start or a reversed end", () => {
  expect(scopeProblem({ mode: "custom" })).toBe("missing");
  expect(scopeProblem({ mode: "custom", from: "2026-12-20", to: "2026-12-19" })).toBe("inverted");
  expect(scopeProblem({ mode: "next" })).toBeUndefined();
});
