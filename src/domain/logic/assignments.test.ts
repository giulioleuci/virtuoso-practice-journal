import { describe, expect, it } from "vitest";
import { isOpenAssignment } from "./assignments";

const tasks = new Map([[1, { done: true }], [2, { done: false }]]);

describe("assignments", () => {
  it("stays open while any linked task is pending", () => {
    expect(isOpenAssignment({ taskIds: [] }, tasks)).toBe(true);
    expect(isOpenAssignment({ taskIds: [1] }, tasks)).toBe(false);
    expect(isOpenAssignment({ taskIds: [1, 2] }, tasks)).toBe(true);
    expect(isOpenAssignment({ taskIds: [2], ignored: true }, tasks)).toBe(false);
  });
});
