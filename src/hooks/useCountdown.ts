import { useEffect, useRef, useState } from "react";

/** Remaining ms until `endAt` (undefined while there is no end). Read from the clock every 250 ms, so a hidden or throttled tab catches up; `onDone` runs once. */
export function useCountdown(endAt: number | undefined, onDone: () => void): number | undefined {
  const [now, setNow] = useState(Date.now());
  const done = useRef(onDone);
  done.current = onDone;
  useEffect(() => {
    if (endAt === undefined) return;
    let fired = false;
    const tick = () => { setNow(Date.now()); if (!fired && Date.now() >= endAt) { fired = true; done.current(); } };
    tick();
    const id = window.setInterval(tick, 250);
    return () => clearInterval(id);
  }, [endAt]);
  return endAt === undefined ? undefined : Math.max(0, endAt - now);
}
