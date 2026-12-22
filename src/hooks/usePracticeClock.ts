import { useCallback, useEffect, useRef, useState } from "react";
import { appHidden, onAppVisibility } from "@/ui/app";

const SLOT_MS = 15000;

/** Elapsed practice ms, read through `read()` (pass it the time when reading in render, or the React Compiler keeps the first answer) so only the caller that shows the time redraws each second. Counts only while not paused and the app is visible; reads timestamps, never counts ticks. `slot` changes every 15 s, for saving. */
export function usePracticeClock(initialMs: number, paused: boolean) {
  const banked = useRef(initialMs);
  const since = useRef<number | null>(null);
  const read = useCallback((now = Date.now()) => banked.current + (since.current !== null ? Math.max(0, now - since.current) : 0), []);
  const [slot, setSlot] = useState(Math.floor(initialMs / SLOT_MS));
  useEffect(() => {
    const bank = () => { if (since.current !== null) { banked.current += Date.now() - since.current; since.current = null; } };
    const sync = () => { bank(); if (!paused && !appHidden()) since.current = Date.now(); setSlot(Math.floor(read() / SLOT_MS)); };
    sync();
    const unsubscribe = onAppVisibility(sync);
    const id = setInterval(() => setSlot(Math.floor(read() / SLOT_MS)), 1000);
    return () => { bank(); unsubscribe(); clearInterval(id); };
  }, [paused, read]);
  return { read, slot };
}
