import { beforeEach, expect, it, vi } from "vitest";

const disk = vi.hoisted(() => new Map<string, string>());
const share = vi.hoisted(() => vi.fn());
const picker = vi.hoisted(() => vi.fn());
// Every Expo module resolves to one stand-in under test, so one mock covers the three.
vi.mock("expo-file-system", () => {
  const path = (parts: unknown[]) => parts.map((p) => typeof p === "string" ? p : (p as { uri: string }).uri).join("/");
  class Directory {
    uri: string;
    constructor(...parts: unknown[]) { this.uri = path(parts); }
    get exists() { return [...disk.keys()].some((k) => k.startsWith(this.uri)); }
    create() { disk.set(this.uri, ""); }
    delete() { for (const k of [...disk.keys()]) if (k.startsWith(this.uri)) disk.delete(k); }
  }
  class File {
    uri: string;
    constructor(...parts: unknown[]) { this.uri = path(parts); }
    create() { disk.set(this.uri, ""); }
    write(text: string) { disk.set(this.uri, text); }
    async text() { const text = disk.get(this.uri); if (text === undefined) throw new Error("missing"); return text; }
    delete() { disk.delete(this.uri); }
  }
  return { shareAsync: share, getDocumentAsync: picker, Directory, File, Paths: { cache: "cache", document: "document" } };
});

import { backupFiles } from "./backupFiles";

beforeEach(() => { disk.clear(); share.mockReset().mockResolvedValue(undefined); });

it("shares the export and leaves nothing behind after a wipe", async () => {
  await backupFiles.save("new.csv", "a,b");
  expect(share).toHaveBeenLastCalledWith("cache/exports/new.csv", expect.objectContaining({ mimeType: "text/csv" }));
  backupFiles.wipe();
  expect(disk.size).toBe(0);
});

it("reports a failed share", async () => {
  share.mockRejectedValue(new Error("no share sheet"));
  await expect(backupFiles.save("a.json", "{}")).rejects.toThrow("no share sheet");
});

it("reads the picked backup and removes the picker's copy", async () => {
  disk.set("cache/DocumentPicker/x.json", "backup text");
  picker.mockResolvedValue({ canceled: false, assets: [{ uri: "cache/DocumentPicker/x.json" }] });
  await expect(backupFiles.pick()).resolves.toBe("backup text");
  expect(disk.size).toBe(0);
  picker.mockResolvedValue({ canceled: true, assets: null });
  await expect(backupFiles.pick()).resolves.toBeNull();
});
