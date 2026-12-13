import { useEffect, useState } from "react";

/** Eases from `from` to `target` over `ms`; jumps straight to `target` under reduced motion. */
export function useTweenedNumber(target: number, from: number, ms = 600): number {
  const reduced = typeof window !== "undefined" && !!window.matchMedia?.("(prefers-reduced-motion: reduce)").matches;
  const [value, setValue] = useState(reduced ? target : from);
  useEffect(() => {
    if (reduced) return setValue(target);
    const start = performance.now();
    let id = requestAnimationFrame(function frame(now) {
      const p = Math.min(1, (now - start) / ms);
      setValue(from + (target - from) * (1 - (1 - p) ** 3));
      if (p < 1) id = requestAnimationFrame(frame);
    });
    return () => cancelAnimationFrame(id);
  }, [target, from, ms, reduced]);
  return value;
}
