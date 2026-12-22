import { useEffect, useId } from "react";
import { activateKeepAwakeAsync, deactivateKeepAwake } from "expo-keep-awake";

/** Keeps the screen awake while `enabled` is true (practice with the instrument in hand). */
export function useWakeLock(enabled: boolean) {
  const tag = useId();
  useEffect(() => {
    if (!enabled) return;
    void activateKeepAwakeAsync(tag).catch(() => undefined);
    return () => { void Promise.resolve(deactivateKeepAwake(tag)).catch(() => undefined); };
  }, [enabled, tag]);
}
