/** The browser globals the data layer is written against. */
import "expo-sqlite/localStorage/install";
import "fake-indexeddb/auto";
import { randomUUID } from "expo-crypto";
import { fillNativeGaps } from "./lib/nativeGaps";

fillNativeGaps();

const g = globalThis as unknown as { crypto?: { randomUUID?: () => string } };
g.crypto ??= {};
g.crypto.randomUUID ??= randomUUID;

// React Native's `setImmediate` is a microtask. fake-indexeddb needs a real task between requests,
// or a transaction commits while Dexie is still writing into it (PrematureCommitError). A timer is a
// task too, but each one waits for the timing module: rebuilding the database at launch took half a
// minute. React Native's own scheduler runs tasks back to back.
const runtime = globalThis as unknown as {
  setImmediate: unknown; clearImmediate: unknown;
  nativeRuntimeScheduler?: { unstable_NormalPriority: number; unstable_scheduleCallback(priority: number, task: () => void): unknown; unstable_cancelCallback(handle: unknown): void };
};
const scheduler = runtime.nativeRuntimeScheduler;
runtime.setImmediate = (task: (...args: unknown[]) => void, ...args: unknown[]) =>
  scheduler ? scheduler.unstable_scheduleCallback(scheduler.unstable_NormalPriority, () => task(...args)) : setTimeout(task, 0, ...args);
// The native cancel crashes on anything but one of its own task handles.
runtime.clearImmediate = (handle: unknown) => { if (!scheduler) clearTimeout(handle as never); else if (handle && typeof handle === "object") scheduler.unstable_cancelCallback(handle); };
