import { useEffect, useRef } from "react";

/** Runs `onDone` once when the clock reaches `endAt`. Checked against the clock every 250 ms, so a hidden or throttled tab catches up; never redraws, whoever shows the time reads it itself. */
export function useCountdown(endAt: number | undefined, onDone: () => void): void {
  const done = useRef(onDone);
  done.current = onDone;
  useEffect(() => {
    if (endAt === undefined) return;
    let fired = false;
    const tick = () => { if (!fired && Date.now() >= endAt) { fired = true; done.current(); } };
    tick();
    const id = window.setInterval(tick, 250);
    return () => clearInterval(id);
  }, [endAt]);
}
