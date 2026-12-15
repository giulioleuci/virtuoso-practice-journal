import { afterEach, describe, expect, it, vi } from "vitest";
import { backupFiles } from "./backupFiles";

vi.mock("@capacitor/filesystem", () => ({ Filesystem: { writeFile: () => Promise.reject(new Error("no native filesystem")) } }));

describe("backupFiles", () => {
  afterEach(() => { vi.useRealTimers(); vi.restoreAllMocks(); });

  it("downloads backup content through a temporary object URL", async () => {
    const createObjectURL = vi.fn(() => "blob:backup");
    const revokeObjectURL = vi.fn();
    Object.defineProperty(URL, "createObjectURL", { value: createObjectURL, configurable: true });
    Object.defineProperty(URL, "revokeObjectURL", { value: revokeObjectURL, configurable: true });
    const click = vi.spyOn(HTMLAnchorElement.prototype, "click").mockImplementation(() => undefined);
    vi.useFakeTimers();

    await backupFiles.save("backup.json", "{\"version\":2}");

    expect(createObjectURL).toHaveBeenCalledOnce();
    expect(click).toHaveBeenCalledOnce();
    expect(revokeObjectURL).not.toHaveBeenCalled();
    vi.advanceTimersByTime(10_000);
    expect(revokeObjectURL).toHaveBeenCalledWith("blob:backup");
  });

  it("reads selected backup text and returns null when picker is cancelled", async () => {
    const click = vi.spyOn(HTMLInputElement.prototype, "click").mockImplementation(function () {
      Object.defineProperty(this, "files", { value: [new File(["backup text"], "backup.json")], configurable: true });
      this.onchange?.(new Event("change"));
    });
    await expect(backupFiles.pick()).resolves.toBe("backup text");
    expect(click).toHaveBeenCalledOnce();
  });
});
