import { useEffect, useRef } from "react";
import { BackHandler } from "react-native";
import { toast } from "@/ui/toast";
import { canGoBack, useNavigate } from "@/ui/router";
import { useLatest } from "./useLatest";

const EXIT_PROMPT_WINDOW_MS = 2000;

/**
 * The Android back button: `backStep`, else the previous screen, else a second press within 2s exits.
 * Open dialogs are native modals and close themselves before this runs.
 */
export function useAndroidBackButton(exitPromptText: string, backStep?: () => boolean): void {
  const lastPressRef = useRef(0);
  const step = useLatest(backStep);
  const navigate = useLatest(useNavigate());
  useEffect(() => {
    const subscription = BackHandler.addEventListener("hardwareBackPress", () => {
      if (step.current?.()) return true;
      if (canGoBack()) { void navigate.current(-1); return true; }
      const now = Date.now();
      if (now - lastPressRef.current < EXIT_PROMPT_WINDOW_MS) return false; // the system closes the app
      lastPressRef.current = now;
      toast(exitPromptText, { duration: EXIT_PROMPT_WINDOW_MS });
      return true;
    });
    return () => subscription.remove();
  }, [exitPromptText, step, navigate]);
}
