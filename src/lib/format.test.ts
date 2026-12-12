import { expect, it } from "vitest";
import { formatClock } from "./format";

it("formats a clock as m:ss, or h:mm:ss from one hour", () => {
  expect(formatClock(65000)).toBe("1:05");
  expect(formatClock(3_725_000)).toBe("1:02:05");
});

it("builds a title from a technique spec", async () => {
  const { translate } = await import("./i18n");
  const { techniqueTitle } = await import("./format");
  const t = (key: string, vars?: Record<string, string | number>) => translate("en", key, vars);
  expect(techniqueTitle({ family: "scale", tonic: "D", type: "major" }, t)).toBe("D major scale");
  expect(techniqueTitle({ family: "cadence", tonic: "Bb", type: "perfect", minor: true }, t)).toBe("Perfect cadence in B♭ minor");
});
