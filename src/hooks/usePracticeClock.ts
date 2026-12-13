import { useEffect, useRef, useState } from "react";

/** Elapsed practice ms. Counts only while not paused and the app is visible; reads timestamps, never counts ticks. */
export function usePracticeClock(initialMs: number, paused: boolean): number {
  const banked = useRef(initialMs);
  const since = useRef<number | null>(null);
  const [, redraw] = useState(0);
  useEffect(() => {
    const bank = () => { if (since.current !== null) { banked.current += Date.now() - since.current; since.current = null; } };
    const sync = () => { bank(); if (!paused && document.visibilityState === "visible") since.current = Date.now(); redraw((n) => n + 1); };
    sync();
    document.addEventListener("visibilitychange", sync);
    const id = window.setInterval(() => redraw((n) => n + 1), 1000);
    return () => { bank(); document.removeEventListener("visibilitychange", sync); clearInterval(id); };
  }, [paused]);
  return banked.current + (since.current !== null ? Date.now() - since.current : 0);
}
