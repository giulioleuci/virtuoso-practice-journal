import { readdir, readFile } from "node:fs/promises";
import path from "node:path";
import { describe, expect, it } from "vitest";

const domainRoot = path.resolve(__dirname);
const prohibitedImports = [
  /from\s+["']react["']/,
  /from\s+["']dexie(?:-[^"']+)?["']/,
  /\bwindow\s*(?:\.|\[)/,
  /\bdocument\b/,
  /\bnavigator\b/,
];

async function sourceFilesIn(directory: string): Promise<string[]> {
  const entries = await readdir(directory, { withFileTypes: true });
  const files = await Promise.all(entries.map(async (entry) => {
    const entryPath = path.join(directory, entry.name);
    if (entry.isDirectory()) return sourceFilesIn(entryPath);
    return entry.name.endsWith(".ts") && !entry.name.endsWith(".test.ts") ? [entryPath] : [];
  }));
  return files.flat();
}

describe("domain boundaries", () => {
  it("keeps domain contracts free of framework, persistence, and browser APIs", async () => {
    const sources = await Promise.all((await sourceFilesIn(domainRoot)).map((file) => readFile(file)));
    const violations = sources.flatMap((source) => {
      const text = source.toString();
      return prohibitedImports.filter((pattern) => pattern.test(text)).map(String);
    });

    expect(violations).toEqual([]);
  });
});
