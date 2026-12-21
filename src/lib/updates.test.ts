import { expect, it } from "vitest";
import { isNewer } from "./updates";

it("compares semver numerically", () => {
  expect(isNewer("v0.10.0", "0.9.5")).toBe(true);
  expect(isNewer("v1.0.0", "1.0.0")).toBe(false);
  expect(isNewer("0.1.0", "0.1.1")).toBe(false);
});
