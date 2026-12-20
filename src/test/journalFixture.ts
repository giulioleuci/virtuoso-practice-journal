import "fake-indexeddb/auto";
import { vi } from "vitest";
import { db } from "@/infrastructure/dexie/db";

export async function resetJournal() {
  await db.delete();
  await db.open();
}

export async function resetPage() {
  vi.stubGlobal("ResizeObserver", class { observe() {} unobserve() {} disconnect() {} });
  await resetJournal();
}

export const seedSubject = (createdAt = 1_000_000) =>
  db.subjects.add({ name: "Piano", type: "instrument", createdAt });

export async function resetPianoPage() {
  await resetPage();
  return seedSubject(1);
}
