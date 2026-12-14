import { useEffect, useState } from "react";
import { presentationReads } from "@/lib/applicationCommands";
import type { ReadOperation, ReadParameters, ReadResult } from "@/lib/applicationCommands";

/** In-memory last-known results so revisited pages render instantly (stale-while-revalidate). */
export const presentationCache = new Map<string, unknown>();

/** Live named read: re-reads whenever stored data changes. */
export function usePresentationRead<K extends ReadOperation>(operation: K, parameters?: ReadParameters<K>): ReadResult<K> | undefined {
  type T = ReadResult<K>;
  const parameterKey = JSON.stringify(parameters ?? []);
  const cacheKey = `${operation}|${parameterKey}`;
  const [state, setState] = useState<{ key: string; value: T | undefined }>(() => ({
    key: cacheKey,
    value: presentationCache.get(cacheKey) as T | undefined,
  }));
  useEffect(() => presentationReads.watch(
    () => presentationReads.read(operation, parameters),
    value => { presentationCache.set(cacheKey, value); setState({ key: cacheKey, value }); },
    error => setState(() => { throw error; }),
  // parameterKey keeps inline parameter arrays from resubscribing.
  // eslint-disable-next-line react-hooks/exhaustive-deps
  ), [operation, parameterKey]);

  if (state.key !== cacheKey) return presentationCache.get(cacheKey) as T | undefined;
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
