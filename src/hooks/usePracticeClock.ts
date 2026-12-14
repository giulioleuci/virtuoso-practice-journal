import { useCallback, useEffect, useRef, useState } from "react";

const SLOT_MS = 15000;

/** Elapsed practice ms, read through `read()` so only the caller that shows the time redraws each second. Counts only while not paused and the app is visible; reads timestamps, never counts ticks. `slot` changes every 15 s, for saving. */
export function usePracticeClock(initialMs: number, paused: boolean) {
  const banked = useRef(initialMs);
  const since = useRef<number | null>(null);
  const read = useCallback(() => banked.current + (since.current !== null ? Date.now() - since.current : 0), []);
  const [slot, setSlot] = useState(Math.floor(initialMs / SLOT_MS));
  useEffect(() => {
    const bank = () => { if (since.current !== null) { banked.current += Date.now() - since.current; since.current = null; } };
    const sync = () => { bank(); if (!paused && document.visibilityState === "visible") since.current = Date.now(); setSlot(Math.floor(read() / SLOT_MS)); };
    sync();
    document.addEventListener("visibilitychange", sync);
    const id = window.setInterval(() => setSlot(Math.floor(read() / SLOT_MS)), 1000);
    return () => { bank(); document.removeEventListener("visibilitychange", sync); clearInterval(id); };
  }, [paused, read]);
  return { read, slot };
}
