import { expect, it } from "vitest";
import { formatClock } from "./format";

it("formats a clock as m:ss, or h:mm:ss from one hour", () => {
  expect(formatClock(65000)).toBe("1:05");
  expect(formatClock(3_725_000)).toBe("1:02:05");
});
