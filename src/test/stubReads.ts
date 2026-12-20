import { vi } from "vitest";
import { presentationReads } from "@/lib/applicationCommands";

/** Stubs stored data by operation name; `notify` changes it and fires the live-read subscription. */
export function stubReads(values: Map<string, unknown>) {
  let listener: (() => void) | undefined;
  vi.spyOn(presentationReads, "read").mockImplementation(((operation: string) => Promise.resolve(values.get(operation))) as typeof presentationReads.read);
  vi.spyOn(presentationReads, "watch").mockImplementation((reader, next, error) => {
    listener = () => void reader().then(next, error);
    listener();
    return () => { listener = undefined; };
  });
  return {
    notify(updates: Record<string, unknown>) {
      for (const [operation, value] of Object.entries(updates)) values.set(operation, value);
      listener?.();
    },
  };
}
