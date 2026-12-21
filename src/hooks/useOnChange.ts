import { useState } from "react";

/** Runs `fn` during render the first time and whenever a dep changes: for resetting state from props without an effect and its extra paint. `fn` may only set state. */
export function useOnChange(deps: readonly unknown[], fn: () => void) {
  const [prev, setPrev] = useState<readonly unknown[]>();
  if (!prev || prev.length !== deps.length || deps.some((d, i) => !Object.is(d, prev[i]))) {
    setPrev(deps);
    fn();
  }
}
