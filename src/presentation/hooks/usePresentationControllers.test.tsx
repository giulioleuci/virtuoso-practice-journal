import { act, renderHook } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";
import { useSessionSubmission } from "./usePresentationControllers";

describe("useSessionSubmission", () => {
  it("resets error, submits through command, and records a failed submission", async () => {
    const command = vi.fn()
      .mockResolvedValueOnce(undefined)
      .mockRejectedValueOnce(new Error("save failed"));
    const { result } = renderHook(() => useSessionSubmission(command));

    await act(async () => { await result.current.submit("first"); });
    expect(command).toHaveBeenCalledWith("first");
    expect(result.current.error).toBeNull();

    await act(async () => { await result.current.submit("second"); });
    expect(result.current.error).toBe("save failed");
  });
});
