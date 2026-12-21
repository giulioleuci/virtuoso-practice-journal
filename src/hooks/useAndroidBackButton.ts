import { useEffect, useRef } from "react";
import { toast } from "sonner";
import { isAndroid, isNative } from "@/lib/platform";
import { useLatest } from "./useLatest";

const EXIT_PROMPT_WINDOW_MS = 2000;

/**
 * Wires the Android hardware back button to navigate browser history when
 * possible, and otherwise require a second press within 2s before exiting.
 * No-op outside of a native Android shell.
 */
export function useAndroidBackButton(exitPromptText: string, backStep?: () => boolean): void {
  const lastPressRef = useRef(0);
  const step = useLatest(backStep);
  useEffect(() => {
    if (!isNative() || !isAndroid()) return;
    let cancelled = false;
    let remove: (() => void) | undefined;

    (async () => {
      let App: typeof import("@capacitor/app").App;
      try {
        ({ App } = await import("@capacitor/app"));
      } catch {
        return;
      }
      if (cancelled) return;
      const handle = await App.addListener("backButton", ({ canGoBack }) => {
        const viewport = window.visualViewport;
        if (viewport && window.innerHeight - viewport.height - viewport.offsetTop > 80 && document.activeElement instanceof HTMLElement) {
          document.activeElement.blur();
          return;
        }
        if (document.querySelector('[data-state="open"]:is([role="dialog"],[role="alertdialog"],[role="menu"],[role="listbox"])')) {
          (document.activeElement ?? document.body).dispatchEvent(new KeyboardEvent("keydown", { key: "Escape", bubbles: true, cancelable: true }));
          return;
        }
        if (step.current?.()) return;
        if (canGoBack) {
          window.history.back();
          return;
        }
        const now = Date.now();
        if (now - lastPressRef.current < EXIT_PROMPT_WINDOW_MS) {
          App.exitApp();
          return;
        }
        lastPressRef.current = now;
        toast(exitPromptText, { duration: EXIT_PROMPT_WINDOW_MS });
      });
      if (cancelled) {
        handle.remove();
        return;
      }
      remove = () => handle.remove();
    })();

    return () => {
      cancelled = true;
      remove?.();
    };
  }, [exitPromptText, step]);
}
