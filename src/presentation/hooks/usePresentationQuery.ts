import { useEffect, useState } from "react";
import { presentationReads } from "@/lib/applicationCommands";
import type { ReadOperation, ReadParameters, ReadResult } from "@/lib/applicationCommands";

/** In-memory last-known results so revisited pages render instantly (stale-while-revalidate). */
export const presentationCache = new Map<string, unknown>();

/** Reads whose last result survives a restart (small, plain JSON): the first paint shows it, the live read then replaces it. One entry per read, so storage stays bounded. */
const PERSISTED = new Set<string>(["profile.current", "subjects.active", "tasks.diaryDate", "tasks.progress", "tasks.skipAlerts"]);
const storageKey = (operation: string) => `read:${operation}`;
function lastKnown(operation: string, cacheKey: string): unknown {
  if (presentationCache.has(cacheKey)) return presentationCache.get(cacheKey);
  if (!PERSISTED.has(operation)) return undefined;
  try { const saved = JSON.parse(localStorage.getItem(storageKey(operation)) ?? "null"); return saved?.key === cacheKey ? saved.value : undefined; } catch { return undefined; }
}

/** Live named read: re-reads whenever stored data changes. */
export function usePresentationRead<K extends ReadOperation>(operation: K, parameters?: ReadParameters<K>): ReadResult<K> | undefined {
  type T = ReadResult<K>;
  const parameterKey = JSON.stringify(parameters ?? []);
  const cacheKey = `${operation}|${parameterKey}`;
  const [state, setState] = useState<{ key: string; value: T | undefined }>(() => ({
    key: cacheKey,
    value: lastKnown(operation, cacheKey) as T | undefined,
  }));
  useEffect(() => presentationReads.watch(
    () => presentationReads.read(operation, parameters),
    value => {
      presentationCache.set(cacheKey, value);
      if (PERSISTED.has(operation)) try { localStorage.setItem(storageKey(operation), JSON.stringify({ key: cacheKey, value })); } catch { /* storage full or blocked: only the first paint after a restart loses it */ }
      setState({ key: cacheKey, value });
    },
    error => setState(() => { throw error; }),
  // parameterKey keeps inline parameter arrays from resubscribing.
  // eslint-disable-next-line react-hooks/exhaustive-deps
  ), [operation, parameterKey]);

  if (state.key !== cacheKey) return lastKnown(operation, cacheKey) as T | undefined;
  return state.value;
}

/** Live read through an arbitrary reader; `undefined` while a new dependency set is loading. */
export function usePresentationReader<T>(reader: () => Promise<T>, dependencies: readonly unknown[] = []): T | undefined {
  const [state, setState] = useState<{ key: string; value: T }>();
  const dependencyKey = JSON.stringify(dependencies);

  useEffect(() => presentationReads.watch(
    reader,
    value => setState({ key: dependencyKey, value }),
    error => setState(() => { throw error; }),
  // dependencyKey keeps inline readers from resubscribing on every render.
  // eslint-disable-next-line react-hooks/exhaustive-deps
  ), [dependencyKey]);

  return state?.key === dependencyKey ? state.value : undefined;
}
