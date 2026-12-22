import { useEffect } from "react";
import { appHidden, onAppVisibility } from "@/ui/app";
import { applicationCommands } from "@/lib/applicationCommands";

/** Writes the next stretch of recurring and routine tasks on launch and whenever the app comes back to the foreground. */
export function useScheduleTopUp(): void {
  useEffect(() => {
    const run = () => { applicationCommands.schedule.extend().catch(() => undefined); };
    if (!appHidden()) run();
    return onAppVisibility((hidden) => { if (!hidden) run(); });
  }, []);
}
