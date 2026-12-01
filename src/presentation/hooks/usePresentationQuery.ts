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
  useEffect(() => {
    let active = true;
    let latest = 0;
    const load = () => {
      const request = ++latest;
      presentationReads.read(operation, parameters).then(value => {
        if (!active || request !== latest) return;
        presentationCache.set(cacheKey,value);
        setState({ key: cacheKey,value });
      }, error => {
        if (active && request === latest) setState(() => { throw error; });
      });
    };
    load();
    const unsubscribe = presentationReads.subscribe(load);
    return () => { active = false; unsubscribe(); };
  // parameterKey keeps inline parameter arrays from resubscribing.
  // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [operation,parameterKey]);

  if (state.key !== cacheKey) return presentationCache.get(cacheKey) as T | undefined;
  return state.value;
}

/** Live read through an arbitrary reader; `undefined` while a new dependency set is loading. */
export function usePresentationReader<T>(reader: () => Promise<T>, dependencies: readonly unknown[] = []): T | undefined {
  const [state, setState] = useState<{ key: string; value: T }>();
  const dependencyKey = JSON.stringify(dependencies);

  useEffect(() => {
    let active = true;
    const load = () => {
      void reader().then(value => {
        if (active) setState({ key: dependencyKey, value });
      }, error => {
        if (active) setState(() => { throw error; });
      });
    };
    load();
    const unsubscribe = presentationReads.subscribe(load);
    return () => { active = false; unsubscribe(); };
  // dependencyKey keeps inline readers from resubscribing on every render.
  // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [dependencyKey]);

  return state?.key === dependencyKey ? state.value : undefined;
}
