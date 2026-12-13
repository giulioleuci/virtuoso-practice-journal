import { useProfile } from "./useEntities";
import { DEFAULT_SKIP_LEVELS, DEFAULT_SKIP_RUN_DAYS, DEFAULT_SKIP_WINDOW, type SkipSettings } from "@/domain/logic/skipAlert";

/** Settings values that a series or routine without its own falls back on. */
export function useSkipFallback(): Required<SkipSettings> {
  const profile = useProfile();
  return { skipLevels: profile?.skipLevels ?? DEFAULT_SKIP_LEVELS, skipWindow: profile?.skipWindow ?? DEFAULT_SKIP_WINDOW, skipRunDays: profile?.skipRunDays ?? DEFAULT_SKIP_RUN_DAYS };
}
