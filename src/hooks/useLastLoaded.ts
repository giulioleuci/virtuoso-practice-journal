import { useState } from "react";
import { useOnChange } from "./useOnChange";

/** `value`, or the last one loaded while the next is on its way: changing page or period never blanks what is on screen. */
export function useLastLoaded<T>(value: T | undefined): T | undefined {
  const [last, setLast] = useState(value);
  useOnChange([value], () => { if (value !== undefined) setLast(value); });
  return value ?? last;
}
