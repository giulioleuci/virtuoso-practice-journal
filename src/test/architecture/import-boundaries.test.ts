import { readdir, readFile } from "node:fs/promises";
import { join, relative } from "node:path";
import { describe, expect, it } from "vitest";

const sourceRoot = join(process.cwd(), "src");
const presentationRoots = ["pages", "components", "hooks", "presentation"];

const restrictedImports = [
  { pattern: /(?:\bfrom\s+|\bimport\s*(?:\(\s*)?|\brequire\s*\(\s*)["']dexie(?:["']|\/)/g, label: "dexie" },
  { pattern: /(?:\bfrom\s+|\bimport\s*(?:\(\s*)?|\brequire\s*\(\s*)["']@\/infrastructure(?:\/|["'])/g, label: "@/infrastructure/" },
  { pattern: /(?:\bfrom\s+|\bimport\s*(?:\(\s*)?|\brequire\s*\(\s*)["']@capacitor\/filesystem(?:["']|\/)/g, label: "@capacitor/filesystem" },
];

const restrictedBrowserApis = [
  { pattern: /\bFileReader\b/g, label: "FileReader" },
  { pattern: /\bBlob\b/g, label: "Blob" },
  { pattern: /\bURL\.createObjectURL\b/g, label: "URL.createObjectURL" },
];

describe("presentation import audit helpers", () => {
  it("detects side-effect, dynamic, and CommonJS restricted imports", () => {
    const source = [
      'import "@capacitor/filesystem";',
      'await import("dexie");',
      'require("@/infrastructure/dexie");',
    ].join("\n");

    expect(restrictedLabelsIn(source)).toEqual([
      "dexie",
      "@/infrastructure/",
      "@capacitor/filesystem",
    ]);
  });
});

async function filesIn(directory: string): Promise<string[]> {
  const entries = await readdir(directory, { withFileTypes: true });
  const files = await Promise.all(entries.map(async (entry) => {
    const path = join(directory, entry.name);
    if (entry.isDirectory()) return filesIn(path);
    return isProductionSourceFile(entry.name)
      ? [path]
      : [];
  }));
  return files.flat();
}

function isProductionSourceFile(filename: string): boolean {
  return /\.[cm]?[jt]sx?$/.test(filename) && !/\.(?:test|spec)\.[cm]?[jt]sx?$/.test(filename);
}

function restrictedLabelsIn(source: string): string[] {
  return [...restrictedImports, ...restrictedBrowserApis].flatMap(({ pattern, label }) =>
    Array.from(source.matchAll(pattern), () => label),
  );
}

async function auditPresentationImports(): Promise<Record<string, string[]>> {
  const files = (await Promise.all(presentationRoots.map((root) => filesIn(join(sourceRoot, root))))).flat();
  const violations: Record<string, string[]> = {};

  for (const file of files) {
    const source = await readFile(file, "utf8");
    const labels = restrictedLabelsIn(source);
    if (labels.length) violations[relative(process.cwd(), file)] = labels;
  }

  return violations;
}

describe("presentation import boundaries", () => {
  it("keeps persistence and file APIs out of presentation", async () => {
    expect(await auditPresentationImports()).toEqual({});
  });
});
