import { describe, expect, it } from "vitest";
import { ListFormat, RelativeTimeFormat, fillNativeGaps } from "./nativeGaps";

// Node has the full ICU: the fallbacks have to read the same.
describe.each(["en-US", "it-IT", "es-ES", "de-DE"])("native gaps, %s", (locale) => {
  it("names days like Intl", () => {
    for (let days = -12; days <= 12; days++) {
      expect(new RelativeTimeFormat(locale).format(days, "day")).toBe(new Intl.RelativeTimeFormat(locale, { numeric: "auto" }).format(days, "day"));
    }
  });
  it("joins lists like Intl", () => {
    for (const items of [[], ["Intro"], ["Intro", "Coda"], ["A", "B", "Coda"], ["Fuga", "Interludio"]]) {
      expect(new ListFormat(locale).format(items)).toBe(new Intl.ListFormat(locale, { type: "conjunction" }).format(items));
    }
  });
});

it("adds the array methods only where missing", () => {
  const native = Array.prototype.toSorted;
  delete (Array.prototype as { toSorted?: unknown }).toSorted;
  fillNativeGaps();
  const source = [3, 1, 2];
  expect(source.toSorted()).toEqual([1, 2, 3]);
  expect(source).toEqual([3, 1, 2]);
  expect(Object.keys([])).toEqual([]);
  Object.defineProperty(Array.prototype, "toSorted", { value: native, writable: true, configurable: true });
});
