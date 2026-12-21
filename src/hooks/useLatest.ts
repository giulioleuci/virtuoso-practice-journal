import { useLayoutEffect, useRef } from "react";

/** Ref holding the latest value, updated after commit so render stays pure. Read it from handlers and effects, never in render. */
export function useLatest<T>(value: T) {
  const ref = useRef(value);
  useLayoutEffect(() => { ref.current = value; });
  return ref;
}
