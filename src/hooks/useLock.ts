import { useCallback, useRef, useState } from "react";

/** The "saving" flag of a write: `set(true)` answers false when one is already running, also for a second tap that lands before the redraw. */
export function useLock() {
  const [locked, show] = useState(false);
  const held = useRef(false);
  const set = useCallback((next: boolean) => {
    if (next && held.current) return false;
    held.current = next;
    show(next);
    return true;
  }, []);
  return [locked, set] as const;
}
